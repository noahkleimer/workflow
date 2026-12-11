# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 26.3: ein Cosmetics-Store direkt im Spiel — Hüte, Brillen, Ketten, Auren, Capes, Flügel, **Schuhe**, **Begleiter** und Skin-Wechsler, mit vier Anime-Kollektionen. Alles ist **nur lokal sichtbar** (nur du siehst deine Cosmetics).

## Features

- **Levora Store** (Standard: `K`, in *Steuerung → Levora Cosmetics* frei belegbar): Filterleiste, Kategorien-Sidebar, Kartenraster, Live-Vorschau, Punkte-Shop
- **4 Anime-Kollektionen** (je 5 Items, komplett eigene Pixel-Art — keine Assets von Drittanbietern):
  - **Hunter x Hunter** — Jajanken-Cape, Godspeed-Flügel, Jäger-Bandana, Blitz-Sneaker, Nen-Frosch
  - **Jujutsu Kaisen** — Hollow-Purple-Cape, Karmesinflügel, Blindfold-Bandana, Fluch-Sneaker, Göttlicher Hund
  - **One Piece** — Gear-5-Cape, Phönixflügel, Strohhut-Bandana, Piraten-Stiefel, Piraten-Rentier
  - **Sakura x Ninja** — Blütensturm-Cape, Blütenflügel, Ninja-Stirnband, Tabi-Schuhe, Blütenfuchs
- **Animationen**: Capes und Begleiter laufen mit 6 Frames (10 fps), Flügel schlagen mit dem Lauf, Bandana-Bänder wehen
- **Weitere Kollektionen**: Fluch, Winter, Piraten, Ninja, Samurai, Drache, Stern, Cyber
- **Skin ändern im Spiel**: per Spielername, URL oder Dateipfad (klassisch/slim), Liste der zuletzt benutzten Skins
- Config: `config/levoracosmetics.json`

## Anime-Texturen

Die Anime-Pixel-Texturen (60 PNGs: Capes, Flügel, Bandana-Embleme, Schuhe, Begleiter) werden deterministisch aus Python generiert (`tools/anime-gen/`, benötigt Pillow):

```bash
python tools/anime-gen/main.py
```

Der GitHub-Actions-Build erzeugt sie automatisch vor dem Kompilieren und committet sie ins Repo.

## Download (fertige Jar, kein Gradle nötig)

1. Tab **Actions** → neuester grüner Lauf auf dem passenden Branch
2. Unten bei **Artifacts** → `levora-cosmetics-jar` herunterladen und entpacken
3. `levora-cosmetics-mc1.21.11-1.0.6.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc1.21.11-1.0.6.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Cosmetic-Definitionen (`Cosmetics.java` inkl. Anime-Kollektionen), Modell-Teile, eigener Geometrie-Renderer
- `screen/` – Levora Store und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/anime-gen/` – Python-Generator für die Anime-Pixel-Texturen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlanten, Embleme, Schuhe, Begleiter)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
