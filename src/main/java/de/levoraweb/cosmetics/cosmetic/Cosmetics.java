package de.levoraweb.cosmetics.cosmetic;

import de.levoraweb.cosmetics.Config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Consumer;
import java.util.Map;

/** Alle eingebauten Cosmetics. Bandana und Kette (eigene Anime-Entwürfe aus Quadern). */
public final class Cosmetics {
        public static final List<Cosmetic> ALL = new ArrayList<>();
        private static final Map<String, Cosmetic> BY_ID = new HashMap<>();

        public static Cosmetic get(String id) {
                return BY_ID.get(id);
        }

        public static List<Cosmetic> in(Slot slot) {
                List<Cosmetic> out = new ArrayList<>();
                for (Cosmetic c : ALL) {
                        if (c.slot == slot) out.add(c);
                }
                return out;
        }

        public static Cosmetic equipped(Slot slot) {
                String id = Config.get().equipped.get(slot.name());
                return id == null ? null : BY_ID.get(id);
        }

        /** In dieser Version neu hinzugekommene Cosmetics (Badge "NEU" im Store). */
        public static final java.util.Set<String> NEW = new java.util.HashSet<>();
        private static boolean markNew;

        public static boolean isNew(String id) {
                return NEW.contains(id);
        }

        static void reg(Cosmetic c) {
                if (markNew) NEW.add(c.id);
                ALL.add(c);
                BY_ID.put(c.id, c);
        }

        static final float PI = (float) Math.PI;
        private static final int PINK = 0xF48FB1, ROSE = 0xC2185B, SNOW = 0xFFF5F8, SILVER = 0xD5DAE3,
                        GOLD = 0xFFD54F, CYAN = 0x7EE8FA, INK = 0x3B1B5E;

        static void ring(PieceBuilder b, String tag, float y, float h, float r, float thick) {
                b.box(tag, -r, y, -r, 2 * r, h, thick);
                b.box(tag, -r, y, r - thick, 2 * r, h, thick);
                b.box(tag, -r, y, -r + thick, thick, h, 2 * r - 2 * thick);
                b.box(tag, r - thick, y, -r + thick, thick, h, 2 * r - 2 * thick);
        }

        /** Sakura-Blüte (5 Blätter + gelbes Zentrum) auf der Vorderseite. */
        private static void flowerFront(PieceBuilder b, float cx, float cy, float z) {
                b.color(SNOW);
                for (int i = 0; i < 5; i++) {
                        float a = i * 2f * PI / 5f - PI / 2f;
                        b.cube("fl", cx + 0.75f * (float) Math.cos(a), cy + 0.75f * (float) Math.sin(a), z, 0.7f, a);
                }
                b.color(GOLD);
                b.cube("fl", cx, cy, z - 0.05f, 0.55f, PI / 4f);
        }

        /** Sakura-Blüte seitlich (side -1 = rechte Kopfseite, +1 = linke). */
        private static void flowerSide(PieceBuilder b, int side, float cy, float cz) {
                float x = side * 4.5f;
                b.color(SNOW);
                for (int i = 0; i < 5; i++) {
                        float a = i * 2f * PI / 5f - PI / 2f;
                        b.boxRot("fl", x, cy + 0.75f * (float) Math.sin(a), cz + 0.75f * (float) Math.cos(a),
                                        0, 0, 0, -0.1f, -0.35f, -0.35f, 0.25f, 0.7f, 0.7f);
                }
                b.color(GOLD);
                b.box("fl", x - 0.1f, cy - 0.3f, cz - 0.3f, 0.3f, 0.6f, 0.6f);
        }

        private static void tailPiece(PieceBuilder b, int side, float[] widths, float len) {
                String s = side < 0 ? "A" : "B";
                for (int i = 0; i < widths.length; i++) {
                        b.color(i == widths.length - 1 ? SNOW : (i % 2 == 0 ? PINK : 0xF8A9C4));
                        b.boxAt("t" + s + i, side * 0.8f, -6.9f, 5.0f, -widths[i] / 2f, 0f, -0.2f, widths[i], len + 0.15f, 0.4f);
                }
                b.color(ROSE);
                int last = widths.length - 1;
                b.boxAt("t" + s + last, side * 0.8f, -6.9f, 5.0f, -widths[last] / 2f, len * 0.7f, -0.25f, widths[last], 0.3f, 0.5f);
        }

        static void tail(Cosmetic.Piece p, float t, float limb, boolean sneak) {
                if (p.tag.length() == 3 && p.tag.charAt(0) == 't') {
                        int side = p.tag.charAt(1) == 'A' ? -1 : 1;
                        int idx = p.tag.charAt(2) - '0';
                        float y = -6.9f, z = 5.0f, len = 1.8f;
                        for (int j = 0; j <= idx; j++) {
                                float th = 0.35f + limb * 0.5f + (sneak ? 0.2f : 0f)
                                                + (float) Math.sin(t * 3.2f - j * 0.8f + (side < 0 ? 0f : 1.3f)) * (0.12f + 0.1f * j);
                                if (j == idx) {
                                        p.py = y;
                                        p.pz = z;
                                        p.rx = th;
                                        p.rz = side * 0.12f * (float) Math.sin(t * 2.1f + j);
                                        return;
                                }
                                y += len * (float) Math.cos(th);
                                z += len * (float) Math.sin(th);
                        }
                } else if (p.tag.startsWith("sp")) {
                        int i = p.tag.charAt(2) - '0';
                        float a = t * 1.4f + i * 2.094f;
                        p.px = (float) Math.cos(a) * 6.8f;
                        p.pz = (float) Math.sin(a) * 6.8f;
                        p.py = -11f + (float) Math.sin(t * 3f + i) * 0.9f;
                        p.ry = t * 2f;
                        p.rx = t * 1.3f;
                }
        }

