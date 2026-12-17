# Levora Backend

Kleiner Server, über den Spieler mit der Levora-Cosmetics-Mod gegenseitig ihre Cosmetics und das
Levora-Icon sehen. Nur **Python 3.9+**, keine Zusatzpakete.

## Starten

1. Python installieren (Windows: [python.org](https://www.python.org/downloads/), beim Installieren
   **„Add python.exe to PATH“** anhaken).
2. Das ganze Repository herunterladen (grüner Button **Code → Download ZIP**) und entpacken.
   So findet der Server die `catalog.json` der Mod und akzeptiert nur echte Cosmetic-IDs.
3. Im Ordner `backend/`:
   - Windows: `start.bat` doppelklicken
   - Linux/Mac: `./start.sh`

Der Server läuft dann auf Port **25565** (andere Ports: `python server.py --port 8080`). Beenden mit `Strg+C`; die Daten liegen in `levora-data.json`.

## Von außen erreichbar machen (ohne Router-Einstellungen)

Mit **playit.gg** (kostenlos, feste Adresse):

1. Auf [playit.gg](https://playit.gg) ein Konto anlegen und den Agent für dein System herunterladen.
2. Agent starten und mit dem Konto verbinden.
3. Im Dashboard einen Tunnel anlegen: Typ **Minecraft Java** (kostenloses TCP; „Other software“ mit TCP
   ist Premium), lokaler Port **25565**. Auf diesem PC darf dann kein echter Minecraft-Server auf 25565 laufen.
4. playit zeigt eine Adresse wie `abc-def.tun.ply.gg` (ohne Port = Port 25565).
5. Die Mod nutzt fest `psychic-barbara.tun.ply.gg:25565`. Für einen anderen Server: In Minecraft
   **/levora** → Feld **Server-Adresse** → Adresse **mit Port** eintragen, z. B. `abc-def.tun.ply.gg:25565`.

Alternativ **Cloudflare Tunnel** (HTTPS, eigene Domain nötig): dann den Server mit
`--trust-proxy` starten, damit das Rate-Limit die echten IPs sieht.

## Sicherheit

- **Anmeldung über Mojang**, wie bei jedem Minecraft-Server: Die Mod meldet sich bei
  `sessionserver.mojang.com` an, der Server fragt dort nach. Niemand kann sich als ein anderer
  Spieler ausgeben. Das Minecraft-Login (Access-Token) geht **nur an Mojang**, nie an diesen Server.
- Gespeichert werden nur UUID, Spielername, angelegte Cosmetic-IDs und ob das Icon an ist.
- Es werden nur Cosmetic-IDs aus der `catalog.json` angenommen; Anfragen sind pro IP begrenzt
  (`--rate-limit`, `--auth-rate-limit`), Anfragen über 16 KB werden abgelehnt.
- Spieler, die 30 Tage nichts hochgeladen haben, werden automatisch entfernt.
- Läuft der Server nicht, funktioniert die Mod normal weiter, nur ohne Cosmetics anderer.

## Optionen

```
python server.py --help
  --port 8080              Port
  --data levora-data.json  Speicherdatei
  --catalog PFAD           catalog.json der Mod (Standard: aus dem Repository)
  --rate-limit 600         Anfragen pro Minute und IP (0 = aus)
  --auth-rate-limit 60     Anmeldungen pro Minute und IP
  --trust-proxy            echte IP aus CF-Connecting-IP / X-Forwarded-For lesen
  --verbose                jede Anfrage loggen
```

## API

| Methode | Pfad | Beschreibung |
|---|---|---|
| GET | `/v1/health` | Status, Anzahl Spieler |
| POST | `/v1/auth/challenge` | `{"name"}` → `{"serverId"}` |
| POST | `/v1/auth/verify` | `{"name","serverId"}` → `{"token","uuid","expiresIn"}` (nach Mojang-Join) |
| PUT | `/v1/me` | Bearer-Token; `{"equipped":{"HAT":"hat_straw"},"icon":true}` |
| DELETE | `/v1/me` | Bearer-Token; eigene Daten löschen |
| POST | `/v1/players` | `{"uuids":[…]}` (max. 200) → `{"players":{uuid:{equipped,icon}}}` |
