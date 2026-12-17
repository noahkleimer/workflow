# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 26.3: ein Cosmetics-Store direkt im Spiel — Hüte, Brillen, Ketten, Auren, Capes, Flügel, **Schuhe**, **Begleiter** und Skin-Wechsler, mit Anime-, Meme- und Fantasy-Kollektionen. Ohne Server sind die Cosmetics nur für dich sichtbar; mit dem Levora-Server (`backend/`) sehen sie auch andere Spieler mit der Mod.

## Features

- **Levora Store** (Standard: `K`): Kategorien links, scrollbares Kartenraster mit **3D-Vorschaubildern**, rechts die drehbare Live-Vorschau deines Spielers mit Anprobe, Kaufen und Anlegen. Die Vorschaubilder werden einmal im Hintergrund erzeugt und als Textur gecacht – das GUI läuft flüssig.
- **Nur sechs Kategorien:**
  - **Bundles** – je ein komplettes Set (Cape, Hut, Flügel, Pet, Kette) mit 30 % Rabatt:
    Strohhut-Pirat (One Piece), Schatten-Ninja (Naruto), Saiyajin-Krieger (Dragon Ball), Fluch-Meister (Jujutsu Kaisen), Dämonenjäger (Demon Slayer), Hunter (Hunter x Hunter), Aufklärungstrupp (Attack on Titan), Seelenreaper (Bleach), Teufelsjäger (Chainsaw Man), Meme-Lord (Memes), Himmlisch
  - **Capes** (19) – Stoff-Physik mit 4 Segmenten, animierte 80×128-Motive (u. a. Stonks, Polarlicht, Neon-Sonnenuntergang)
  - **Hüte** (20) – Strohhut, Super-Saiyajin-Haare, Hollow-Maske, Kettensägen-Kopf, Deal-With-It-Brille, Pylonen-Hut, Zaubererhut, Wikingerhelm, Samurai-Kabuto …
  - **Flügel** (16) – Feder-, Energie-, Haut-, Kristall-, Galaxie- und 8-Bit-Flügel, leicht gewölbt, schlagen beim Laufen
  - **Pets** (17) – animierte 3D-Voxel-Pets mit runden Körpern (Capybara mit Orange, Doge, Gummi-Ente, Mini-Titan, Leuchtqualle …)
  - **Ketten** (15) – Anhänger pendeln beim Laufen (Gold-Bling, Kette des Schicksals, Unendlichkeit …)
  - Neue Teile tragen im Store ein **NEU**-Badge
- **Levora-Icon am Namen**: eigenes Icon vor deinem Namen (Namensschild in F5 und Tab-Liste), in den Einstellungen abschaltbar.
- **Online-Sync** (optional): Mit dem Levora-Server (`backend/`, Python ohne Zusatzpakete) sehen sich alle Spieler mit der Mod gegenseitig Cosmetics und Icon. Anmeldung automatisch über Mojang, wie bei Minecraft-Servern. Standard-Server ist eingebaut, eigener Server in `/levora` eintragbar; Anleitung in [`backend/README.md`](backend/README.md).
- **Einstellungen / Mod-Menü** (Store → ⚙, `/levora` oder ⚙ im Pause-Menü): festlegen, wie der Store erreichbar ist
  (Taste, Button im Pause-Menü, Button im Inventar links/rechts, Chat-Befehle `/cosmetics` und `/levora`), Cosmetics ausblenden, Skin ändern
- **Skin ändern im Spiel**: per Spielername, URL oder Dateipfad (klassisch/slim)
- Alle Fan-Designs sind eigene Hommagen aus Quadern bzw. selbst generierten Texturen.
- Config: `config/levoracosmetics.json`

## Cape-Texturen

Die Cape-Motive werden deterministisch aus Python generiert (`tools/cosmetic-gen/`, benötigt Pillow):

```bash
python tools/cosmetic-gen/main.py
```

## Download (fertige Jar, kein Gradle nötig)

1. Tab **Actions** → neuester grüner Lauf auf dem passenden Branch
2. Unten bei **Artifacts** → `levora-cosmetics-jar` herunterladen und entpacken
3. `levora-cosmetics-mc26.3-1.4.1.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc26.3-1.4.1.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Registry (`Cosmetics.java`, `Bundle.java`), Modelle (`Capes`, `Hats`, `Wings`, `Pets`, `Chains`), Geometrie-Renderer, `ModelRaster` (Software-Renderer für die Vorschaubilder)
- `screen/` – Levora Store, Einstellungen und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/cosmetic-gen/` – Python-Generator für die Cape-Texturen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlanten, Embleme, Schuhe, Begleiter)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
