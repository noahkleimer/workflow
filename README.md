# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 1.21.11: ein Cosmetics-Store direkt im Spiel — Hüte, Brillen, Ketten, Auren, Capes, Flügel, **Schuhe**, **Begleiter** und Skin-Wechsler, mit vier Anime-Kollektionen. Alles ist **nur lokal sichtbar** (nur du siehst deine Cosmetics).

## Features

- **Levora Store** (Standard: `K`): Kategorien links, scrollbares Kartenraster mit **3D-Vorschaubildern**, rechts die drehbare Live-Vorschau deines Spielers mit Anprobe, Kaufen und Anlegen. Die Vorschaubilder werden einmal im Hintergrund erzeugt und als Textur gecacht – das GUI läuft flüssig.
- **Nur sechs Kategorien:**
  - **Bundles** – je ein komplettes Set (Cape, Hut, Flügel, Pet, Kette) mit 30 % Rabatt:
    Strohhut-Pirat (One Piece), Schatten-Ninja (Naruto), Saiyajin-Krieger (Dragon Ball), Fluch-Meister (Jujutsu Kaisen), Dämonenjäger (Demon Slayer), Hunter (Hunter x Hunter), Himmlisch
  - **Capes** (12) – Stoff-Physik mit 4 Segmenten, animierte 80×128-Motive
  - **Hüte** (11) – Strohhut, Ninja-Stirnband, Super-Saiyajin-Haare, Augenbinde, Fuchsmaske, Krone, Heiligenschein …
  - **Flügel** (10) – Feder-, Energie- und Hautflügel aus Pixel-Spalten, schlagen beim Laufen
  - **Pets** (9) – animierte 3D-Voxel-Pets (laufen, schauen, wedeln, fliegen)
  - **Ketten** (9) – Anhänger pendeln beim Laufen, Richter-Ketten an der Hand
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
3. `levora-cosmetics-mc1.21.11-1.2.0.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc1.21.11-1.2.0.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Registry (`Cosmetics.java`, `Bundle.java`), Modelle (`Capes`, `Hats`, `Wings`, `Pets`, `Chains`), Geometrie-Renderer, `ModelRaster` (Software-Renderer für die Vorschaubilder)
- `screen/` – Levora Store, Einstellungen und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/cosmetic-gen/` – Python-Generator für die Cape-Texturen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlanten, Embleme, Schuhe, Begleiter)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
