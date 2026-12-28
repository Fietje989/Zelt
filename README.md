# Zeltmod (Fabric, Minecraft 26.3)

Bauen: Java 25 installieren, dann `gradlew build` (Windows) bzw. `./gradlew build`.
Die Mod liegt in `build/libs/`. Ohne Java geht es über GitHub: Ordner als Repository
hochladen, unter Actions den fertigen Lauf öffnen und `zeltmod` herunterladen.

In den mods-Ordner: die JAR und Fabric API.

- Menü: Taste Z oder `/zelt`
- Preise: einmal durch `/ah` und `/orders` blättern, die Mod merkt sie sich.
  Von Hand: Item halten, `/zelt preis 1,5M`
- Texturenpakete: eigene Packs in den Ordner `resourcepacks` legen
- Anpassen: `config/zeltmod/config.json` (Neustart nötig)
- Fehlersuche: `/zelt debug`, dann /ah öffnen: `config/zeltmod/debug.txt`
- Logo ersetzen: `src/main/resources/assets/zeltmod/icon.png`
