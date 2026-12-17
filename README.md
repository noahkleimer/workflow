# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 1.21.11: ein Cosmetics-Store direkt im Spiel — Hüte, Brillen, Ketten, Auren, Capes, Flügel, **Schuhe**, **Begleiter** und Skin-Wechsler, mit Anime-, Meme- und Fantasy-Kollektionen. Über den Levora-Server sehen auch andere Spieler mit der Mod deine Cosmetics.

## Features

- **Levora Store** (Standard: `K`): Kategorien links, scrollbares Kartenraster mit **3D-Vorschaubildern**, rechts die drehbare Live-Vorschau deines Spielers mit Anprobe, Kaufen und Anlegen. Die Vorschaubilder werden einmal im Hintergrund erzeugt und als Textur gecacht – das GUI läuft flüssig.
- **Sieben Kategorien:**
  - **Bundles** (16) – je ein komplettes Set (Cape, Hut, Flügel, Pet, Kette) mit 30 % Rabatt:
    **KLM Collection (gratis)**, Winterzauber, Pro-Gamer, Astronaut, Schattenkrieger, Strohhut-Pirat (One Piece), Schatten-Ninja (Naruto), Saiyajin-Krieger (Dragon Ball), Fluch-Meister (Jujutsu Kaisen), Dämonenjäger (Demon Slayer), Hunter (Hunter x Hunter), Aufklärungstrupp (Attack on Titan), Seelenreaper (Bleach), Teufelsjäger (Chainsaw Man), Meme-Lord (Memes), Himmlisch
  - **Capes** (30) – Stoff-Physik mit 4 Segmenten, animierte 80×128-Motive (u. a. Code-Regen, RGB, Lavastrom, Gewitter, Tusche-Drache, Winternacht)
  - **Hüte** (39) – Strohhut, Super-Saiyajin-Haare, Oni-Maske, Astronautenhelm, Gaming-Headset, Froschmütze, Weihnachtsmütze, Eiskrone, KLM Bandana + Pixel-Brille …
  - **Flügel** (26) – Feder-, Energie-, Haut-, Kristall-, Neon-, RGB-, Sternen- und Schmetterlingsflügel, leicht gewölbt, schlagen beim Laufen
  - **Pets** (30) – animierte 3D-Voxel-Pets mit runden Körpern (Pinguin, Mini-Roboter, Axolotl, Winkekatze, Kung-Fu-Panda, Eisdrache, Capybara …)
  - **Ketten** (26) – Anhänger pendeln oder drehen sich (Gamepad, Mini-Planet, Mini-Katana, Yin & Yang, Schneeflocke …)
  - **Tänze** (17) – Emote-Rad mit Taste `B` (oder `/tanz`): Griddy, L-Tanz, Twerk, Floss, Dab, Roboter, Moonwalk, Kosaken-Kick, Disco, Headbang … Winken, Verbeugen und Klatschen sind gratis. Bewegen oder Schleichen beendet den Tanz; optional wechselt die Kamera in die Third-Person-Ansicht. Andere Levora-Spieler sehen deinen Tanz über den Levora-Server (ab Server 1.1.0).
  - Neue Teile tragen im Store ein **NEU**-Badge
- **Levora-Icon am Namen**: eigenes Icon vor deinem Namen (Namensschild in F5 und Tab-Liste), in den Einstellungen abschaltbar.
- **Online-Sync**: Über den Levora-Server sehen sich alle Spieler mit der Mod gegenseitig Cosmetics und Icon. Anmeldung automatisch über Mojang, wie bei Minecraft-Servern. Der Standard-Server ist eingebaut; ein anderer lässt sich in `/levora` eintragen. Läuft der Server nicht, funktioniert die Mod normal weiter.
- **Einstellungen / Mod-Menü** (Store → ⚙, `/levora` oder ⚙ im Pause-Menü): festlegen, wie der Store erreichbar ist
  (Taste, Button im Pause-Menü, Button im Inventar links/rechts, Chat-Befehle `/cosmetics`, `/levora` und `/tanz`), Cosmetics ausblenden, Tanz-Kamera, Skin ändern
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
3. `levora-cosmetics-mc1.21.11-1.5.0.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc1.21.11-1.5.0.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Registry (`Cosmetics.java`, `Bundle.java`), Modelle (`Capes`, `Hats`, `Wings`, `Pets`, `Chains`), Tänze (`Dances`), Geometrie-Renderer, `ModelRaster` (Software-Renderer für die Vorschaubilder)
- `screen/` – Levora Store, Einstellungen und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/cosmetic-gen/` – Python-Generator für die Cape-Texturen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlanten, Embleme, Schuhe, Begleiter)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