        private static void vChain(PieceBuilder b, float startX, float z, float length, int links, float size) {
                for (int s = -1; s <= 1; s += 2) {
                        for (int i = 0; i <= links; i++) {
                                if (i == links && s == 1) continue;
                                b.color(i % 3 == 2 ? PINK : SILVER);
                                float u = i / (float) links;
                                b.cube("k", s * startX * (1f - u), 0.2f + length * u, z, size, (i % 2 == 0) ? 0f : PI / 4f);
                        }
                }
                b.color(SILVER);
                b.box("k", -startX, 0f, 2.0f, startX * 2f, 0.8f, 0.6f);
                b.box("k", -startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
                b.box("k", startX - 0.3f, 0f, -2.4f, 0.6f, 0.8f, 4.8f);
        }

        private static void registerAll() {
                // ------------------------------------------------ Anime-Bandana (Sakura)
                reg(new Cosmetic("bandana", "Sakura-Bandana", Slot.HAT, Attach.HEAD, b -> {
                        b.color(PINK);
                        ring(b, "band", -7.8f, 1.9f, 4.4f, 0.5f);
                        b.color(ROSE);
                        ring(b, "hem", -7.85f, 0.35f, 4.45f, 0.5f);
                        ring(b, "hem", -6.2f, 0.35f, 4.45f, 0.5f);
                        // Metallplatte mit Stern vorne
                        b.color(0x9AA3B5);
                        b.box("plate", -2.7f, -7.9f, -4.65f, 5.4f, 1.9f, 0.3f);
                        b.color(SILVER);
                        b.box("plate", -2.4f, -7.6f, -4.75f, 4.8f, 1.3f, 0.2f);
                        b.color(GOLD).glow(true);
                        b.cube("star", 0f, -6.95f, -4.9f, 1.0f, PI / 4f);
                        b.cube("star", 0f, -6.95f, -4.92f, 1.0f, 0f);
                        b.glow(false);
                        // Blüten
                        flowerFront(b, -3.6f, -6.9f, -4.6f);
                        flowerFront(b, 3.6f, -6.9f, -4.6f);
                        flowerSide(b, -1, -6.9f, -1.5f);
                        flowerSide(b, 1, -6.9f, -1.5f);
                        flowerSide(b, -1, -6.9f, 1.8f);
                        flowerSide(b, 1, -6.9f, 1.8f);
                        // Knoten
                        b.color(ROSE);
                        b.box("knot", -1.1f, -7.6f, 4.4f, 2.2f, 1.6f, 1.1f);
                        b.color(PINK);
                        b.boxRot("loop", -1.4f, -7.0f, 4.9f, 0, 0, -0.5f, -2.2f, -0.9f, -0.3f, 2.2f, 1.8f, 0.6f);
                        b.boxRot("loop", 1.4f, -7.0f, 4.9f, 0, 0, 0.5f, 0f, -0.9f, -0.3f, 2.2f, 1.8f, 0.6f);
                        // lange, weiche Enden (4 Segmente)
                        float[] w = {1.7f, 1.6f, 1.4f, 1.2f};
                        tailPiece(b, -1, w, 1.8f);
                        tailPiece(b, 1, w, 1.8f);
                        // schwebende Glitzer
                        int[] cols = {0xFFB7D5, CYAN, GOLD};
                        for (int i = 0; i < 3; i++) {
                                b.color(cols[i]).glow(true);
                                b.boxRot("sp" + i, 0, -11f, 0, 0, 0, PI / 4f, -0.45f, -0.45f, -0.45f, 0.9f, 0.9f, 0.9f);
                        }
                        b.glow(false);
                }, Cosmetics::tail));

                // ------------------------------------------------ Chibi-Kette
                reg(new Cosmetic("chibi_chain", "Chibi-Kette", Slot.CHAIN, Attach.BODY, b -> {
                        vChain(b, 2.4f, -2.5f, 6f, 7, 1.0f);
                        float px = 0f, py = 6.1f, pz = -2.6f; // Aufhängepunkt des Anhängers
                        b.color(GOLD);
                        b.boxRot("pend", px, py, pz, 0, 0, PI / 4f, -0.5f, -0.5f, -0.3f, 1f, 1f, 0.6f);
                        b.color(PINK);
                        b.boxAt("pend", px, py, pz, -1.7f, 0.5f, -0.1f, 3.4f, 3.5f, 0.5f);        // Haare hinten
                        b.boxAt("pend", px, py, pz, -1.7f, -0.2f, -0.1f, 0.9f, 1.1f, 0.5f);       // Katzenohr links
                        b.boxAt("pend", px, py, pz, 0.8f, -0.2f, -0.1f, 0.9f, 1.1f, 0.5f);        // Katzenohr rechts
                        b.color(0xFFE0C2);
                        b.boxAt("pend", px, py, pz, -1.4f, 1.3f, -0.4f, 2.8f, 2.4f, 0.4f);        // Gesicht
                        b.color(PINK);
                        b.boxAt("pend", px, py, pz, -1.7f, 0.8f, -0.55f, 3.4f, 0.9f, 0.3f);       // Pony
                        b.boxAt("pend", px, py, pz, -1.7f, 1.6f, -0.55f, 0.5f, 1.7f, 0.3f);       // Strähne links
                        b.boxAt("pend", px, py, pz, 1.2f, 1.6f, -0.55f, 0.5f, 1.7f, 0.3f);        // Strähne rechts
                        b.color(INK);
                        b.boxAt("pend", px, py, pz, -1.1f, 2.2f, -0.6f, 0.7f, 0.9f, 0.1f);        // Auge links
                        b.boxAt("pend", px, py, pz, 0.4f, 2.2f, -0.6f, 0.7f, 0.9f, 0.1f);         // Auge rechts
                        b.color(0xFFFFFF).glow(true);
                        b.boxAt("pend", px, py, pz, -0.9f, 2.25f, -0.7f, 0.25f, 0.3f, 0.1f);      // Glanzpunkt
                        b.boxAt("pend", px, py, pz, 0.6f, 2.25f, -0.7f, 0.25f, 0.3f, 0.1f);
                        b.glow(false);
                        b.color(0xFF8A80);
                        b.boxAt("pend", px, py, pz, -1.2f, 3.0f, -0.6f, 0.5f, 0.25f, 0.1f);       // Wangenröte
                        b.boxAt("pend", px, py, pz, 0.7f, 3.0f, -0.6f, 0.5f, 0.25f, 0.1f);
                        b.color(ROSE);
                        b.boxAt("pend", px, py, pz, -0.25f, 3.1f, -0.6f, 0.5f, 0.15f, 0.1f);      // Mund
                }, (p, t, limb, sneak) -> {
                        if (p.tag.equals("pend")) {
                                p.rz = (float) Math.sin(t * 2f) * 0.1f;
                                p.rx = -0.05f - limb * 0.4f;
                        }
                }));
        }


        // ===================================================== Fluch-Kollektion
        static void sorcery(Cosmetic.Piece p, float t, float limb, boolean sneak) {
                String tag = p.tag;
                if (tag.length() == 2 && tag.charAt(0) == 'c' && Character.isDigit(tag.charAt(1))) {
                        capeAnim(p, t, limb, sneak);
                } else if (tag.equals("cA") || tag.equals("cB")) {
                        float th1 = (float) Math.toRadians(6f + limb * 45f + Math.sin(t * 1.7f) * 1.5f + (sneak ? 25f : 0f));
                        float th2 = th1 + (float) Math.toRadians(4f + limb * 20f + Math.sin(t * 2.3f + 1f) * 3f);
                        if (tag.equals("cA")) {
                                p.rx = th1;
                        } else {
                                p.rx = th2;
                                p.py = 0.3f + 8f * (float) Math.cos(th1);
                                p.pz = 2.1f + 8f * (float) Math.sin(th1);
                        }
                } else if (tag.startsWith("wr") || tag.startsWith("wl")) {
                        float speed = 2.2f + limb * 3.2f;
                        float ph = (float) Math.sin(t * speed);
                        float a = 0.50f + 0.32f * ph + limb * 0.2f + (sneak ? 0.3f : 0f);   // Schlag nach hinten/vorn
                        p.ry = tag.startsWith("wr") ? a : -a;
                        float lift = 0.10f * (float) Math.sin(t * speed + 0.7f);          // leichtes Heben/Senken
                        p.rz = p.baseRz + (tag.startsWith("wr") ? lift : -lift);
                        if (tag.length() == 3) { // Feder-Welle
                                int idx = tag.charAt(2) >= 'p' ? tag.charAt(2) - 'p' : tag.charAt(2) - 'a';
                                p.rz = p.baseRz + (float) Math.sin(t * 2.6f - idx * 0.35f) * 0.045f * (tag.charAt(0) == 'w' && tag.charAt(1) == 'r' ? 1f : -1f);
                        }
                } else if (tag.length() == 3 && tag.charAt(0) == 't') {
                        int idx = tag.charAt(2) - '0';
                        float y = 7.3f, z = -3.4f, len = 2.3f;
                        for (int j = 0; j <= idx; j++) {
                                float th = 0.0f + limb * 0.5f + (sneak ? 0.15f : 0f)
                                                + (float) Math.sin(t * 2.2f + (tag.charAt(1) == 'A' ? 0f : 1.1f) - j * 0.5f) * (0.05f + 0.03f * j);
                                if (j == idx) {
                                        p.py = y;
                                        p.pz = z;
                                        p.rx = th;
                                        return;
                                }
                                y += len * (float) Math.cos(th);
                                z += len * (float) Math.sin(th);
                        }
                } else if (tag.length() == 4 && tag.charAt(0) == 'q') {
                        int side = tag.charAt(1) == 'A' ? -1 : 1;
                        int strand = tag.charAt(2) - '0';
                        int ch = tag.charAt(3);
                        int idx = ch >= 'a' ? 10 + (ch - 'a') : ch - '0';
                        float y = 4f + strand * 2f, z = 3.3f, len = 2.0f;
                        for (int j = 0; j <= idx; j++) {
                                float th = 0.12f + limb * 0.55f + (sneak ? 0.2f : 0f)
                                                + (float) Math.sin(t * 2f + strand * 1.7f + (side < 0 ? 0f : 0.9f) - j * 0.5f) * (0.06f + 0.03f * j);
                                if (j == idx) {
                                        p.py = y;
                                        p.pz = z;
                                        p.rx = th;
                                        return;
                                }
                                y += len * (float) Math.cos(th);
                                z += len * (float) Math.sin(th);
                        }
                } else if (tag.startsWith("au")) {
                        int i = tag.charAt(2) - '0';
                        float a = t * 1.2f + i * PI / 3f;
                        p.px = (float) Math.cos(a) * 7.5f;
                        p.pz = (float) Math.sin(a) * 7.5f;
                        p.py = 5f + (float) Math.sin(t * 2.5f + i * 1.1f) * 2.5f + (i % 2 == 0 ? -3f : 3f);
                        p.ry = -a;
                        p.rx = (float) Math.sin(t * 1.5f + i) * 0.4f;
                }
        }

        /** Cape-Segmente: Anzahl, Länge, Breite. */
        static final int CAPE_SEGS = 4;
        static final float CAPE_LEN = 4.05f, CAPE_W = 10.4f;

        /**
         * Cape aus 4 Stoff-Segmenten (fallen und wehen wie Stoff, Welle läuft nach unten), Kragen auf den
         * Schultern und Saum. Die Textur zeigt das Motiv auf dem Rücken.
         */
        static void texturedCape(PieceBuilder b, String tex) {
                b.texture(tex).color(0xFFFFFF).glow(true);
                for (int j = 0; j < CAPE_SEGS; j++) {
                        b.uv(0, j / (float) CAPE_SEGS, 1, (j + 1) / (float) CAPE_SEGS);
                        b.boxAt("c" + j, 0, 0.3f + j * CAPE_LEN, 2.1f, -CAPE_W / 2f, 0, 0, CAPE_W, CAPE_LEN + 0.05f, 0.55f);
                }
                // Kragen/Schulterteile: oberster Texturstreifen
                b.glow(false);
                b.uv(0.05f, 0f, 0.95f, 0.04f);
                b.box("cl", -5.4f, -0.45f, 1.6f, 10.8f, 0.9f, 1.3f);
                b.uv(0.0f, 0f, 0.2f, 0.04f);
                b.box("cl", -5.4f, -0.4f, -2.4f, 2.6f, 0.6f, 4.2f);
                b.uv(0.8f, 0f, 1.0f, 0.04f);
                b.box("cl", 2.8f, -0.4f, -2.4f, 2.6f, 0.6f, 4.2f);
                b.noUv();
        }

        /** Stoff-Simulation light: Segmentwinkel aus Laufen, Schleichen und einer nach unten laufenden Welle. */
        static void capeAnim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
                int idx = p.tag.charAt(1) - '0';
                float y = 0.3f, z = 2.1f;
                float base = (float) Math.toRadians(5f + limb * 62f + (sneak ? 22f : 0f));
                float speed = 2.0f + limb * 7f;
                for (int j = 0; j <= idx; j++) {
                        float lag = (float) Math.toRadians(j * (3f + limb * 4f));
                        float wave = (float) Math.sin(t * speed - j * 1.1f) * (0.035f + 0.03f * j) * (0.6f + limb);
                        float th = base + lag + wave;
                        if (j == idx) {
                                p.py = y;
                                p.pz = z;
                                p.rx = th;
                                p.rz = (float) Math.sin(t * 1.3f - j * 0.7f) * 0.025f * j;
                                return;
                        }
                        y += CAPE_LEN * (float) Math.cos(th);
                        z += CAPE_LEN * (float) Math.sin(th);
                }
        }

