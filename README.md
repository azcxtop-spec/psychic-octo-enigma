# Thyron GUI

Kliencki mod Fabric dla Minecraft 1.21.4 z menu w stylu pięciu paneli (Combat, Movement, Render, Player, Misc).

Menu otwiera prawy Shift (lub klawisz ustawiony w `bind`) albo komenda `/thyron`.

## Sterowanie

- LPM na module — włącz / wyłącz moduł
- LPM na strzałce `>` lub PPM na module — panel ustawień (suwaki, przełączniki, tryby)
- Kółko myszy — przewijanie listy w panelu (Render ma więcej modułów)
- Prawy Shift / ESC — zamknięcie menu (ESC najpierw zamyka panel ustawień)
- Ustawienia i moduły zapisują się w `config/thyron.properties`

## Budowanie

Wymagane: Java 21 i Gradle 8.11+.

    gradle build

Gotowy plik `.jar` znajdziesz w `build/libs/`.
