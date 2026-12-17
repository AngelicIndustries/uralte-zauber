# Uralte Zauber

An unofficial reimagining of Electroblob's Wizardry for Minecraft 1.7.10, built on the
[GPL Electroblob's Wizardry Redux port](https://github.com/Binaris00/ElectroblobsWizardryRedux).

[![hub](images/badges/github.png)](https://github.com/AngelicIndustries/uralte-zauber/releases)
![forge](images/badges/forge.png)
[![cord](images/badges/cord.png)](https://discord.gg/xAWCqGrguG)

<!-- Not published yet
[![curse](images/badges/curse.png)](https://www.curseforge.com/minecraft/mc-mods/uralte-zauber)
[![modrinth](images/badges/modrinth.png)](https://modrinth.com/mod/uralte-zauber)
[![67](images/badges/67.png)](https://67minecraft.com/mod/uralte-zauber)
[![maven](images/badges/maven.png)](https://maven.angelic.industries/#/releases/industries/angelic/uraltezauber/UralteZauber)
-->

## Features

* Around 190 spells from Wizardry, cast from wands, scrolls and spell books.
* Spells are channelled from the mage's own reserve of mana, within how much they can push out at once, and tire them
  as they cast. Practice grows a mage day by day.
* One dial sets how much mana a spell takes; what it does grows with the mana. Held spells, such as the rays, are paid
  for as long as they are held.
* Six elements with their own affinities, fed by the land around the mage.
* Wands, artefacts, charms and amulets, with Baubles Expanded slots.
* The spell book charts each spell's growth and costs against the mana.

## Dependencies

* [Baubles Expanded](https://github.com/GTNewHorizons/Baubles-Expanded) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/baubles-expanded-gtnh) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/baubles-expanded) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/Baubles-Expanded)
* [ModularUI2](https://github.com/GTNewHorizons/ModularUI2) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/modularui) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/modularui) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/ModularUI2)
* [ChunkAPI](https://github.com/LegacyModdingMC/ChunkAPI) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/chunkapi) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/chunkapi) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/ChunkAPI)
* [GTNHLib](https://github.com/GTNewHorizons/GTNHLib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/gtnhlib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/gtnhlib) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/GTNHLib/releases)
* [AngelLib](https://www.curseforge.com/minecraft/mc-mods/angellib) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/angellib) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/angellib) [![67](images/icons/67.png)](https://67minecraft.com/mod/angellib) [![git](images/icons/git.png)](https://github.com/AngelicIndustries/AngelLib)
* [UniMixins](https://modrinth.com/mod/unimixins) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/unimixins) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/unimixins/versions) [![git](images/icons/git.png)](https://github.com/LegacyModdingMC/UniMixins/releases)

Optional [ServerUtilities](https://github.com/GTNewHorizons/ServerUtilities) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/serverutilities-gtnh) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/serverutilities-gtnh) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/ServerUtilities) integration makes spells respect its teams, PvP settings, safe spawn, and claimed-chunk permissions.

Optional [Et Futurum Requiem](https://github.com/GTNewHorizons/Et-Futurum-Requiem) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/et-futurum-requiem) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/et-futurum-requiem) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/Et-Futurum-Requiem) integration restores post-1.7 vanilla spell sounds and adds Husk and Stray forms to Metamorphosis.

Optional [Backhand 1.7.0+](https://github.com/GTNewHorizons/Backhand) [![curse](images/icons/curse.png)](https://www.curseforge.com/minecraft/mc-mods/backhand) [![modrinth](images/icons/modrinth.png)](https://modrinth.com/mod/backhand) [![git](images/icons/git.png)](https://github.com/GTNewHorizons/Backhand) integration adds offhand wand and scroll casting, HUD, cycling and conjured-item support.

## Wizard trials

With the Roguelike Dungeons hall API installed, one in three eligible dungeons has a library on floor three or
deeper. The lectern holds an advanced or master spellbook. Its spell determines the school and rank of the evil
wizard who guards it. Eight white candles from Pam's HarvestCraft surround the lectern when available. Otherwise,
powered redstone lamps form the circle in the floor.

With Adventura Arcana Core's Realistic Torches integration, the candles burn indefinitely until someone uses
the lectern. The lamps go dark with a hiss and the candles become ordinary unlit white candles. They stay out
after victory or a reset unless a player relights them. Without that integration, Pam's candles stay lit.

Two seconds after activation, a sigil spins on the floor across the lectern. The wizard appears in its center
half a second later. After another half-second, runes seal the doors and a solid ward closes any holes in the
room's walls, floor and ceiling. Intact blocks hide the ward. When the trial ends, the holes are open again.
The lamps come back on when the trial ends. Defeat the wizard, then sneak and use the lectern
with an empty hand to take the book.

A trained mage pays the same mana to Blink through a doorway seal or an exposed ward. The cost is the wizard's
maximum health multiplied by one plus the fraction of mana remaining, rounded up. At full reserve a 30 HP wizard
costs 60 mana to cross. At half reserve the same wizard costs 45. If the last player dies or the room stands
empty for five seconds, the trial resets and the book stays on the lectern.

Set `wizardTrialRarity` in the worldgen config to change the one-in-N chance. Zero disables new trials after a restart.

## Building

`./gradlew build`

## Credits

* Electroblob, creator of [Electroblob's Wizardry](https://github.com/Electroblob77/Wizardry)
* The [Electroblob's Wizardry Redux](https://github.com/Binaris00/ElectroblobsWizardryRedux) team
* Thunderbolt sound: Plasma Core/PMSFX via [ZapSplat](https://www.zapsplat.com)
  ([Standard License](https://www.zapsplat.com/license-type/standard-license/))
* Spirit wolf texture: [anatevka](https://anatevka-xd.github.io/art/)
* HUD and spell book icons and element symbols: icons by Lorc, Skoll, Delapouite, Zeromancer, Willdabeast and Heavenly
  Dog from [game-icons.net](https://game-icons.net)
  ([CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)); each is listed in
  `src/main/resources/assets/uraltezauber/textures/gui/icon_credits.txt`
* [GT:NH buildscript](https://github.com/GTNewHorizons/ExampleMod1.7.10)

Uralte Zauber is an unofficial project and is not affiliated with or endorsed by Electroblob or the Wizardry Redux
team.

## License

GPL-3.0-only. See [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Buy me some creatine

* [ko-fi.com](https://ko-fi.com/jackisasubtlejoke)
* Monero: `893tQ56jWt7czBsqAGPq8J5BDnYVCg2tvKpvwTcMY1LS79iDabopdxoUzNLEZtRTH4ewAcKLJ4DM4V41fvrJGHgeKArxwmJ`

<br>

![license](images/license_small.png)