        static int shade(int c, float k) {
                int r = Math.min(255, (int) (((c >> 16) & 255) * k));
                int g = Math.min(255, (int) (((c >> 8) & 255) * k));
                int bl = Math.min(255, (int) ((c & 255) * k));
                return (r << 16) | (g << 8) | bl;
        }

        /** Pixel-Sprite als dünne Fläche (Atlas 128x128): u/v in Texeln. */
        static void sprite(PieceBuilder b, String tag, float px, float py, float pz, float rz,
                                                        float w, float h, float u0, float v0, float u1, float v1, float atlas) {
                b.uv(u0 / atlas, v0 / atlas, u1 / atlas, v1 / atlas);
                b.boxRot(tag, px, py, pz, 0, 0, rz, -w / 2f, 0f, -0.03f, w, h, 0.06f);
        }

        /** Pixel-Art-Flügel: je eine texturierte Fläche, dazu hängende Ketten mit Ring-Sprites und Sichel am Ende. */
        static void pixelWings(PieceBuilder b, String atlas) {
                pixelWings(b, atlas, 96, 64);
        }

        /** Wie oben, mit eigenem Atlas-Ausschnitt (Anime-Atlanten nutzen 100x76 Texel). */
        static void pixelWings(PieceBuilder b, String atlas, int wPx, int hPx) {
                b.texture(atlas).color(0xFFFFFF).glow(true);
                float u = wPx / 128f, v = hPx / 128f;
                float h = 30f * hPx / wPx; // Seitenverhältnis des Ausschnitts erhalten
                for (int side = -1; side <= 1; side += 2) {
                        final String tag = side < 0 ? "wr" : "wl";
                        if (side < 0) b.uv(0f, 0f, u, v);
                        else b.uv(u, 0f, 0f, v);
                        b.boxRot(tag, side * 1.2f, 1f, 2.8f, 0, 0, 0, side < 0 ? -30f : 0f, -14f, -0.2f, 30f, h, 0.4f);
                }
        }

        /** Einfache silberne Halskette aus Ring-Sprites (Atlas 64x64), hängt U-förmig auf der Brust. */
        static void bindingChains(PieceBuilder b) {
                bindingChains(b, 0xFFFFFF, 0);
        }

        /** tint färbt die Silberglieder um (z. B. Gold); coin != 0 hängt einen Anhänger in dieser Farbe dran. */
        static void bindingChains(PieceBuilder b, int tint, int coin) {
                b.texture("chains_curse").color(0xFFFFFF);
                if (coin != 0) { // zuerst: Teile ohne UV nutzen den weißen Atlas-Mittelpixel
                        b.color(coin & 0xFFFFFF).glow((coin >>> 24) != 0);
                        b.cube("coin", 0f, 4.9f, -2.8f, 1.7f, PI / 4f);
                        b.glow(false);
                }
                b.color(tint);
                final int links = 17;
                for (int i = 0; i < links; i++) {
                        float u = (i / (links - 1f)) * 2f - 1f;           // -1 .. 1
                        float cx = u * 3.5f;
                        float cy = 4.0f - 4.4f * u * u;                    // Enden oben am Nacken, tiefster Punkt in der Mitte
                        float slope = -8.8f * u / 3.5f;                     // dy/dx
                        float roll = (float) Math.atan2(slope, 1f) - PI / 2f;
                        float ax = -(float) Math.sin(roll), ay = (float) Math.cos(roll);
                        float h = 1.5f;
                        float px = cx - h / 2f * ax, py = cy - h / 2f * ay;
                        boolean face = i % 2 == 0;
                        sprite(b, "k", px, py, -2.5f, roll, face ? 0.8f : 0.3f, h, face ? 0 : 13, 0, face ? 12 : 18, 20, 64);
                }
        }

        static void cape(String id, String name, String tex) {
                reg(new Cosmetic(id, name, Slot.BACK, Attach.BODY, b -> texturedCape(b, tex), Cosmetics::sorcery));
        }

        static void ninjaTail(PieceBuilder b, int side, float[] widths, float len, int c1, int c2) {
                String s = side < 0 ? "A" : "B";
                for (int i = 0; i < widths.length; i++) {
                        b.color(i % 2 == 0 ? c1 : c2);
                        b.boxAt("t" + s + i, side * 0.8f, -6.9f, 5.0f, -widths[i] / 2f, 0f, -0.2f, widths[i], len + 0.15f, 0.4f);
                }
        }

