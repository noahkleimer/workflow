#!/usr/bin/env python3
"""
Levora Cosmetics Backend: verteilt angelegte Cosmetics und das Levora-Icon zwischen Spielern.

Nur Python 3.9+ nötig, keine Zusatzpakete.

Anmeldung wie bei jedem Minecraft-Server ("hasJoined"):
  1. Mod:    POST /v1/auth/challenge {"name": "..."}          -> {"serverId": "..."}
  2. Mod meldet sich mit diesem serverId bei Mojang an (sessionserver.mojang.com/.../join).
             Das Minecraft-Login (Access-Token) geht dabei NUR an Mojang, nie an diesen Server.
  3. Mod:    POST /v1/auth/verify {"name": "...", "serverId": "..."}
             Server fragt Mojang (hasJoined), ob genau dieser Spieler sich angemeldet hat
             -> {"token": "...", "uuid": "...", "expiresIn": 43200}
Danach:
  PUT    /v1/me       (Authorization: Bearer <token>)  {"equipped": {"HAT": "hat_straw", ...}, "icon": true}
  DELETE /v1/me       (Authorization: Bearer <token>)
  POST   /v1/players  {"uuids": ["...", ...]}  -> {"players": {"<uuid>": {"equipped": {...}, "icon": true}}}
  GET    /v1/health   -> {"ok": true, "players": n}

Start:  python server.py --port 8080
"""
import argparse
import json
import os
import re
import secrets
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

VERSION = "1.0.0"
HAS_JOINED_URL = os.environ.get(
    "LEVORA_HAS_JOINED_URL", "https://sessionserver.mojang.com/session/minecraft/hasJoined")

SLOTS = {"BACK", "HAT", "WINGS", "PET", "CHAIN"}
ID_RE = re.compile(r"^[a-z0-9_]{1,48}$")
NAME_RE = re.compile(r"^[A-Za-z0-9_]{1,16}$")
UUID_RE = re.compile(r"^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$")

MAX_BODY = 16 * 1024
MAX_LOOKUP = 200
CHALLENGE_TTL = 60
TOKEN_TTL = 12 * 3600
STALE_AFTER = 30 * 24 * 3600  # Spieler, die 30 Tage nichts hochgeladen haben, werden entfernt


def log(msg):
    print(time.strftime("[%H:%M:%S] ") + msg, flush=True)


def dashed(uuid_hex):
    h = uuid_hex.replace("-", "").lower()
    if not re.fullmatch(r"[0-9a-f]{32}", h):
        return None
    return f"{h[0:8]}-{h[8:12]}-{h[12:16]}-{h[16:20]}-{h[20:32]}"


