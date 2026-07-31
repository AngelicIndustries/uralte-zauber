# Uralte Zauber

Uralte Zauber is an unofficial, reimagining of Electroblob's Wizardry for Minecraft 1.7.10.

<!--
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/uralte-zauber)
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/uralte-zauber)
[![67](images/badges/67.png)](https://67.fentanylsolutions.org/mod/uralte-zauber)
[![maven](images/badges/maven.png)](https://maven.fentanylsolutions.org/#/releases/org/fentanylsolutions/uraltezauber/UralteZauber)
-->

## Dependencies

* [Baubles Expanded](https://github.com/GTNewHorizons/Baubles-Expanded)
* [ModularUI2](https://github.com/GTNewHorizons/ModularUI2)
* [ChunkAPI](https://github.com/LegacyModdingMC/ChunkAPI)
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib)
* [FentLib](https://github.com/JackOfNoneTrades/FentLib)
* [UniMixins](https://github.com/LegacyModdingMC/UniMixins)

Optional [ServerUtilities](https://github.com/GTNewHorizons/ServerUtilities) integration makes spells respect its
teams, PvP settings, safe spawn, and claimed-chunk permissions.

[Waila](https://github.com/GTNewHorizons/waila) is an optional dependency. Dedicated Waila integration is planned;
WAILAPlugins and WailaHarvestability are included in the development runtime for compatibility testing.

The [GTNH Twilight Forest fork](https://github.com/GTNewHorizons/twilightforest) is available on both development
classpaths and has initial optional spell compatibility: Ice Statue treats the Naga and Hydra as complete multipart
bosses instead of freezing individual hitboxes. Twilight Forest is not required by published builds yet.

## Building

`./gradlew build`

## Credits

* Electroblob, creator of [Electroblob's Wizardry](https://github.com/Electroblob77/Wizardry)
* The [Electroblob's Wizardry Redux](https://github.com/Binaris00/ElectroblobsWizardryRedux) team
* The [GTNewHorizons](https://github.com/GTNewHorizons) community and build tooling
* Thunderbolt sound: Plasma Core/PMSFX via [ZapSplat](https://www.zapsplat.com)
  ([Standard License](https://www.zapsplat.com/license-type/standard-license/))

Uralte Zauber is an unofficial project and is not affiliated with or endorsed by
Electroblob or the Wizardry Redux team.

## License

`GPL-3.0-only`