        // ------------------------------------------------ Winter-Kollektion
        private static void registerWinter() {
                cape("cape_winter_aurora", "Winter: Polarlicht", "cape_aurora_#");
                cape("cape_winter_snow", "Winter: Schneedorf", "cape_snow_#");
                cape("cape_winter_frost", "Winter: Eiskristall", "cape_frost_#");
                reg(new Cosmetic("wings_winter_frost", "Winter: Frostflügel", Slot.WINGS, Attach.BODY,
                                b -> pixelWings(b, "wings_ice"), Cosmetics::sorcery));
                reg(new Cosmetic("winter_beanie", "Winter: Zipfelmütze", Slot.HAT, Attach.HEAD, b -> {
                        b.color(0xF2F4FA);
                        ring(b, "hat", -8.8f, 2.0f, 4.6f, 0.9f);
                        for (int i = 0; i < 6; i++) {
                                float sz = 9.0f - i * 1.3f;
                                b.color(i == 1 ? 0xF2F4FA : (i % 2 == 0 ? 0xD32F2F : 0xB71C1C));
                                b.box("hat", -sz / 2f, -9.6f - i * 1.2f, -sz / 2f, sz, 1.2f, sz);
                        }
                        b.color(0xF2F4FA);
                        b.cube("hat", 0.8f, -17.6f, 0f, 2.2f, 0f);
                }));
                reg(new Cosmetic("winter_scarf", "Winter: Wollschal", Slot.CHAIN, Attach.BODY, b -> {
                        b.color(0xC62828);
                        b.box("sc", -4.7f, -0.6f, -3.0f, 9.4f, 2.4f, 0.9f);
                        b.box("sc", -4.7f, -0.6f, 2.1f, 9.4f, 2.4f, 0.9f);
                        b.box("sc", -4.7f, -0.6f, -2.1f, 0.9f, 2.4f, 4.2f);
                        b.box("sc", 3.8f, -0.6f, -2.1f, 0.9f, 2.4f, 4.2f);
                        b.color(0xF2F4FA);
                        b.box("sc", -4.7f, 0.4f, -3.1f, 9.4f, 0.6f, 0.3f);
                        b.color(0xC62828);
                        b.box("end", 0.8f, 1.0f, -3.4f, 2.2f, 7.5f, 0.8f);
                        b.color(0xF2F4FA);
                        b.box("end", 0.8f, 4.0f, -3.5f, 2.2f, 0.7f, 0.3f);
                        b.box("end", 0.8f, 6.0f, -3.5f, 2.2f, 0.7f, 0.3f);
                        b.box("end", 0.8f, 8.3f, -3.4f, 2.2f, 0.5f, 0.8f);
                }));
                reg(new Cosmetic("winter_crystal", "Winter: Eiskristall-Kette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0xBEE9FF, 0x019FE6FF)));
                reg(new Cosmetic("aura_winter", "Winter: Schneeaura", Slot.AURA, Attach.BODY,
                                b -> aura(b, 0xFFFFFF, 0x9FE6FF), Cosmetics::sorcery));
        }

        // ------------------------------------------------ Piraten-Kollektion
        private static void registerPirates() {
                cape("cape_pirate_flag", "Piraten: Totenkopf-Flagge", "cape_pirate_flag_#");
                cape("cape_pirate_map", "Piraten: Schatzkarte", "cape_pirate_map_#");
                cape("cape_pirate_storm", "Piraten: Sturmsee", "cape_pirate_storm_#");
                reg(new Cosmetic("pirate_tricorn", "Piraten: Dreispitz", Slot.HAT, Attach.HEAD, b -> {
                        b.color(0x15151C);
                        b.box("hat", -3.7f, -11.4f, -3.7f, 7.4f, 2.6f, 7.4f);
                        b.box("hat", -5.4f, -9.0f, -5.4f, 10.8f, 0.7f, 10.8f);
                        b.boxRot("hat", -5.4f, -8.7f, 0f, 0, 0, 0.55f, -2.4f, -0.35f, -5.4f, 2.4f, 0.7f, 10.8f);
                        b.boxRot("hat", 5.4f, -8.7f, 0f, 0, 0, -0.55f, 0f, -0.35f, -5.4f, 2.4f, 0.7f, 10.8f);
                        b.boxRot("hat", 0f, -8.7f, 5.4f, 0.55f, 0, 0, -5.4f, -0.35f, 0f, 10.8f, 0.7f, 2.4f);
                        b.color(GOLD);
                        b.box("trim", -5.4f, -9.1f, -5.5f, 10.8f, 0.35f, 0.3f);
                        b.box("trim", -3.8f, -9.4f, -3.8f, 7.6f, 0.4f, 0.3f);
                        b.color(0xEDEDE3);
                        b.cube("skull", 0f, -10.2f, -3.9f, 1.8f, 0f);
                        b.color(0x15151C);
                        b.cube("skull", -0.5f, -10.35f, -4.1f, 0.45f, 0f);
                        b.cube("skull", 0.5f, -10.35f, -4.1f, 0.45f, 0f);
                }));
                reg(new Cosmetic("pirate_patch", "Piraten: Augenklappe", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0x101014);
                        b.box("patch", -3.3f, -5.7f, -4.5f, 2.6f, 2.4f, 0.6f);
                        ring(b, "strap", -6.6f, 0.5f, 4.35f, 0.35f);
                        b.color(0x2A2A36);
                        b.box("patch", -3.0f, -5.4f, -4.7f, 2.0f, 1.8f, 0.2f);
                }));
                reg(new Cosmetic("pirate_gold", "Piraten: Goldkette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0xFFD34A, 0xE8B83A)));
        }

        // ------------------------------------------------ Ninja-Kollektion
        private static void registerNinja() {
                cape("cape_ninja_bamboo", "Ninja: Bambusmond", "cape_ninja_bamboo_#");
                cape("cape_ninja_shuriken", "Ninja: Wurfstern", "cape_ninja_shuriken_#");
                reg(new Cosmetic("ninja_band", "Ninja: Stirnband", Slot.HAT, Attach.HEAD, b -> {
                        b.color(0x1C2A52);
                        ring(b, "band", -7.4f, 1.8f, 4.4f, 0.5f);
                        b.color(0xC9D1E6);
                        b.box("plate", -2.7f, -7.5f, -4.65f, 5.4f, 1.9f, 0.3f);
                        b.color(0x5B6685);
                        b.box("plate", -1.9f, -6.6f, -4.8f, 3.8f, 0.25f, 0.15f);
                        b.box("plate", -0.12f, -7.2f, -4.8f, 0.25f, 1.3f, 0.15f);
                        b.color(0x1C2A52);
                        b.box("knot", -1.1f, -7.6f, 4.4f, 2.2f, 1.6f, 1.1f);
                        float[] w = {1.6f, 1.5f, 1.3f, 1.1f};
                        ninjaTail(b, -1, w, 1.8f, 0x1C2A52, 0x2A3B6E);
                        ninjaTail(b, 1, w, 1.8f, 0x1C2A52, 0x2A3B6E);
                }, Cosmetics::tail));
                reg(new Cosmetic("ninja_mask", "Ninja: Maske", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0x1B2238);
                        b.box("mask", -4.3f, -3.4f, -4.5f, 8.6f, 3.6f, 0.6f);
                        b.box("mask", -4.5f, -3.4f, -4.3f, 0.6f, 3.6f, 8.6f);
                        b.box("mask", 3.9f, -3.4f, -4.3f, 0.6f, 3.6f, 8.6f);
                        b.box("mask", -4.3f, -3.4f, 3.9f, 8.6f, 3.6f, 0.6f);
                        b.color(0x3A4466);
                        b.box("mask", -4.4f, -3.7f, -4.6f, 8.8f, 0.45f, 0.4f);
                }));
                reg(new Cosmetic("aura_ninja", "Ninja: Schattenaura", Slot.AURA, Attach.BODY,
                                b -> aura(b, 0x9A5BFF, 0x3A2A6A), Cosmetics::sorcery));
        }

	/** Bommel wippt, Tierohren zucken. */
	static void hatAnim(Cosmetic.Piece p, float t, float limb, boolean sneak) {
		if (p.tag.equals("pom")) {
			p.py += (float) Math.sin(t * 3.2f) * 0.25f + limb * 0.4f;
			p.px += (float) Math.sin(t * 2.1f) * 0.3f;
		} else if (p.tag.equals("ear")) {
			float tw = (float) Math.sin(t * 1.3f);
			p.rz += tw > 0.92f ? (tw - 0.92f) * 3.5f * (p.px >= 0 ? 1f : -1f) : 0f;
		}
	}

        static void beanie(PieceBuilder b, int body, int stripe, int fur, int pom) {
                b.color(fur);
                ring(b, "hat", -8.8f, 2.0f, 4.6f, 0.9f);
                for (int i = 0; i < 6; i++) {
                        float sz = 9.0f - i * 1.3f;
                        b.color(i == 1 ? stripe : body);
                        b.box("hat", -sz / 2f, -9.6f - i * 1.2f, -sz / 2f, sz, 1.2f, sz);
                }
                b.color(pom);
                b.cube("pom", 0.8f, -17.6f, 0f, 2.2f, 0f);
        }

