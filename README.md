# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 1.21.11: ein Cosmetics-Store direkt im Spiel — Hüte, Brillen, Ketten, Auren, Capes, Flügel, **Schuhe**, **Begleiter** und Skin-Wechsler, mit vier Anime-Kollektionen. Alles ist **nur lokal sichtbar** (nur du siehst deine Cosmetics).

## Features

- **Levora Store** (Standard: `K`): Reiter pro Slot, Anime-Packs, **Suche**, **Tagesangebot (-40 %)**, Seltenheiten (Gewöhnlich → Mythisch), „NEU“-Badges, **3D-Vorschaubilder** (drehen sich beim Hovern), Live-Vorschau, Punkte-Shop, Pack-Rabatt (-25 %)
- **Emotes** mit Effekten – **Emote-Rad** (Standard: `B`), im Store kaufbar und als Vorschau abspielbar:
  Winken, Verbeugen, Klatschen (gratis) · Gear-5-Tanz, Gum-Gum-Pistole, Königshaki · Ninja-Lauf, Spiralkugel, Fingerzeichen ·
  Hollow Purple, Gebietserweiterung · Kamehameha, Power-Up · Jajanken · Wasseratmung
- **Einstellungen / Mod-Menü** (Store → ⚙, `/levora` oder ⚙ im Pause-Menü): festlegen, wie der Store erreichbar ist
  (Taste, Button im Pause-Menü, Button im Inventar links/rechts, Chat-Befehle `/cosmetics`, `/emote`, `/levora`),
  Emote-Kamera, alle Cosmetics ausblenden
- **Anime-Kollektionen** (eigene Fanart-Hommagen, keine Assets von Drittanbietern):
  - **One Piece** – Strohhut, Feuerfaust-Hut, Chirurgen-Mütze, Marine-Mütze, Narbe, Jolly-Roger-Anhänger, Drei Schwerter, Königshaki-/Gear-5-Aura, Capes (Strohhut-Flagge, Steckbrief, Marine-Mantel, Gear 5), Begleiter (Rentier-Doktor, Teleschnecke, Gum-Gum-Frucht, Mini-Sonnenschiff)
  - **Naruto** – Blatt-Stirnband, Hokage-Hut, Wanderer-Strohhut, Sharingan, Schnurrhaare, Kopier-Ninja-Maske, Kristall-Kette, Kunai-Holster, Riesen-Shuriken, Capes (Rote Wolken, Hokage-Mantel, Fuchs-Chakra), Chakra-Flügel, Ninja-Sandalen, Begleiter (Neunschwänziger Fuchs, Kröten-Kumpel)
  - **Dragon Ball** – Saiyajin-Haare (gold/blau/schwarz), Scouter, Dragonball-Kette, Kampfstab, Saiyajin-/Göttliche Aura, Capes (Kamehameha, Sieben Kugeln, Saiyajin-Aura), Ki-Flügel, Kampfstiefel, Begleiter (Flugwolke, Wunschdrache)
  - **Jujutsu Kaisen**, **Hunter x Hunter**, **Dämonenjäger**, **Sakura x Ninja** – je Capes, Masken, Waffen, Auren, Begleiter
- **Begleiter als echte 3D-Voxel-Modelle**: laufen mit (Beine im Takt, hüpfen), Köpfe schauen umher, Schwänze wedeln, Flügel schlagen, fliegende Begleiter schweben
- **Capes mit Stoff-Physik**: 4 Segmente, Welle läuft nach unten, wehen beim Laufen, Kragen auf den Schultern; neue Capes in 80×128 mit Falten-Schattierung
- **Schuhe laufen mit den Beinen mit**, neue Slots **Gesicht** und **Waffen**
- **Skin ändern im Spiel**: per Spielername, URL oder Dateipfad (klassisch/slim)
- Config: `config/levoracosmetics.json`

## Anime-Texturen

Capes, Flügel, Bandana-Embleme und Schuhe werden deterministisch aus Python generiert (`tools/anime-gen/`, benötigt Pillow):

```bash
python tools/anime-gen/main.py
```

## Download (fertige Jar, kein Gradle nötig)

1. Tab **Actions** → neuester grüner Lauf auf dem passenden Branch
2. Unten bei **Artifacts** → `levora-cosmetics-jar` herunterladen und entpacken
3. `levora-cosmetics-mc1.21.11-1.1.0.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 1.21.11 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc1.21.11-1.1.0.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Cosmetic-Definitionen (`Cosmetics.java`, `AnimeItems.java`, `Pets.java`), Modell-Teile, Geometrie-Renderer, `ModelRaster` (Software-Renderer für 3D-Vorschaubilder)
- `emote/` – Emotes (Posen + Effekte) und Abspieler
- `screen/` – Levora Store, Emote-Rad, Einstellungen und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/anime-gen/` – Python-Generator für die Anime-Pixel-Texturen
- `assets/levoracosmetics/textures/` – Pixel-Art-Texturen (Capes, Flügel-Atlanten, Embleme, Schuhe, Begleiter)

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
