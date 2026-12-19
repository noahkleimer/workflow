# Levora Cosmetics

Client-seitige **Fabric-Mod** für Minecraft 1.21.11: ein Cosmetics-Store direkt im Spiel — Capes, Hüte, Flügel, Pets, Ketten und Tänze in fünf Kollektionen aus One Piece und Blue Lock, mit echter Physik. Über den Levora-Server sehen auch andere Spieler mit der Mod deine Cosmetics.

## Features

- **Levora Store** (Standard: `K`): Kategorien links, scrollbares Kartenraster mit **3D-Vorschaubildern**, rechts die drehbare Live-Vorschau deines Spielers mit Anprobe, Kaufen und Anlegen. Die Vorschaubilder werden einmal im Hintergrund erzeugt und als Textur gecacht – das GUI läuft flüssig.
- **Fünf Kollektionen, je ein Teil pro Kategorie** (Bundle = alle fünf Teile mit 30 % Rabatt):
  | Bundle | Cape | Hut | Flügel | Pet | Kette |
  |---|---|---|---|---|---|
  | Strohhut-Kapitän (One Piece) | Strohhut-Flagge | Strohhut | Phönixflügel | Rentier-Doktor | Piraten-Dublone |
  | Drei-Schwerter-Kämpfer (One Piece) | Drei-Schwerter-Cape | Schwertkämpfer-Bandana | Drachen-Wirbel | Teleschnecke | Drei-Schwerter-Anhänger |
  | Feuerfaust (One Piece) | Feuerfaust-Cape | Feuerfaust-Cowboyhut | Feuerfaust-Flügel | Teufelsfrucht | Rote Perlenkette |
  | Ego-Stürmer (Blue Lock) | Ego-Trikot | Stürmer-Haare | Ego-Blitz | Fußball-Kumpel | Ego-Puzzleteil |
  | Monster-Dribbler (Blue Lock) | Monster-Cape | Monster-Dribbler-Haare | Monster-Schatten | Schatten-Monster | Goldener Schuh |
- **Physik** (pro Spieler, feste 120-Hz-Teilschritte, auch für andere Levora-Spieler):
  - **Capes**: 8 Stoff-Segmente mit Federn – Fahrtwind hebt das Cape, Bremsen schleudert es nach vorne, Kurven schwingen es zur Seite, beim Schleichen liegt es nicht im Körper. Außenseite und Futter mit eigener Textur (160×128, 6 Frames).
  - **Flügel**: zweigliedrig mit Gelenk – kräftige Schläge beim Springen, ausgebreitet gleiten beim Fallen, eingeklappt beim Schleichen, im Wind nach hinten gelegt.
  - **Pets**: bleiben durch Trägheit zurück und laufen hinterher, drehen sich in Laufrichtung, schwingen in Kurven nach außen; mehrgliedrige Schwänze wehen im Wind.
  - **Ketten**: Anhänger hängt als Pendel am Hals, die Glieder folgen.
  - **Hüte**: Stirnband-Enden und Quasten wehen und pendeln.
- **Tänze** (5) – Emote-Rad mit Taste `B` (oder `/tanz`): Winken (gratis), Griddy, L-Tanz, Twerk, Floss. Bewegen oder Schleichen beendet den Tanz; optional wechselt die Kamera in die Third-Person-Ansicht.
- **Levora-Icon am Namen**: eigenes Icon vor deinem Namen (Namensschild in F5 und Tab-Liste), in den Einstellungen abschaltbar.
- **Online-Sync**: Über den Levora-Server sehen sich alle Spieler mit der Mod gegenseitig Cosmetics und Icon. Anmeldung automatisch über Mojang, wie bei Minecraft-Servern. Der Standard-Server ist eingebaut; ein anderer lässt sich in `/levora` eintragen. Läuft der Server nicht, funktioniert die Mod normal weiter.
- **Einstellungen / Mod-Menü** (Store → ⚙, `/levora` oder ⚙ im Pause-Menü): festlegen, wie der Store erreichbar ist
  (Taste, Button im Pause-Menü, Button im Inventar links/rechts, Chat-Befehle `/cosmetics`, `/levora` und `/tanz`), Cosmetics ausblenden, Tanz-Kamera, Skin ändern
- **Skin ändern im Spiel**: per Spielername, URL oder Dateipfad (klassisch/slim)
- Alle Fan-Designs sind eigene Hommagen aus Quadern bzw. selbst generierten Texturen.
- Config: `config/levoracosmetics.json`

## Cape-Texturen

Die Cape-Motive werden deterministisch aus Python generiert (`tools/cosmetic-gen/`, benötigt Pillow und NumPy):

```bash
python tools/cosmetic-gen/main.py
```

## Download (fertige Jar, kein Gradle nötig)

1. Tab **Actions** → neuester grüner Lauf auf dem passenden Branch
2. Unten bei **Artifacts** → `levora-cosmetics-jar` herunterladen und entpacken
3. `levora-cosmetics-mc1.21.11-1.8.0.jar` in den Ordner `mods/` legen

Benötigt: Fabric Loader, **Fabric API**, Java 25.

## Branches

| Branch | Minecraft | Java |
|---|---|---|
| `main` | 26.3 | 25 |
| `mc-1.21.11` | 1.21.11 | 21 |

## Selbst bauen

Gradle 9.x (oder IntelliJ): `gradle build` → `build/libs/levora-cosmetics-mc1.21.11-1.8.0.jar`. Ohne lokales Gradle baut GitHub Actions bei jedem Push (`.github/workflows/build.yml`).

## Struktur

- `cosmetic/` – Registry (`Cosmetics.java`, `Bundle.java`), Modelle (`Capes`, `Hats`, `Wings`, `Pets`, `Chains`), Physik (`Physics`, `Motion`, `Rig`), Tänze (`Dances`), Geometrie-Renderer, `ModelRaster` (Software-Renderer für die Vorschaubilder)
- `screen/` – Levora Store, Einstellungen und Skin-Screen
- `skin/` – Skin-Upload über die Mojang-API
- `mixin/` – Hooks für Rendering
- `tools/cosmetic-gen/` – Python-Generator für die Cape-Texturen
- `assets/levoracosmetics/textures/` – Cape-Texturen

Hinweis: Das Design ist eigenständig; es enthält keine Assets oder Designs von Drittanbietern.