        static void scarf(PieceBuilder b, int c1, int c2) {
                b.color(c1);
                b.box("sc", -4.7f, -0.6f, -3.0f, 9.4f, 2.4f, 0.9f);
                b.box("sc", -4.7f, -0.6f, 2.1f, 9.4f, 2.4f, 0.9f);
                b.box("sc", -4.7f, -0.6f, -2.1f, 0.9f, 2.4f, 4.2f);
                b.box("sc", 3.8f, -0.6f, -2.1f, 0.9f, 2.4f, 4.2f);
                b.color(c2);
                b.box("sc", -4.7f, 0.4f, -3.1f, 9.4f, 0.6f, 0.3f);
                b.color(c1);
                b.box("end", 0.8f, 1.0f, -3.4f, 2.2f, 7.5f, 0.8f);
                b.color(c2);
                b.box("end", 0.8f, 4.0f, -3.5f, 2.2f, 0.7f, 0.3f);
                b.box("end", 0.8f, 6.0f, -3.5f, 2.2f, 0.7f, 0.3f);
                b.box("end", 0.8f, 8.3f, -3.4f, 2.2f, 0.5f, 0.8f);
        }

        static void wings(String id, String name, String atlas) {
                reg(new Cosmetic(id, name, Slot.WINGS, Attach.BODY, b -> pixelWings(b, atlas), Cosmetics::sorcery));
        }

        static void hat(String id, String name, Consumer<PieceBuilder> d) {
                reg(new Cosmetic(id, name, Slot.HAT, Attach.HEAD, d, Cosmetics::hatAnim));
        }

        static void aura(String id, String name, int c1, int c2) {
                reg(new Cosmetic(id, name, Slot.AURA, Attach.BODY, b -> aura(b, c1, c2), Cosmetics::sorcery));
        }