class RateLimiter:
    """Einfacher Zähler pro Schlüssel und Minute."""

    def __init__(self, per_minute):
        self.per_minute = per_minute
        self.hits = {}
        self.lock = threading.Lock()

    def allow(self, key):
        if self.per_minute <= 0:
            return True
        now = int(time.time() // 60)
        with self.lock:
            minute, count = self.hits.get(key, (now, 0))
            if minute != now:
                minute, count = now, 0
            count += 1
            self.hits[key] = (minute, count)
            if len(self.hits) > 50000:
                self.hits = {k: v for k, v in self.hits.items() if v[0] == now}
            return count <= self.per_minute


class Store:
    """Spielerdaten im Speicher, regelmäßig als JSON-Datei gesichert."""

    def __init__(self, path, catalog):
        self.path = path
        self.catalog = catalog
        self.lock = threading.Lock()
        self.players = {}      # uuid -> {"name", "equipped", "icon", "updated"}
        self.challenges = {}   # serverId -> (name, expires)
        self.tokens = {}       # token -> (uuid, name, expires)
        self.dirty = False
        self.load()

    def load(self):
        if not os.path.exists(self.path):
            return
        try:
            with open(self.path, "r", encoding="utf-8") as f:
                data = json.load(f)
            self.players = {k: v for k, v in data.get("players", {}).items() if UUID_RE.match(k)}
            log(f"{len(self.players)} Spieler aus {self.path} geladen")
        except Exception as e:
            log(f"Konnte {self.path} nicht lesen ({e}), starte leer")

    def save(self):
        with self.lock:
            if not self.dirty:
                return
            data = {"version": 1, "players": self.players}
            self.dirty = False
        tmp = self.path + ".tmp"
        with open(tmp, "w", encoding="utf-8") as f:
            json.dump(data, f, separators=(",", ":"))
        os.replace(tmp, self.path)

    def cleanup(self):
        now = time.time()
        with self.lock:
            self.challenges = {k: v for k, v in self.challenges.items() if v[1] > now}
            self.tokens = {k: v for k, v in self.tokens.items() if v[2] > now}
            before = len(self.players)
            self.players = {k: v for k, v in self.players.items() if now - v.get("updated", 0) < STALE_AFTER}
            if len(self.players) != before:
                self.dirty = True

    # ---------------------------------------------------------------- Anmeldung
    def new_challenge(self, name):
        sid = secrets.token_hex(20)
        with self.lock:
            if len(self.challenges) > 20000:
                return None
            self.challenges[sid] = (name, time.time() + CHALLENGE_TTL)
        return sid

    def take_challenge(self, sid, name):
        with self.lock:
            entry = self.challenges.pop(sid, None)
        return entry is not None and entry[0].lower() == name.lower() and entry[1] > time.time()

    def new_token(self, uuid, name):
        token = secrets.token_urlsafe(32)
        with self.lock:
            self.tokens[token] = (uuid, name, time.time() + TOKEN_TTL)
        return token

    def check_token(self, token):
        with self.lock:
            entry = self.tokens.get(token)
        if entry is None or entry[2] < time.time():
            return None
        return entry

    # ---------------------------------------------------------------- Daten
    def valid_equipped(self, equipped):
        if not isinstance(equipped, dict) or len(equipped) > len(SLOTS):
            return None
        out = {}
        for slot, cid in equipped.items():
            if slot not in SLOTS or not isinstance(cid, str) or not ID_RE.match(cid):
                return None
            if self.catalog is not None and self.catalog.get(cid) != slot:
                return None
            out[slot] = cid
        return out

    def put(self, uuid, name, equipped, icon):
        with self.lock:
            self.players[uuid] = {"name": name, "equipped": equipped, "icon": bool(icon), "updated": int(time.time())}
            self.dirty = True

    def delete(self, uuid):
        with self.lock:
            if self.players.pop(uuid, None) is not None:
                self.dirty = True

    def lookup(self, uuids):
        out = {}
        with self.lock:
            for u in uuids:
                p = self.players.get(u)
                if p:
                    out[u] = {"equipped": p["equipped"], "icon": p["icon"]}
        return out

    def count(self):
        with self.lock:
            return len(self.players)


def mojang_has_joined(name, server_id, timeout=8):
    """Fragt Mojang, ob sich dieser Spieler mit dieser serverId angemeldet hat. -> (uuid, name) oder None."""
    q = urllib.parse.urlencode({"username": name, "serverId": server_id})
    req = urllib.request.Request(HAS_JOINED_URL + "?" + q, headers={"User-Agent": "LevoraCosmeticsBackend/" + VERSION})
    try:
        with urllib.request.urlopen(req, timeout=timeout) as r:
            if r.status != 200:
                return None
            data = json.loads(r.read(64 * 1024).decode("utf-8"))
    except (urllib.error.URLError, ValueError, OSError):
        return None
    uuid = dashed(str(data.get("id", "")))
    real_name = str(data.get("name", ""))
    if uuid is None or not NAME_RE.match(real_name):
        return None
    return uuid, real_name


def load_catalog(path):
    """Erlaubte Cosmetic-IDs (id -> Slot) aus der catalog.json der Mod; None = nur Format prüfen."""
    if not path or not os.path.exists(path):
        return None
    try:
        with open(path, "r", encoding="utf-8") as f:
            data = json.load(f)
        return {it["id"]: it["slot"] for it in data.get("items", [])}
    except Exception as e:
        log(f"Katalog {path} nicht lesbar ({e}), prüfe nur das Format")
        return None


def make_handler(store, args):
    general = RateLimiter(args.rate_limit)
    auth_limit = RateLimiter(args.auth_rate_limit)

    class Handler(BaseHTTPRequestHandler):
        server_version = "LevoraBackend/" + VERSION
        protocol_version = "HTTP/1.1"

        def log_message(self, fmt, *a):
            if args.verbose:
                log("%s %s" % (self.client_ip(), fmt % a))

        def client_ip(self):
            if args.trust_proxy:
                for h in ("CF-Connecting-IP", "X-Forwarded-For", "X-Real-IP"):
                    v = self.headers.get(h)
                    if v:
                        return v.split(",")[0].strip()
            return self.client_address[0]

        def send_json(self, code, obj):
            body = json.dumps(obj, separators=(",", ":")).encode("utf-8")
            self.send_response(code)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(body)

        def error(self, code, msg):
            self.send_json(code, {"error": msg})

        def read_json(self):
            try:
                n = int(self.headers.get("Content-Length", "0"))
            except ValueError:
                n = -1
            if n < 0 or n > MAX_BODY:
                self.close_connection = True
                self.error(413, "body too large")
                return None
            raw = self.rfile.read(n) if n else b""
            try:
                data = json.loads(raw.decode("utf-8") or "{}")
            except (ValueError, UnicodeDecodeError):
                self.error(400, "invalid json")
                return None
            if not isinstance(data, dict):
                self.error(400, "invalid json")
                return None
            return data

        def auth(self):
            h = self.headers.get("Authorization", "")
            if not h.startswith("Bearer "):
                self.error(401, "missing token")
                return None
            entry = store.check_token(h[7:].strip())
            if entry is None:
                self.error(401, "invalid token")
                return None
            return entry

        def limited(self, limiter):
            if not limiter.allow(self.client_ip()):
                self.error(429, "too many requests")
                return True
            return False

        # ------------------------------------------------------------ Routen
        def do_GET(self):
            if self.limited(general):
                return
            if self.path == "/v1/health":
                self.send_json(200, {"ok": True, "version": VERSION, "players": store.count()})
            else:
                self.error(404, "not found")

        def do_POST(self):
            if self.limited(general):
                return
            if self.path == "/v1/auth/challenge":
                if self.limited(auth_limit):
                    return
                data = self.read_json()
                if data is None:
                    return
                name = data.get("name")
                if not isinstance(name, str) or not NAME_RE.match(name):
                    return self.error(400, "invalid name")
                sid = store.new_challenge(name)
                if sid is None:
                    return self.error(503, "busy")
                self.send_json(200, {"serverId": sid})
            elif self.path == "/v1/auth/verify":
                if self.limited(auth_limit):
                    return
                data = self.read_json()
                if data is None:
                    return
                name, sid = data.get("name"), data.get("serverId")
                if not isinstance(name, str) or not NAME_RE.match(name) or not isinstance(sid, str):
                    return self.error(400, "invalid request")
                if not store.take_challenge(sid, name):
                    return self.error(403, "unknown or expired challenge")
                result = mojang_has_joined(name, sid)
                if result is None:
                    return self.error(403, "mojang did not confirm the login")
                uuid, real_name = result
                token = store.new_token(uuid, real_name)
                log(f"Angemeldet: {real_name} ({uuid})")
                self.send_json(200, {"token": token, "uuid": uuid, "expiresIn": TOKEN_TTL})
            elif self.path == "/v1/players":
                data = self.read_json()
                if data is None:
                    return
                uuids = data.get("uuids")
                if not isinstance(uuids, list) or len(uuids) > MAX_LOOKUP:
                    return self.error(400, "invalid uuids")
                clean = [u.lower() for u in uuids if isinstance(u, str) and UUID_RE.match(u.lower())]
                self.send_json(200, {"players": store.lookup(clean)})
            else:
                self.error(404, "not found")

        def do_PUT(self):
            if self.limited(general):
                return
            if self.path != "/v1/me":
                return self.error(404, "not found")
            entry = self.auth()
            if entry is None:
                return
            data = self.read_json()
            if data is None:
                return
            equipped = store.valid_equipped(data.get("equipped", {}))
            if equipped is None:
                return self.error(400, "invalid equipped")
            store.put(entry[0], entry[1], equipped, data.get("icon", True))
            self.send_json(200, {"ok": True})

        def do_DELETE(self):
            if self.limited(general):
                return
            if self.path != "/v1/me":
                return self.error(404, "not found")
            entry = self.auth()
            if entry is None:
                return
            store.delete(entry[0])
            self.send_json(200, {"ok": True})

    return Handler


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    default_catalog = os.path.join(here, "catalog.json")
    if not os.path.exists(default_catalog):
        default_catalog = os.path.join(here, "..", "src", "main", "resources", "assets", "levoracosmetics", "catalog.json")

    ap = argparse.ArgumentParser(description="Levora Cosmetics Backend")
    ap.add_argument("--host", default="0.0.0.0", help="Adresse (Standard: alle)")
    ap.add_argument("--port", type=int, default=8080)
    ap.add_argument("--data", default=os.path.join(here, "levora-data.json"), help="Speicherdatei")
    ap.add_argument("--catalog", default=default_catalog, help="catalog.json der Mod (erlaubte Cosmetic-IDs)")
    ap.add_argument("--rate-limit", type=int, default=600, help="Anfragen pro Minute und IP (0 = aus)")
    ap.add_argument("--auth-rate-limit", type=int, default=60, help="Anmeldungen pro Minute und IP")
    ap.add_argument("--trust-proxy", action="store_true",
                    help="echte IP aus CF-Connecting-IP / X-Forwarded-For lesen (hinter Cloudflare Tunnel)")
    ap.add_argument("--verbose", action="store_true", help="jede Anfrage loggen")
    args = ap.parse_args()

    catalog = load_catalog(args.catalog)
    store = Store(args.data, catalog)
    server = ThreadingHTTPServer((args.host, args.port), make_handler(store, args))
    server.daemon_threads = True

    def housekeeping():
        while True:
            time.sleep(15)
            try:
                store.cleanup()
                store.save()
            except Exception as e:
                log(f"Speichern fehlgeschlagen: {e}")

    threading.Thread(target=housekeeping, daemon=True).start()
    log(f"Levora Backend {VERSION} läuft auf http://{args.host}:{args.port}  "
        f"(Katalog: {'%d Cosmetics' % len(catalog) if catalog else 'nur Formatprüfung'})")
    log("Beenden mit Strg+C")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        store.save()
        log("Gespeichert, beendet.")


if __name__ == "__main__":
    sys.exit(main())
