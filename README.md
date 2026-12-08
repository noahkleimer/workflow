# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 1.21.11: ein Cosmetics-Menü direkt im Spiel, mit Capes, Flügeln, Ketten, Hüten, Auren, Emotes und Skin-Wechsler. Alles ist **nur lokal sichtbar** (nur du siehst deine Cosmetics).

## Features

- **Cosmetics-Menü** (Standard: `K`, in *Steuerung → Levora Cosmetics* frei belegbar)
- **Emote-Rad** (Standard: `B`): Wave, Disco, Robot, Hips, Jumping Jack, Bow
- **Skin ändern im Spiel**: per Spielername, URL oder Dateipfad (klassisch/slim), Liste der zuletzt benutzten Skins
- **Fluch-Kollektion** (Pixel-Art):
  - animierte Capes: *Blitz*, *Blutmond*, *Siegel*, *Schattenzauberer*
  - Flügel *Azur* und *Purpur* mit Flügelschlag
  - Auren (blau / rot), *Silberkette*, Sakura-Bandana, Chibi-Kette
- Config: `config/levoracosmetics.json`

## Download (fertige Jar, kein Gradle nötig)

1. Tab **Actions** → neuester grüner Lauf auf dem passenden Branch
2. Unten bei **Artifacts** → `levora-cosmetics-jar` herunterladen und entpacken
3. `levora-cosmetics-1.0.1.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 21.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-1.0.1.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Cosmetic-Definitionen (`Cosmetics.java`), Modell-Teile, eigener Geometrie-Renderer, Emotes
- `screen/` – Menü, Emote-Rad, Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering und Emote-Posen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlas, Ketten)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