        // ------------------------------------------------ Winter, Teil 2: Mützen, Schals, mehr Capes
        private static void registerWinter2() {
                cape("cape_winter_blizzard", "Winter: Schneesturm", "cape_blizzard_#");
                cape("cape_winter_tree", "Winter: Weihnachtsbaum", "cape_tree_#");
                cape("cape_winter_snowman", "Winter: Schneemann", "cape_snowman_#");
                hat("winter_beanie_blue", "Winter: Mütze Blau", b -> beanie(b, 0x1976D2, 0xF2F4FA, 0xF2F4FA, 0xF2F4FA));
                hat("winter_beanie_green", "Winter: Mütze Grün", b -> beanie(b, 0x2E7D32, 0xD32F2F, 0xF2F4FA, 0xD32F2F));
                hat("winter_beanie_purple", "Winter: Mütze Lila", b -> beanie(b, 0x6A1B9A, 0xF48FB1, 0xE1BEE7, 0xF48FB1));
                hat("winter_beanie_black", "Winter: Mütze Schwarz-Gold", b -> beanie(b, 0x1E1E24, 0xFFD54F, 0x424250, 0xFFD54F));
                hat("winter_beanie_pink", "Winter: Mütze Rosa", b -> beanie(b, 0xF48FB1, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF));
                hat("winter_beanie_polar", "Winter: Mütze Polar", b -> beanie(b, 0xE8F1FA, 0x7EC8F0, 0xBEE9FF, 0x7EC8F0));
                hat("winter_santa", "Winter: Weihnachtsmütze", b -> {
                        b.color(0xF2F4FA);
                        ring(b, "hat", -8.8f, 2.0f, 4.6f, 0.9f);
                        for (int i = 0; i < 6; i++) {
                                float sz = 9.0f - i * 1.2f;
                                b.color(0xD32F2F);
                                b.box("hat", -sz / 2f, -9.6f - i * 1.2f, -sz / 2f + i * 0.9f, sz, 1.2f, sz);
                        }
                        b.color(0xD32F2F);
                        b.boxRot("hat", 0f, -16.6f, 4.0f, 0.9f, 0, 0, -1.6f, 0f, -0.8f, 3.2f, 3.6f, 3.2f);
                        b.color(0xF2F4FA);
                        b.cube("hat", 0f, -14.0f, 8.6f, 2.6f, 0f);
                });
                hat("winter_antlers", "Winter: Rentiergeweih", b -> {
                        b.color(0x6D4C41);
                        for (int s = -1; s <= 1; s += 2) {
                                b.boxRot("an", s * 2.6f, -8.2f, 0f, 0, 0, -s * 0.35f, -0.4f, -6.5f, -0.4f, 0.8f, 6.5f, 0.8f);
                                b.boxRot("an", s * 3.2f, -12.0f, 0f, 0, 0, -s * 0.9f, -0.35f, -3.0f, -0.35f, 0.7f, 3.0f, 0.7f);
                                b.boxRot("an", s * 3.8f, -10.0f, 0f, 0, 0, -s * 1.1f, -0.35f, -2.5f, -0.35f, 0.7f, 2.5f, 0.7f);
                        }
                        b.color(0xD32F2F);
                        b.cube("bell", 0f, -8.6f, -4.3f, 1.2f, 0f);
                });
                hat("winter_earmuffs", "Winter: Ohrenwärmer", b -> {
                        b.color(0x3A3F4F);
                        b.box("em", -4.9f, -9.4f, -0.4f, 9.8f, 0.7f, 0.8f);
                        b.box("em", -4.9f, -9.4f, -0.4f, 0.7f, 4.4f, 0.8f);
                        b.box("em", 4.2f, -9.4f, -0.4f, 0.7f, 4.4f, 0.8f);
                        b.color(0xF2F4FA);
                        b.box("em", -6.1f, -5.7f, -1.7f, 1.5f, 3.4f, 3.4f);
                        b.box("em", 4.6f, -5.7f, -1.7f, 1.5f, 3.4f, 3.4f);
                });
                hat("winter_ushanka", "Winter: Fellmütze", b -> {
                        b.color(0x6D4C41);
                        b.box("hat", -4.9f, -10.3f, -4.9f, 9.8f, 2.4f, 9.8f);
                        b.box("hat", -5.2f, -8.4f, -5.2f, 10.4f, 1.4f, 1.0f);
                        b.box("hat", -5.2f, -8.4f, 4.2f, 10.4f, 1.4f, 1.0f);
                        b.box("flap", -5.4f, -8.4f, -4.2f, 1.2f, 6.2f, 8.4f);
                        b.box("flap", 4.2f, -8.4f, -4.2f, 1.2f, 6.2f, 8.4f);
                        b.color(0xA1887F);
                        b.box("hat", -3.6f, -10.8f, -3.6f, 7.2f, 0.6f, 7.2f);
                        b.color(0xFFD54F);
                        b.cube("badge", 0f, -9.0f, -5.4f, 1.2f, PI / 4f);
                });
                reg(new Cosmetic("winter_goggles", "Winter: Skibrille", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0x2B2F3B);
                        ring(b, "strap", -6.6f, 2.2f, 4.4f, 0.4f);
                        b.box("frame", -4.2f, -6.8f, -4.9f, 8.4f, 2.8f, 0.7f);
                        b.color(0x5EC8E8).glow(true);
                        b.box("lens", -3.8f, -6.4f, -5.2f, 3.6f, 2.0f, 0.4f);
                        b.box("lens", 0.2f, -6.4f, -5.2f, 3.6f, 2.0f, 0.4f);
                        b.glow(false);
                }));
                reg(new Cosmetic("winter_nose", "Winter: Rentiernase", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0xE53935).glow(true);
                        b.cube("nose", 0f, -2.6f, -4.7f, 1.8f, 0f);
                        b.color(0xFF8A80);
                        b.cube("nose", -0.3f, -2.9f, -5.1f, 0.5f, 0f);
                        b.glow(false);
                }));
                reg(new Cosmetic("winter_scarf_blue", "Winter: Schal Blau", Slot.CHAIN, Attach.BODY, b -> scarf(b, 0x1976D2, 0xF2F4FA)));
                reg(new Cosmetic("winter_scarf_green", "Winter: Schal Grün-Gold", Slot.CHAIN, Attach.BODY, b -> scarf(b, 0x2E7D32, 0xFFD54F)));
                reg(new Cosmetic("winter_scarf_rose", "Winter: Schal Rosa", Slot.CHAIN, Attach.BODY, b -> scarf(b, 0xEC407A, 0xFFFFFF)));
                aura("aura_winter_ice", "Winter: Eisaura", 0x7EE8FA, 0x4F8CFF);
        }

        // ------------------------------------------------ Samurai
        private static void registerSamurai() {
                cape("cape_samurai_sakura", "Samurai: Kirschblütenberg", "cape_sakura_#");
                cape("cape_samurai_torii", "Samurai: Torii-Sonnenuntergang", "cape_torii_#");
                hat("samurai_helmet", "Samurai: Kampfhelm", b -> {
                        b.color(0x8B1A1A);
                        b.box("hm", -4.9f, -10.0f, -4.9f, 9.8f, 2.4f, 9.8f);
                        b.color(0x23232B);
                        b.box("hm", -5.5f, -7.8f, -5.5f, 11.0f, 0.9f, 11.0f);
                        b.box("hm", -5.1f, -7.2f, 4.5f, 10.2f, 3.6f, 0.9f);
                        b.box("hm", -5.4f, -7.2f, -4.5f, 0.9f, 2.4f, 9.0f);
                        b.box("hm", 4.5f, -7.2f, -4.5f, 0.9f, 2.4f, 9.0f);
                        b.color(GOLD);
                        b.boxRot("cr", 0f, -9.6f, -4.95f, 0, 0, 0.7f, -3.2f, -0.3f, -0.2f, 3.4f, 0.6f, 0.5f);
                        b.boxRot("cr", 0f, -9.6f, -4.95f, 0, 0, -0.7f, -0.2f, -0.3f, -0.2f, 3.4f, 0.6f, 0.5f);
                        b.cube("cr", 0f, -9.5f, -5.0f, 1.0f, PI / 4f);
                });
                reg(new Cosmetic("samurai_oni", "Samurai: Dämonenmaske", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0xB71C1C);
                        b.box("ms", -4.4f, -6.4f, -4.7f, 8.8f, 6.0f, 0.8f);
                        b.color(0x15151C);
                        b.box("ms", -3.4f, -5.2f, -4.95f, 2.4f, 1.0f, 0.4f);
                        b.box("ms", 1.0f, -5.2f, -4.95f, 2.4f, 1.0f, 0.4f);
                        b.box("ms", -2.6f, -1.8f, -4.95f, 5.2f, 0.7f, 0.4f);
                        b.color(0xF2F2E8);
                        b.box("ms", -2.4f, -2.0f, -5.1f, 0.7f, 1.4f, 0.4f);
                        b.box("ms", 1.7f, -2.0f, -5.1f, 0.7f, 1.4f, 0.4f);
                        b.color(0xFFD54F);
                        b.boxRot("horn", -2.6f, -6.4f, -4.7f, 0, 0, -0.25f, -0.5f, -2.8f, -0.3f, 1.0f, 2.8f, 0.8f);
                        b.boxRot("horn", 2.6f, -6.4f, -4.7f, 0, 0, 0.25f, -0.5f, -2.8f, -0.3f, 1.0f, 2.8f, 0.8f);
                }));
                reg(new Cosmetic("samurai_beads", "Samurai: Gebetskette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0x8B1A1A, 0xFFD34A)));
                aura("aura_sakura", "Samurai: Blütenaura", 0xFFB7D5, 0xFF7BAA);
        }

        // ------------------------------------------------ Drache
        private static void registerDragon() {
                cape("cape_dragon_eye", "Drache: Drachenauge", "cape_dragon_#");
                wings("wings_dragon", "Drache: Glutflügel", "wings_ember");
                hat("dragon_horns", "Drache: Hörner", b -> {
                        for (int s = -1; s <= 1; s += 2) {
                                b.color(0x2A1A18);
                                b.boxRot("hn", s * 2.8f, -8.2f, -0.5f, 0, 0, -s * 0.3f, -0.7f, -3.0f, -0.7f, 1.4f, 3.0f, 1.4f);
                                b.color(0xE8DCC0);
                                b.boxRot("hn", s * 3.7f, -10.9f, -0.5f, 0, 0, -s * 0.75f, -0.55f, -3.0f, -0.55f, 1.1f, 3.0f, 1.1f);
                                b.color(0xFF7A1A).glow(true);
                                b.boxRot("hn", s * 5.4f, -12.8f, -0.5f, 0, 0, -s * 1.15f, -0.3f, -1.8f, -0.3f, 0.6f, 1.8f, 0.6f);
                                b.glow(false);
                        }
                });
                reg(new Cosmetic("dragon_fang", "Drache: Reißzahn-Kette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0xC9A24B, 0x01FF5A1A)));
                aura("aura_dragon", "Drache: Feueraura", 0xFF7A1A, 0xFFD34A);
        }

        // ------------------------------------------------ Sternenmädchen
        private static void registerStar() {
                cape("cape_star_night", "Stern: Sternennacht", "cape_starnight_#");
                cape("cape_star_candy", "Stern: Herzbonbon", "cape_candy_#");
                wings("wings_star", "Stern: Sternenflügel", "wings_star");
                hat("star_bow", "Stern: Riesenschleife", b -> {
                        b.color(0xFF5FA2);
                        b.box("bw", -1.0f, -10.0f, -1.0f, 2.0f, 2.0f, 2.0f);
                        b.boxRot("bw", 0f, -9.0f, 0f, 0, 0, -0.35f, -6.0f, -2.6f, -0.8f, 6.0f, 3.6f, 1.6f);
                        b.boxRot("bw", 0f, -9.0f, 0f, 0, 0, 0.35f, 0f, -2.6f, -0.8f, 6.0f, 3.6f, 1.6f);
                        b.color(0xFFC1E3);
                        b.boxRot("bw", 0f, -9.0f, 0f, 0, 0, -0.35f, -5.0f, -2.0f, -0.9f, 3.0f, 2.2f, 0.4f);
                        b.boxRot("bw", 0f, -9.0f, 0f, 0, 0, 0.35f, 2.0f, -2.0f, -0.9f, 3.0f, 2.2f, 0.4f);
                        b.color(GOLD).glow(true);
                        b.cube("st", 0f, -9.0f, -1.2f, 1.6f, PI / 4f);
                        b.glow(false);
                });
                reg(new Cosmetic("star_glasses", "Stern: Sternbrille", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0xFFE04A).glow(true);
                        for (int s = -1; s <= 1; s += 2) {
                                b.cube("gl", s * 2.0f, -4.6f, -4.7f, 2.6f, PI / 4f);
                                b.cube("gl", s * 2.0f, -4.6f, -4.7f, 2.6f, 0f);
                        }
                        b.box("br", -0.6f, -4.9f, -4.7f, 1.2f, 0.5f, 0.4f);
                        b.glow(false);
                        b.color(0xFFC1E3);
                        ring(b, "strap", -5.1f, 0.4f, 4.3f, 0.3f);
                }));
                reg(new Cosmetic("star_choker", "Stern: Sternenkette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0xFFC1E3, 0x01FFE04A)));
                aura("aura_star", "Stern: Sternenaura", 0xFF9AD5, 0xFFE04A);
        }

        // ------------------------------------------------ Cyber
        private static void registerCyber() {
                cape("cape_cyber_grid", "Cyber: Neon-Horizont", "cape_cybergrid_#");
                cape("cape_cyber_rain", "Cyber: Datenregen", "cape_cyberrain_#");
                wings("wings_cyber", "Cyber: Neonflügel", "wings_cyber");
                reg(new Cosmetic("cyber_visor", "Cyber: Visier", Slot.FACE, Attach.HEAD, b -> {
                        b.color(0x15182A);
                        b.box("vs", -4.5f, -6.0f, -4.9f, 9.0f, 2.6f, 0.9f);
                        b.box("vs", -4.6f, -6.0f, -4.4f, 0.8f, 2.6f, 8.8f);
                        b.box("vs", 3.8f, -6.0f, -4.4f, 0.8f, 2.6f, 8.8f);
                        b.color(0x39E6FF).glow(true);
                        b.box("vs", -4.0f, -5.6f, -5.2f, 8.0f, 1.6f, 0.4f);
                        b.glow(false);
                }));
                hat("cyber_halo", "Cyber: Neon-Heiligenschein", b -> {
                        b.color(0x39E6FF).glow(true);
                        ring(b, "hl", -13.0f, 0.6f, 3.6f, 0.6f);
                        b.color(0xFF3BF0);
                        ring(b, "hl", -13.0f, 0.6f, 2.6f, 0.4f);
                        b.glow(false);
                });
                reg(new Cosmetic("cyber_chain", "Cyber: Neonkette", Slot.CHAIN, Attach.BODY,
                                b -> bindingChains(b, 0x39E6FF, 0x01FF3BF0)));
                aura("aura_cyber", "Cyber: Neonaura", 0x39FFE6, 0xFF3BF0);
        }

        // ------------------------------------------------ Anime-Serien (eigenständige Fanart-Hommagen)
        /** Bandana mit Stoffring, Knoten, wehenden Enden und texturierter Emblem-Platte. */
        static void animeBandana(String id, String name, String plate, int c1, int c2) {
                reg(new Cosmetic(id, name, Slot.HAT, Attach.HEAD, b -> {
                        b.texture(plate);
                        b.color(c1);
                        ring(b, "band", -7.8f, 1.9f, 4.4f, 0.5f);
                        b.color(c2);
                        ring(b, "hem", -6.2f, 0.35f, 4.45f, 0.5f);
                        // Platte mit Emblem (Atlas-Region 6..57 x 8..31); Seitenflächen sampeln die Randfarbe
                        b.color(0xFFFFFF);
                        b.uv(6 / 64f, 8 / 64f, 58 / 64f, 32 / 64f);
                        b.box("plate", -2.6f, -7.9f, -4.75f, 5.2f, 2.4f, 0.35f);
                        b.color(c1);
                        b.box("knot", -1.1f, -7.6f, 4.4f, 2.2f, 1.6f, 1.1f);
                        float[] w = {1.6f, 1.5f, 1.3f, 1.1f};
                        ninjaTail(b, -1, w, 1.8f, c1, c2);
                        ninjaTail(b, 1, w, 1.8f, c1, c2);
                }, Cosmetics::tail));
        }

        /** Schuhe: hängen an den Beinen (laufen mit), Sohle, Zehenkappe, Schaft, Riegel und seitliche Schuh-Grafik. */
        static void animeShoes(String id, String name, String atlas, int sole, int toe, int cuff, int strap) {
                reg(new Cosmetic(id, name, Slot.SHOES, Attach.BODY, b -> {
                        b.texture(atlas);
                        for (int s = -1; s <= 1; s += 2) {
                                String tag = s < 0 ? "A" : "B";
                                b.attach(s < 0 ? Attach.RIGHT_LEG : Attach.LEFT_LEG).noUv();
                                b.color(sole);
                                b.box("sole" + tag, -2.3f, 10.8f, -4.4f, 4.6f, 1.25f, 7.0f);
                                b.color(toe);
                                b.box("toe" + tag, -2.15f, 9.3f, -4.5f, 4.3f, 1.6f, 2.0f);
                                b.color(cuff);
                                b.box("cuff" + tag, -2.25f, 6.5f, -2.3f, 4.5f, 3.0f, 4.6f);
                                b.box("cuff" + tag, -2.2f, 9.3f, -2.6f, 4.4f, 1.6f, 4.9f);
                                b.color(strap);
                                b.box("strap" + tag, -2.3f, 8.4f, -2.4f, 4.6f, 0.7f, 4.8f);
                                // äußere Seitenfläche: ry = -s*PI/2 richtet die Schuhspitze nach vorne
                                if (s < 0) b.uv(34 / 64f, 10 / 64f, 60 / 64f, 25 / 64f);
                                else b.uv(4 / 64f, 10 / 64f, 30 / 64f, 25 / 64f);
                                b.color(0xFFFFFF);
                                b.boxRot("side" + tag, s * 2.45f, 9.4f, -0.4f, 0, -s * PI / 2f, 0, -4.2f, -2.6f, -0.2f, 8.4f, 5.2f, 0.4f);
                        }
                        b.attach(null).noUv();
                }));
        }

        /** Flügel mit eigenem Atlas-Ausschnitt. */
        static void wingsPx(String id, String name, String atlas, int wPx, int hPx) {
                reg(new Cosmetic(id, name, Slot.WINGS, Attach.BODY, b -> pixelWings(b, atlas, wPx, hPx), Cosmetics::sorcery));
        }

        // ---------------------------------- Anime: Hunter x Hunter · Jujutsu Kaisen · One Piece · Sakura x Ninja
        private static void registerAnime() {
                // Hunter x Hunter
                cape("cape_hxh_jajanken", "Hunter x Hunter: Jajanken", "cape_hxh_jajanken_#");
                wingsPx("wings_hxh_godspeed", "Hunter x Hunter: Godspeed-Flügel", "wings_hxh_godspeed", 100, 76);
                animeBandana("bandana_hxh", "Hunter x Hunter: Jäger-Bandana", "bandana_hxh", 0x2E8B57, 0x1E5E3A);
                animeShoes("shoes_hxh", "Hunter x Hunter: Blitz-Sneaker", "shoes_hxh", 0x57E8FF, 0x2E74C8, 0xF2F6FA, 0x1E4E8C);
                // Jujutsu Kaisen
                cape("cape_jjk_hollowpurple", "Jujutsu Kaisen: Hollow Purple", "cape_jjk_hollowpurple_#");
                wingsPx("wings_jjk_crimson", "Jujutsu Kaisen: Karmesinflügel", "wings_jjk_crimson", 100, 76);
                animeBandana("bandana_jjk", "Jujutsu Kaisen: Blindfold", "bandana_jjk", 0x1A1A22, 0xC8102E);
                animeShoes("shoes_jjk", "Jujutsu Kaisen: Fluch-Sneaker", "shoes_jjk", 0x17101F, 0x26262E, 0x1A1A22, 0x9B5CF0);
                // One Piece
                cape("cape_op_gear5", "One Piece: Gear 5", "cape_op_gear5_#");
                wingsPx("wings_op_phoenix", "One Piece: Phönixflügel", "wings_op_phoenix", 100, 76);
                animeBandana("bandana_op", "One Piece: Strohhut-Bandana", "bandana_op", 0xC8102E, 0x8C0A20);
                animeShoes("shoes_op", "One Piece: Piraten-Stiefel", "shoes_op", 0xE4342E, 0xA8683C, 0xC89058, 0x8C5A2E);
                // Sakura x Ninja
                cape("cape_sakura_blossomstorm", "Sakura x Ninja: Blütensturm", "cape_sakura_blossomstorm_#");
                wingsPx("wings_sakura_petals", "Sakura x Ninja: Blütenflügel", "wings_sakura_petals", 100, 76);
                animeBandana("bandana_sakura", "Sakura x Ninja: Stirnband", "bandana_sakura", 0xF7A8C6, 0xE878A8);
                animeShoes("shoes_sakura", "Sakura x Ninja: Tabi-Schuhe", "shoes_sakura", 0xF7A8C6, 0x1C1A2E, 0x26243A, 0xE878A8);
        }

        /** Preis in Punkten (0 = kostenlos). */
        public static int priceOf(Cosmetic c) {
                switch (c.id) {
                        case "bandana": return 0;
                        case "curse_chains": return 120;
                        case "chibi_chain": return 150;
                        case "aura_curse_blue":
                        case "aura_curse_red": return 500;
                        case "cape_curse_seal": return 600;
                        case "cape_curse_moon": return 700;
                        case "cape_curse_lightning": return 900;
                        case "cape_curse_sorcerer": return 1000;
                        case "wings_curse_azure":
                        case "wings_curse_crimson": return 1800;
                        default:
                                if (c.id.startsWith("wings_")) return 1800;
                                if (c.slot == Slot.PET) return c.id.contains("dragon") || c.id.contains("sunny") || c.id.contains("fox") ? 1400 : 900;
                                if (c.slot == Slot.WEAPON) return 700;
                                if (NEW.contains(c.id)) {
                                        if (c.slot == Slot.BACK) return 1000;
                                        if (c.slot == Slot.AURA) return 950;
                                        if (c.slot == Slot.HAT) return c.id.startsWith("db_saiyan") || c.id.equals("op_strawhat") ? 600 : 450;
                                        if (c.slot == Slot.FACE) return 350;
                                        if (c.slot == Slot.CHAIN) return 400;
                                        if (c.slot == Slot.SHOES) return 400;
                                }
                                if (c.id.startsWith("shoes_")) return 300;
                                return (c.slot == Slot.BACK) ? 800 : c.slot == Slot.AURA ? 500 : c.slot == Slot.CHAIN ? 300 : 250;
                }
        }

        static void aura(PieceBuilder b, int c1, int c2) {
                for (int i = 0; i < 6; i++) {
                        b.color(i % 2 == 0 ? c1 : c2).glow(true);
                        b.boxRot("au" + i, 0, 5f, 0, 0, 0, PI / 4f, -0.4f, -1.0f, -0.4f, 0.8f, 2.0f, 0.8f);
                }
                b.glow(false);
        }

        private static void registerSorcery() {
                reg(new Cosmetic("cape_curse_lightning", "Fluch-Cape: Blitz", Slot.BACK, Attach.BODY,
                                b -> texturedCape(b, "cape_lightning_#"), Cosmetics::sorcery));
                reg(new Cosmetic("cape_curse_moon", "Fluch-Cape: Blutmond", Slot.BACK, Attach.BODY,
                                b -> texturedCape(b, "cape_moon_#"), Cosmetics::sorcery));
                reg(new Cosmetic("cape_curse_sorcerer", "Fluch-Cape: Schattenzauberer", Slot.BACK, Attach.BODY,
                                b -> texturedCape(b, "cape_sorcerer_#"), Cosmetics::sorcery));
                reg(new Cosmetic("cape_curse_seal", "Fluch-Cape: Siegel", Slot.BACK, Attach.BODY,
                                b -> texturedCape(b, "cape_seal_#"), Cosmetics::sorcery));
                reg(new Cosmetic("wings_curse_azure", "Fluchflügel: Azur", Slot.WINGS, Attach.BODY,
                                b -> pixelWings(b, "wings_azure"),
                                Cosmetics::sorcery));
                reg(new Cosmetic("wings_curse_crimson", "Fluchflügel: Purpur", Slot.WINGS, Attach.BODY,
                                b -> pixelWings(b, "wings_crimson"),
                                Cosmetics::sorcery));
                reg(new Cosmetic("curse_chains", "Silberkette", Slot.CHAIN, Attach.BODY, Cosmetics::bindingChains));
                reg(new Cosmetic("aura_curse_blue", "Fluchaura: Blau", Slot.AURA, Attach.BODY,
                                b -> aura(b, 0x4FA8FF, 0xA6E3FF), Cosmetics::sorcery));
                reg(new Cosmetic("aura_curse_red", "Fluchaura: Rot", Slot.AURA, Attach.BODY,
                                b -> aura(b, 0xFF3B5C, 0xFFB3C1), Cosmetics::sorcery));
        }

	private static void earBeanie(PieceBuilder b, int body, int inner, int fur, boolean round) {
		beanie(b, body, fur, fur, fur);
		for (int s = -1; s <= 1; s += 2) {
			b.color(body);
			if (round) b.cube("ear", s * 3.2f, -10.4f, 0f, 2.6f, 0f);
			else b.boxRot("ear", s * 2.8f, -9.8f, 0f, 0, 0, s * 0.35f, -0.9f, -2.6f, -0.9f, 1.8f, 2.6f, 1.8f);
			b.color(inner);
			b.cube("ear", s * 3.2f, -10.4f, -0.9f, 1.3f, 0f);
		}
	}

	// ------------------------------------------------ Mehr Mützen + Packs (Dämonenjäger, Abenteurer)
	private static void registerMore() {
		hat("beanie_orange", "Winter: Mütze Orange", b -> beanie(b, 0xFB8C00, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF));
		hat("beanie_yellow", "Winter: Mütze Gelb", b -> beanie(b, 0xFDD835, 0x212121, 0x212121, 0x212121));
		hat("beanie_mint", "Winter: Mütze Mint", b -> beanie(b, 0x4DB6AC, 0xFFFFFF, 0xE0F2F1, 0xFFFFFF));
		hat("beanie_navy", "Winter: Mütze Navy", b -> beanie(b, 0x1A237E, 0xFFD54F, 0x3949AB, 0xFFD54F));
		hat("beanie_grey", "Winter: Mütze Grau", b -> beanie(b, 0x757575, 0xFFFFFF, 0xBDBDBD, 0xFFFFFF));
		hat("beanie_cream", "Winter: Mütze Creme", b -> beanie(b, 0xF5E6C8, 0x8D6E63, 0xFFFFFF, 0x8D6E63));
		hat("beanie_cat", "Winter: Katzenmütze", b -> earBeanie(b, 0x212121, 0xF48FB1, 0x424250, false));
		hat("beanie_bear", "Winter: Bärenmütze", b -> earBeanie(b, 0x8D6E63, 0xD7B8A8, 0xA1887F, true));
		hat("beanie_neon", "Cyber: Neon-Mütze", b -> { beanie(b, 0x15182A, 0x39E6FF, 0x15182A, 0xFF3BF0); });
		cape("cape_slayer_slash", "Dämonenjäger: Klingenschnitt", "cape_slayer_slash_#");
		cape("cape_slayer_haori", "Dämonenjäger: Wabenmuster", "cape_slayer_haori_#");
		hat("slayer_band", "Dämonenjäger: Kampfstirnband", b -> {
			b.color(0x7A1020);
			ring(b, "band", -7.4f, 1.8f, 4.4f, 0.5f);
			b.color(0xE8E0D0);
			b.box("plate", -2.2f, -7.5f, -4.65f, 4.4f, 1.9f, 0.3f);
		});
		reg(new Cosmetic("slayer_mask", "Dämonenjäger: Halbmaske", Slot.FACE, Attach.HEAD, b -> {
			b.color(0xEDE6D8);
			b.box("ms", -4.4f, -3.6f, -4.6f, 8.8f, 3.8f, 0.7f);
			b.color(0xC62828);
			b.box("ms", -0.2f, -3.6f, -4.95f, 0.4f, 3.8f, 0.3f);
			b.box("ms", -3.2f, -2.4f, -4.95f, 2.2f, 0.4f, 0.3f);
			b.box("ms", 1.0f, -2.4f, -4.95f, 2.2f, 0.4f, 0.3f);
			b.color(0x15151C);
			b.boxRot("horn", -3.0f, -3.6f, -4.6f, 0, 0, -0.3f, -0.4f, -2.0f, -0.3f, 0.8f, 2.0f, 0.8f);
			b.boxRot("horn", 3.0f, -3.6f, -4.6f, 0, 0, 0.3f, -0.4f, -2.0f, -0.3f, 0.8f, 2.0f, 0.8f);
		}));
		reg(new Cosmetic("slayer_beads", "Dämonenjäger: Perlenkette", Slot.CHAIN, Attach.BODY,
				b -> bindingChains(b, 0x3A3A44, 0x01E53935)));
		aura("aura_slayer", "Dämonenjäger: Flammenaura", 0xFF3B30, 0xFFB020);
		cape("cape_hunter_map", "Abenteurer: Kompasskarte", "cape_hunter_map_#");
		cape("cape_hunter_forest", "Abenteurer: Glühwürmchenwald", "cape_hunter_forest_#");
		hat("hunter_cap", "Abenteurer: Kappe", b -> {
			b.color(0x2E7D32);
			b.box("cap", -4.6f, -9.8f, -4.6f, 9.2f, 2.0f, 9.2f);
			b.color(0x1B5E20);
			b.box("cap", -4.0f, -10.6f, -4.0f, 8.0f, 0.8f, 8.0f);
			b.box("cap", -4.4f, -8.0f, -6.6f, 8.8f, 0.7f, 2.4f);
			b.color(0xFFD54F);
			b.cube("badge", 0f, -9.0f, -4.8f, 1.2f, PI / 4f);
		});
		reg(new Cosmetic("hunter_goggles", "Abenteurer: Fliegerbrille", Slot.FACE, Attach.HEAD, b -> {
			b.color(0x5D4037);
			ring(b, "strap", -5.8f, 1.0f, 4.4f, 0.4f);
			b.color(0xB08D57);
			b.cube("lens", -2.0f, -5.0f, -4.8f, 2.8f, 0f);
			b.cube("lens", 2.0f, -5.0f, -4.8f, 2.8f, 0f);
			b.color(0x9FE6FF).glow(true);
			b.cube("lens", -2.0f, -5.0f, -5.2f, 1.9f, 0f);
			b.cube("lens", 2.0f, -5.0f, -5.2f, 1.9f, 0f);
			b.glow(false);
		}));
		reg(new Cosmetic("hunter_compass", "Abenteurer: Kompass-Kette", Slot.CHAIN, Attach.BODY,
				b -> bindingChains(b, 0xC9A24B, 0xE8B83A)));
		aura("aura_hunter", "Abenteurer: Waldaura", 0x7CFF6B, 0xE8FF8A);
	}

        static {
                registerAll();
                registerSorcery();
                registerWinter();
                registerPirates();
                registerNinja();
                registerWinter2();
                registerSamurai();
                registerDragon();
                registerStar();
                registerCyber();
                registerAnime();
                registerMore();
                markNew = true;
                AnimeItems.register();
                Pets.register(Cosmetics::reg);
                markNew = false;
        }

        private Cosmetics() {
        }
}
