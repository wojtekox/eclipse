# Eclipse (Minecraft Java 1.21.11, Fabric)

HUD (20 elementów z keystrokes i CPS), zoom (C), fullbright, własny celownik, toggle sprint i inne.
Menu: prawy Shift. Edytor HUD: przycisk w menu.

Modrinth w grze: przycisk w menu głównym i w menu Eclipse.

## Eclipse Launcher (Windows)
Pobierz `EclipseLauncher.exe` z zakładki Releases. Instaluje Fabric, Fabric API i Eclipse, a logowanie i start gry robi oficjalny Minecraft Launcher.

## Budowanie przez GitHub (bez instalowania Javy)
1. Utwórz repozytorium i wgraj całą zawartość tego folderu (razem z `.github`).
2. Zakładka **Actions** -> **build**. Po zielonym ptaszku pobierz artefakt `eclipse-jar`.

Modrinth w grze: przycisk w menu głównym i w menu Eclipse.

## Eclipse Launcher (Windows)
Pobierz `EclipseLauncher.exe` z zakładki Releases. Instaluje Fabric, Fabric API i Eclipse, a logowanie i start gry robi oficjalny Minecraft Launcher.

## Budowanie na komputerze (JDK 25)
Windows: `gradlew.bat build`, Linux/macOS: `./gradlew build`.
Plik pojawi się w `build/libs/`.

## Instalacja
1. Zainstaluj Fabric Loader dla 1.21.11 (fabricmc.net/use).
2. Do folderu `mods` wrzuć `eclipse-9.0.0.jar` (nie `-sources`) oraz Fabric API dla 1.21.11.

Czcionka: Poppins (c) The Poppins Project Authors, SIL Open Font License 1.1 (assets/eclipse/font/OFL.txt).
