# Eclipse (Minecraft Java 1.21.11, Fabric)

Funkcje: FPS, koordynaty, ping, zegar, zbroja, zoom (C), fullbright, toggle sprint.
Menu: prawy Shift (włączanie modułów i przeciąganie HUD-u myszką).

## Budowanie przez GitHub (bez instalowania Javy)
1. Utwórz repozytorium i wgraj całą zawartość tego folderu (razem z `.github`).
2. Zakładka **Actions** -> **build**. Po zielonym ptaszku pobierz artefakt `eclipse-jar`.

## Budowanie na komputerze (JDK 21)
Windows: `gradlew.bat build`, Linux/macOS: `./gradlew build`.
Plik pojawi się w `build/libs/`.

## Instalacja
1. Zainstaluj Fabric Loader dla 1.21.11 (fabricmc.net/use).
2. Do folderu `mods` wrzuć `eclipse-1.0.0.jar` (nie `-sources`) oraz Fabric API dla 1.21.11.
