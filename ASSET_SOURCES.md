# Asset sources

The lectern uses the Minecraft Java Edition 1.14.4 block model and its referenced
textures. The client requests the versioned jar through [MCLib Asset Director](https://github.com/makamys/MCLib)
via Et Futurum Requiem and reads `minecraft_1.14.4:models/block/lectern.json`
at runtime. The mod packages none of those assets. When the model is unavailable,
the renderer uses the local oak plank texture. The mod draws its own book model
with pages from the journal and spellbook screens. The binding circle reuses
the Arcane Workbench renderer.

The 20 amulets use unchanged GPL-3.0 Redux textures at commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`, from
`common/src/main/resources/assets/ebwizardry/textures/item/` to `textures/items/`:
`amulet_arcane_defence.png`, `amulet_warding.png`, `amulet_wisdom.png`,
`amulet_fire_protection.png`, `amulet_fire_cloaking.png`, `amulet_ice_immunity.png`,
`amulet_ice_protection.png`, `amulet_frost_warding.png`, `amulet_potential.png`,
`amulet_channeling.png`, `amulet_lich.png`, `amulet_wither_immunity.png`,
`amulet_glide.png`, `amulet_banishing.png`, `amulet_anchoring.png`,
`amulet_recovery.png`, `amulet_transience.png`, `amulet_resurrection.png`,
`amulet_auto_shield.png`, and `amulet_absorption.png`.
Each file was verified against that pinned Git object before import.
All are static 16x16 icons. Names follow Redux; tooltips and 1.7 implementations
are independently written. Original 1.12 commit
`d6087dfb9b82653ba688b70a1d8f049862dbcf1b` supplies behaviour-only references:
`ItemArtefact`, `WizardryEventHandler`, `WizardryItems`, `Forfeit`, `Heal`,
`Resurrection`, `Shield`, and the forced-movement spells.
No original-source implementation or artwork is copied. Existing attributed
spell sounds, particles, Shield and Glide rendering are reused.

Eighteen charms use unchanged GPL-3.0 Redux textures at commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`, from
`common/src/main/resources/assets/ebwizardry/textures/item/` to `textures/items/`:
`charm_experience_tome.png`, `charm_move_speed.png`, `charm_auto_smelt.png`,
`charm_lava_walking.png`, `charm_storm.png` with its `charm_storm.png.mcmeta`
animation, `charm_minion_health.png`, `charm_minion_variants.png`,
`charm_undead_helmets.png`, `charm_hunger_casting.png`, `charm_flight.png`,
`charm_growth.png`, `charm_abseiling.png`, `charm_silk_touch.png`,
`charm_sixth_sense.png`, `charm_stop_time.png`, `charm_black_hole.png`,
`charm_mount_teleporting.png`, and `charm_feeding.png`.
Each file was fetched from that pinned Git object. Names follow Redux; tooltips
and 1.7 implementations are independently written, with original 1.12 commit
`d6087dfb9b82653ba688b70a1d8f049862dbcf1b` as a behaviour-only reference.

The remaining 22 rings and held Lightning Hammer use unchanged GPL-3.0 Redux
textures at commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`, from
`common/src/main/resources/assets/ebwizardry/textures/item/` to `textures/items/`:
`ring_shattering.png`, `ring_lightning_melee.png`, `ring_storm.png`, `ring_seeking.png`,
`ring_hammer.png`, `ring_stormcloud.png`, `ring_soulbinding.png`, `ring_leeching.png`,
`ring_necromancy_melee.png`, `ring_mind_control.png`, `ring_poison.png`, `ring_earth_melee.png`,
`ring_earth_biome.png`, `ring_full_moon.png`, `ring_evoker.png`, `ring_extraction.png`,
`ring_mana_return.png`, `ring_blockwrangler.png`, `ring_conjurer.png`, `ring_defender.png`,
`ring_paladin.png`, `ring_interdiction.png`,
and `lightning_hammer.png`. The Defender ring also includes its companion
`ring_defender.png.mcmeta` animation metadata from the same source.
Names follow Redux; tooltips and 1.7 implementations
are independently written. Original 1.12 commit
`d6087dfb9b82653ba688b70a1d8f049862dbcf1b` supplies behaviour-only references:
`ItemArtefact`, `EntityMagicArrow`, `EntityMagicProjectile`, `EntityForceArrow`,
`EntityHammer`, `ItemLightningHammer`, `EntityStormcloud`, `EntityForcefield`,
and `Fangs`. The hammer's throw animation and landing-camera pulse also use
`RenderHammer` and `ScreenShakeHandler` at that pin as behaviour-only references.
No original source or artwork is copied.

The first ten-ring batch after Condensing uses unchanged GPL-3.0 Redux textures
at commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c` from
`common/src/main/resources/assets/ebwizardry/textures/item/`:
`ring_{siphoning,battlemage,combustion,fire_melee,fire_biome,disintegration,meteor,ice_melee,ice_biome,arcane_frost}.png`
relocate to `textures/items/`. English item names follow Redux; descriptive
tooltips are newly written. Behaviour-only references are original 1.12 commit
`d6087dfb9b82653ba688b70a1d8f049862dbcf1b` (`ItemArtefact`, `WizardryEventHandler`,
`Meteor`, `Disintegration` and `WizardryItems`). No original source or art is copied.

Ring of Condensing uses the unchanged GPL-3.0 Redux texture at commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`:
`common/src/main/resources/assets/ebwizardry/textures/item/ring_condensing.png`
relocates to `textures/items/ring_condensing.png`. Its English item name follows
Redux; the tooltip is newly written. Original 1.12 commit
`d6087dfb9b82653ba688b70a1d8f049862dbcf1b` is a behaviour-only reference for the
150-tick interval, hotbar-only wand recharge and stacking per equipped copy;
no original implementation or art is copied.

Warlock armour uses unchanged GPL-3.0 assets from Redux commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`:
`common/src/main/resources/assets/ebwizardry/textures/item/warlock_{hood,robe,leggings,boots}{,_<element>}.png`
relocate to `textures/items/`; `textures/armor/warlock_armor{,_<element>}{,_legs}.png`
retain their relative paths. All seven elemental variants are included.
`textures/item/ethereal_crystal_weave.png` relocates unchanged to
`textures/items/ethereal_crystalweave.png`. These reuse the already attributed
cached RobeArmorModel adaptation shared with Battlemage armour.
Original 1.12 commit `d6087dfb9b82653ba688b70a1d8f049862dbcf1b` is a
behaviour-only reference for capacity, protection, discounts and the full-set
movement attribute; no original implementation or art is copied.

Battlemage armour uses unchanged GPL-3.0 assets from Redux commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`:
`common/src/main/resources/assets/ebwizardry/textures/item/battlemage_{helmet,chestplate,leggings,boots}{,_<element>}.png`
and `textures/item/crystal_silver_plating.png` relocate to `textures/items/`;
`textures/armor/battlemage_armor{,_<element>}{,_legs}.png` retain their relative paths.
All seven elemental variants are included. `client/render/ModelRobeArmour.java`
adapts the same revision's `client/model/armor/RobeArmorModel.java` geometry/UVs
to the cached 1.7 armour rendering path with vanilla pose/child/glint handling.
Original 1.12 commit `d6087dfb9b82653ba688b70a1d8f049862dbcf1b` is a
behaviour-only reference for protection, cooldowns and the full-set Ward refresh;
no original implementation or art is copied.

Sage armour uses unchanged GPL-3.0 assets from Redux commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`:
`common/src/main/resources/assets/ebwizardry/textures/item/sage_{hat,robe,leggings,boots}{,_<element>}.png`
and `textures/item/resplendent_thread.png` relocate to `textures/items/`;
`textures/armor/sage_armor{,_<element>}{,_legs}.png` retain their relative paths.
All seven elemental variants are included. These reuse the already attributed
cached Wizard armour model. Item names follow the same revision's English
localisation. Original 1.12 commit `d6087dfb9b82653ba688b70a1d8f049862dbcf1b`
is a behaviour-only reference for protection, enchantability, class upgrades
and same-element full-set bonuses; no original implementation or art is copied.

Imbuement altar batch uses unchanged GPL-3.0 assets from Redux commit
`c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`:
`common/src/main/resources/assets/ebwizardry/textures/block/imbuement_altar_{bottom,side,top}.png`,
the `side_overlay`/`top_overlay` PNGs and animation metadata, and `receptacle.png`
are relocated to `textures/blocks/`; `textures/item/spectral_dust{,_fire,_ice,_lightning,_necromancy,_earth,_sorcery,_healing}.png`
and `ruined_spell_book.png` to `textures/items/`; `models/block/receptacle.json`
to `models/receptacle.json`; and `sounds/imbue.ogg` retains its relative path.
The wall-mount follow-up also imports unchanged `models/block/wall_receptacle.json`
and `textures/block/wall_receptacle.png` to `models/` and `textures/blocks/`.
The independently authored 1.7 renderer bakes that model's cuboids/UVs once per
resource reload. Ritual streams, particles and seal reuse our existing
shader-safe soft-effect pass, attributed sparkle sprites and workbench rune.
Original 1.12 commit `d6087dfb9b82653ba688b70a1d8f049862dbcf1b` is a behaviour
reference for the ritual, recipe transformations and weighted book selection;
no original-source code or assets were copied.

Neutral wizard armour uses Redux GPL-3.0 commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`
(the separately pinned local reference revision for this armour batch):
unchanged `common/src/main/resources/assets/ebwizardry/textures/item/{magic_silk,wizard_hat,wizard_robe,wizard_leggings,wizard_boots}.png`
are relocated to `textures/items/`; `textures/armor/wizard_armor{,_legs}.png` retain their relative paths.
The same revision supplies the seven elemental sets, also unchanged:
`textures/item/wizard_{hat,robe,leggings,boots}_{fire,ice,lightning,necromancy,earth,sorcery,healing}.png`
relocated to `textures/items/`, and both `textures/armor/wizard_armor_<element>{,_legs}.png`
textures for each of those seven elements.
`client/render/ModelWizardArmour.java` adapts its
`common/src/main/java/com/binaris/wizardry/client/model/armor/WizardArmorModel.java`
geometry/UVs to the 1.7 ModelRenderer API with vanilla pose/child/glint handling and a cached model.
Original 1.12 sources are used as a behaviour reference only; no original-source code/art is imported.

Redux at the pinned GPL commit below supplies unchanged `textures/spells/{possession,resurrection}.png`.
Resurrection reuses the attributed buff-large recording and sparkle sprites. Possession uses live vanilla/modded mob
models and equipment, vanilla arrow/potion visuals, existing spell projectiles, and independently authored HUD/particle code.
Its sounds reuse existing Et Futurum Evoker prepare-attack and Elder Guardian ambient integrations, with existing fallbacks.

Redux at the pinned GPL commit below supplies unchanged spell icons `speed_time.png`,
`slow_time.png`, and status icon `mob_effect/slow_time.png` (relocated to `gui/potion_icons/`).
Audio reuses its existing aura recordings and vanilla portal sound. The blue-green screen
vignette and particles are independently authored and do not replace a shader pack's pipeline.

Redux at the pinned GPL commit below supplies unchanged `textures/spells/celestial_smite.png`
and eight `textures/particle/scorch_0..7.png` variants (relocated to `textures/particles/`).
Celestial Smite uses independently authored cached beam/sphere/decal geometry and the existing
Et Futurum Illusioner prepare-blindness sound integration, with attributed buff-large fallback.

Redux at the pinned GPL commit below supplies unchanged spell icons for Zombie Apocalypse,
Forest of Thorns and Boulder; `textures/entity/{zombie_spawner,boulder}.png`;
all sixteen `textures/block/thorns_{lower,upper}_0..7.png` frames (relocated to
`textures/blocks/`); and `sounds/{grow,roll}.ogg`. Other sounds reuse attributed
dark-aura/rumble recordings and vanilla 1.7 samples. Independent code-native geometry.

Redux at the pinned GPL commit below supplies unchanged Flamecatcher spell icon,
arrow texture, and all standby/pulling/conjuring item frames plus animation metadata
(`textures/item/flamecatcher_*` -> `textures/items/flamecatcher_*`).
Audio reuses its buff recording and vanilla 1.7 firework-launch/impact samples.

Redux at the pinned GPL commit below supplies unchanged `textures/spells/firestorm.png`
and `sounds/firestorm.ogg`; the vortex uses the existing attributed flame/cloud sprites.

Redux at the pinned GPL commit below supplies unchanged Mirage spell/status icons
(`textures/spells/mirage.png`, `textures/mob_effect/mirage.png` -> `textures/gui/potion_icons/mirage.png`).
Its existing attributed buff sound is reused; illusion displacement is code-native.

Redux at the pinned GPL commit below supplies unchanged spell icons
`guardian_beam.png` and `ray_of_purification.png`; audio reuses its attributed beam recordings.
Vanilla Minecraft 1.12.2 supplies unchanged `textures/entity/guardian_beam.png`,
used as a Mojang development placeholder, not GPL/original artwork. Beam geometry is independent code.

Redux at the pinned GPL commit below also supplies unchanged spell icons
`arcane_lock.png`, `containment.png`, status icon `mob_effect/containment.png`
(relocated to `gui/potion_icons/`), and all eight `environment/containment_field_0.png`
through `containment_field_7.png` frames. Audio uses existing attributed recordings/native fallbacks.

Redux at the pinned GPL commit below supplies unchanged spell icons for
`vex_swarm`, `satiety`, and `greater_ward`. Their audio reuses attributed recordings.
Vanilla Minecraft 1.12.2 supplies `textures/entity/illager/{vex,vex_charging}.png`,
relocated to our `textures/entity/`: Mojang development placeholders, not GPL/original artwork.

Additional remaining-spell assets: Redux GPL-3.0 at pinned commit
`bb9f7c16cbc3e4594530be0b252eeac1b9bdc569` supplies unchanged
`textures/spells/{shulker_bullet,curse_of_undeath,curse_of_enfeeblement,remove_curse}.png`.
Its `textures/mob_effect/{curse_of_undeath,curse_of_enfeeblement}.png` are relocated
to `textures/gui/potion_icons/`; its spell `levitation.png` is reused as the
`bullet_levitation.png` status icon. The Shulker Bullet model is original code-native geometry.

The same Redux commit supplies unchanged `textures/spells/{withering_totem,radiant_totem}.png`,
all fourteen `textures/entity/totem/cube_0.png` through `cube_13.png` animation frames,
and `sounds/{beam_start,beam_loop,beam_end}.ogg`. Namespace/path only; original
code-native geometry maps the cube atlas and draws the smooth flare.

Redux also supplies unchanged `textures/spells/{dragon_fireball,fangs}.png`.
The vanilla Minecraft 1.12.2 client jar supplies unchanged
`assets/minecraft/textures/entity/enderdragon/dragon_fireball.png` and
`assets/minecraft/textures/entity/illager/fangs.png`, relocated to our
`textures/entity/{dragon_fireball,fangs}.png`. These are Mojang assets, used as
development parity placeholders, not claimed as GPL or original artwork.

Redux supplies unchanged `textures/spells/greater_telekinesis.png` (same pinned GPL
commit above); continuous audio reuses the already-attributed aura recordings.

This file records assets imported or adapted from upstream projects. Paths are
relative to `src/main/resources/assets/uraltezauber`.

## Electroblob's Wizardry Redux

Source: <https://github.com/Binaris00/ElectroblobsWizardryRedux>

Commit: `bb9f7c16cbc3e4594530be0b252eeac1b9bdc569`

The September 2026 twenty-spell batch also adapts the GPLv3
`common/src/main/java/com/binaris/wizardry/client/model/IceGiantModel.java`
geometry to 1.7's ModelRenderer API in our `client/render/ModelIceGiant.java`.
The Phoenix model is newly authored geometry mapped to Redux's existing atlas.
Spell names/descriptions use Redux's English translations; Conjure Armour's
description and Spectral Pathway's length reflect the actual bundled defaults.

| Uralte Zauber path | Upstream path | Changes |
| --- | --- | --- |
| `textures/spells/frost_barrier.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/frost_barrier.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/entity/ice_barrier.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_barrier.png` | Namespace / 1.7 path only; unchanged artwork; newly authored atlas-mapped crystal renderer |
| `textures/spells/stormcloud.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/stormcloud.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/spells/paralysis.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/paralysis.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/gui/potion_icons/paralysis.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/paralysis.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/spells/frost_step.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/frost_step.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/spells/permafrost.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/permafrost.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/gui/potion_icons/frost_step.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/frost_step.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/spells/disintegration.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/disintegration.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/combustion_rune.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/combustion_rune.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/ember.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ember.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/combustion_rune.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/combustion_rune.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_0.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_0.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_1.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_1.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_2.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_2.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_3.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_3.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_4.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_4.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_5.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_5.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_6.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_6.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_7.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_7.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_8.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_8.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_9.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_9.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_10.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_10.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_11.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_11.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_12.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_12.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_13.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_13.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_14.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_14.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_15.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_15.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_16.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_16.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_17.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_17.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/disintegrate_overlay/disintegrate_overlay_18.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/disintegrate_overlay/disintegrate_overlay_18.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/combust.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/combust.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/firebolt.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/firebolt.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/grapple.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/grapple.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine_leaf_0.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine_leaf_0.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine_leaf_1.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine_leaf_1.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine_leaf_2.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine_leaf_2.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine_leaf_3.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine_leaf_3.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/particle/vine_leaf_4.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/vine_leaf_4.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/pull1.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/pull1.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/pull2.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/pull2.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/charge.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/charge.png` | Namespace / 1.7 path only; unchanged artwork |
| `textures/spells/mine.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/mine.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/conjure_block.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/conjure_block.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/muffle.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/muffle.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/ward.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ward.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/evade.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/evade.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/iceball.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/iceball.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/blinding_flash.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/blinding_flash.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/reversal.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/reversal.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/enrage.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/enrage.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/divination.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/divination.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/empowering_presence.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/empowering_presence.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/mark_sacrifice.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/mark_sacrifice.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/muffle.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/muffle.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/ward.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/ward.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/empowerment.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/empowerment.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/mark_of_sacrifice.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/mark_of_sacrifice.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/flash.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/flash.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/lightning_hammer.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_hammer.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/lightning_web.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_web.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_storm_elemental.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_storm_elemental.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/plague_of_darkness.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/plague_of_darkness.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_skeleton_legion.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_skeleton_legion.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_shadow_wraith.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_shadow_wraith.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/forests_curse.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/forests_curse.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/flight.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/flight.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/silverfish_swarm.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/silverfish_swarm.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/earthquake.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/earthquake.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/black_hole.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/black_hole.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/shockwave.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/shockwave.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_iron_golem.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_iron_golem.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/arrow_rain.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/arrow_rain.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/diamondflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/diamondflesh.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/font_of_vitality.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/font_of_vitality.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/font_of_mana.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/font_of_mana.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/diamondflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/diamondflesh.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/font_of_mana.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/font_of_mana.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/lightning_hammer.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/lightning_hammer.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/spectral_golem.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/spectral_golem.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/arc1.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/arc1.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/arc2.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/arc2.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/arc3.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/arc3.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/rumble.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/rumble.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/buff_large.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/buff_large.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/buff.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/buff.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/lightning_ray_start.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/lightning_ray_start.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/lightning_ray_loop.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/lightning_ray_loop.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/lightning_ray_end.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/lightning_ray_end.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/shockwave.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/shockwave.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/sparkle.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/sparkle.ogg` | Unchanged audio |
| `sounds/forcefield.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/forcefield.ogg` | Unchanged audio |
| `textures/spells/spectral_pathway.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/spectral_pathway.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/phase_step.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/phase_step.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/vanishing_box.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/vanishing_box.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/decoy.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/decoy.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/conjure_armour.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/conjure_armour.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/greater_heal.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/greater_heal.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/healing_aura.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/healing_aura.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/forcefield.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/forcefield.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/ironflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ironflesh.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/transience.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/transience.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/arcane_jammer.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/arcane_jammer.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/group_heal.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/group_heal.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/meteor.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/meteor.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/fire_breath.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/fire_breath.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_phoenix.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_phoenix.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/ice_age.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_age.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/wall_of_frost.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/wall_of_frost.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/summon_ice_giant.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_ice_giant.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/hailstorm.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/hailstorm.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/spells/thunderstorm.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/thunderstorm.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/blocks/spectral_block.png` | `common/src/main/resources/assets/ebwizardry/textures/block/spectral_block.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/blocks/spectral_warp_door_upper.png`, `textures/blocks/spectral_warp_door_lower.png` | `common/src/main/resources/assets/ebwizardry/textures/block/spectral_block.png` | Redrawn as one door-sized frame with four windows laid out like the iron door's, in the spectral block's border colours and a fainter fill |
| `textures/blocks/clear.png` | None; made for Uralte Zauber | Fully transparent, for the faces where the Spectral Warp Door's halves meet |
| `textures/gui/potion_icons/ironflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/ironflesh.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/transience.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/transience.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/potion_icons/arcane_jammer.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/arcane_jammer.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/items/spectral_helmet.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spectral_helmet.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/items/spectral_chestplate.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spectral_chestplate.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/items/spectral_leggings.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spectral_leggings.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/items/spectral_boots.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spectral_boots.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/armor/spectral_armor.png` | `common/src/main/resources/assets/ebwizardry/textures/armor/spectral_armor.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/armor/spectral_armor_legs.png` | `common/src/main/resources/assets/ebwizardry/textures/armor/spectral_armor_legs.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/phoenix.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/phoenix.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/ice_giant.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_giant.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/healing_aura.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/healing_aura.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/entity/meteor.png` | `common/src/main/resources/assets/ebwizardry/textures/block/meteor.png` | Namespace / 1.7 path only; unchanged artwork or audio |
| `sounds/buff_large.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/buff_large.ogg` | Namespace / 1.7 path only; unchanged artwork or audio |
| `textures/gui/container/arcane_workbench.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/arcane_workbench.png` | Namespace/path only |
| `textures/gui/container/empty_slot_crystal.png` | `common/src/main/resources/assets/minecraft/textures/item/empty_slot_crystal.png` | Namespace/path only |
| `textures/gui/container/empty_slot_upgrade.png` | `common/src/main/resources/assets/minecraft/textures/item/empty_slot_upgrade.png` | Namespace/path only |
| `textures/gui/container/element_icon_earth.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_earth.png` | Namespace/path only |
| `textures/gui/container/element_icon_fire.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_fire.png` | Namespace/path only |
| `textures/gui/container/element_icon_healing.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_healing.png` | Namespace/path only |
| `textures/gui/container/element_icon_ice.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_ice.png` | Namespace/path only |
| `textures/gui/container/element_icon_lightning.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_lightning.png` | Namespace/path only |
| `textures/gui/container/element_icon_magic.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_magic.png` | Namespace/path only |
| `textures/gui/container/element_icon_necromancy.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_necromancy.png` | Namespace/path only |
| `textures/gui/container/element_icon_sorcery.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/container/element_icon_sorcery.png` | Namespace/path only |
| `textures/gui/spell_hud/default.png` | `common/src/main/resources/assets/ebwizardry/gui/spell_hud/default.png` | Namespace/path only |
| `textures/gui/spell_charge_meter.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/spell_charge_meter.png` | Namespace/path only |
| `textures/gui/spell_book_novice.png`, `textures/gui/spell_book_apprentice.png`, `textures/gui/spell_book_advanced.png`, `textures/gui/spell_book_master.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/gui/` | Namespace/path only |
| `textures/items/magic_crystal.png` | `common/src/main/resources/assets/ebwizardry/textures/item/magic_crystal.png` | Namespace/path only |
| `textures/items/magic_crystal_earth.png`, `magic_crystal_fire.png`, `magic_crystal_healing.png`, `magic_crystal_ice.png`, `magic_crystal_lightning.png`, `magic_crystal_necromancy.png`, `magic_crystal_sorcery.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only |
| `textures/items/crystal_shard.png` | `common/src/main/resources/assets/ebwizardry/textures/item/magic_crystal_shard.png` | Namespace/path only |
| `textures/items/grand_crystal.png` | `common/src/main/resources/assets/ebwizardry/textures/item/magic_crystal_grand.png` | Namespace/path only |
| `textures/items/charm_light.png` | `common/src/main/resources/assets/ebwizardry/textures/item/charm_light.png` | Namespace/path only |
| `textures/items/charm_transportation.png` | `common/src/main/resources/assets/ebwizardry/textures/item/charm_transportation.png` | Namespace/path only |
| `textures/items/spell_book.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spell_book.png` | Namespace/path only |
| `textures/items/spell_book_bookmark.png` | Derived from `common/src/main/resources/assets/ebwizardry/textures/item/spell_book.png` | Gold bookmark pixels extracted as a neutral luminance mask for runtime element tinting |
| `textures/items/identification_scroll.png` | `common/src/main/resources/assets/ebwizardry/textures/item/identification_scroll.png` | Namespace/path only |
| `textures/items/scroll.png` | `common/src/main/resources/assets/ebwizardry/textures/item/scroll.png` | Namespace/path only |
| `textures/items/blank_scroll.png` | `common/src/main/resources/assets/ebwizardry/textures/item/blank_scroll.png` | Namespace/path only |
| `textures/items/wand_novice.png` | `common/src/main/resources/assets/ebwizardry/textures/item/wand_novice.png` | Namespace/path only |
| `textures/items/wand_apprentice.png` | `common/src/main/resources/assets/ebwizardry/textures/item/wand_apprentice.png` | Namespace/path only |
| `textures/items/wand_advanced.png` | `common/src/main/resources/assets/ebwizardry/textures/item/wand_advanced.png` | Namespace/path only |
| `textures/items/wand_master.png` | `common/src/main/resources/assets/ebwizardry/textures/item/wand_master.png` | Namespace/path only |
| `textures/items/wand_{novice,apprentice,advanced,master}_{earth,fire,healing,ice,lightning,necromancy,sorcery}.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only |
| `textures/items/arcane_tome.png` | `common/src/main/resources/assets/ebwizardry/textures/item/arcane_tome.png` | Namespace/path only |
| `textures/items/upgrade_storage.png`, `upgrade_siphon.png`, `upgrade_condenser.png`, `upgrade_range.png`, `upgrade_duration.png`, `upgrade_cooldown.png`, `upgrade_blast.png`, `upgrade_attunement.png`, `upgrade_melee.png` | Matching `common/src/main/resources/assets/ebwizardry/textures/item/*_upgrade.png` files | Namespace/path order adapted for 1.7 item naming |
| `textures/blocks/arcane_workbench_top.png` | `common/src/main/resources/assets/ebwizardry/textures/block/arcane_workbench_top.png` | Namespace/path only |
| `textures/blocks/arcane_workbench_side.png` | `common/src/main/resources/assets/ebwizardry/textures/block/arcane_workbench_side.png` | Namespace/path only |
| `textures/blocks/arcane_workbench_bottom.png` | `common/src/main/resources/assets/ebwizardry/textures/block/arcane_workbench_bottom.png` | Namespace/path only |
| `textures/blocks/crystal_block_{magic,earth,fire,healing,ice,lightning,necromancy,sorcery}.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/block/` | Namespace/path only |
| `textures/blocks/crystal_ore.png` | `common/src/main/resources/assets/ebwizardry/textures/block/crystal_ore.png` | Namespace/path only |
| `textures/blocks/crystal_flower.png` | `common/src/main/resources/assets/ebwizardry/textures/block/crystal_flower.png` | Namespace/path only |
| `textures/blocks/transportation_stone.png` | `common/src/main/resources/assets/ebwizardry/textures/block/transportation_stone.png` | Namespace/path only |
| `textures/items/transportation_stone.png` | `common/src/main/resources/assets/ebwizardry/textures/item/transportation_stone.png` | Namespace/path only |
| `textures/entity/arcane_workbench_rune.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/arcane_workbench_rune.png` | Namespace/path only |
| `textures/entity/magic_missile.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/magic_missile.png` | Namespace/path only |
| `textures/entity/magic_fireball.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/magic_fireball.png` | Namespace/path only |
| `textures/entity/light/flare.png`, `textures/entity/light/ray.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/entity/light/` | Namespace/path only |
| `textures/items/smoke_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/item/smoke_bomb.png` | Namespace/path only |
| `textures/items/firebomb.png` | `common/src/main/resources/assets/ebwizardry/textures/item/firebomb.png` | Namespace/path only |
| `textures/items/poison_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/item/poison_bomb.png` | Namespace/path only; SHA-256 `bdb43a8c2379a8a7d2dd8d84172e73f50f3d29c5f2a3f12aa9a609963b73a040` |
| `textures/entity/summon_overlay/summon_overlay_0.png` through `textures/entity/summon_overlay/summon_overlay_18.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/summon_overlay/summon_overlay_0.png` through `common/src/main/resources/assets/ebwizardry/textures/entity/summon_overlay/summon_overlay_18.png` | Namespace/path only |
| `textures/blocks/particle/sparkle_0.png` through `textures/blocks/particle/sparkle_10.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/sparkle_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/sparkle_10.png` | Namespace plus 1.7 block-atlas path |
| `textures/particle/buff.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/buff.png` | Namespace/path only |
| `textures/blocks/particle/lightning_0_0.png` through `textures/blocks/particle/lightning_7_3.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/lightning_0_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/lightning_7_3.png` | Namespace plus 1.7 block-atlas path |
| `textures/blocks/particle/flame_0_0.png` through `textures/blocks/particle/flame_3_7.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/flame_0_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/flame_3_7.png` | Namespace plus 1.7 block-atlas path |
| `textures/blocks/particle/cloud_0.png` through `textures/blocks/particle/cloud_3.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/cloud_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/cloud_3.png` | Namespace plus 1.7 block-atlas path |
| `textures/blocks/particle/path.png`, `textures/particle/path.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/path.png` | Namespace plus 1.7 block-atlas copy; direct-texture copy used by the wall-visible Clairvoyance renderer |
| `textures/spells/arc.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/arc.png` | Namespace/path only |
| `textures/spells/flame_ray.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/flame_ray.png` | Namespace/path only |
| `textures/spells/freeze.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/freeze.png` | Namespace/path only |
| `textures/spells/heal.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/heal.png` | Namespace/path only |
| `textures/spells/ignite.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ignite.png` | Namespace/path only |
| `textures/spells/light.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/light.png` | Namespace/path only |
| `textures/spells/magic_missile.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/magic_missile.png` | Namespace/path only |
| `textures/spells/none.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/none.png` | Namespace/path only |
| `textures/spells/summon_zombie.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_zombie.png` | Namespace/path only |
| `textures/spells/telekinesis.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/telekinesis.png` | Namespace/path only |
| `textures/spells/cure_effects.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/cure_effects.png` | Namespace/path only |
| `textures/spells/smoke_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/smoke_bomb.png` | Namespace/path only |
| `textures/spells/snowball.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/snowball.png` | Namespace/path only |
| `textures/spells/thunderbolt.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/thunderbolt.png` | Namespace/path only |
| `textures/spells/mind_trick.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/mind_trick.png` | Namespace/path only |
| `textures/spells/transportation.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/transportation.png` | Namespace/path only |
| `textures/spells/fireball.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/fireball.png` | Namespace/path only |
| `textures/spells/firebomb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/firebomb.png` | Namespace/path only |
| `textures/spells/fire_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/fire_sigil.png` | Namespace/path only |
| `textures/entity/fire_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/fire_sigil.png` | Namespace/path only |
| `textures/spells/frost_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/frost_sigil.png` | Namespace/path only |
| `textures/entity/frost_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/frost_sigil.png` | Namespace/path only |
| `textures/spells/lightning_ray.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_ray.png` | Namespace/path only |
| `textures/spells/spark_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/spark_bomb.png` | Namespace/path only |
| `textures/items/spark_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/item/spark_bomb.png` | Namespace/path only |
| `textures/spells/homing_spark.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/homing_spark.png` | Namespace/path only |
| `textures/entity/spark.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/spark.png` | Namespace/path only |
| `textures/spells/lightning_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_sigil.png` | Namespace/path only |
| `textures/entity/lightning_sigil.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/lightning_sigil.png` | Namespace/path only |
| `textures/spells/lightning_arrow.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_arrow.png` | Namespace/path only |
| `textures/entity/lightning_arrow.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/lightning_arrow.png` | Namespace/path only; artwork unchanged, with linear/clamped sampling via our `.mcmeta` and half-texel-inset UVs for the original 16x5 bolt region. SHA-256 `6a5e5a3914121592c627bc6b7e1bfa39739a46eaa8123ef7d8f2031c7cdf6161` |
| `textures/spells/force_arrow.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/force_arrow.png` | Namespace/path only; SHA-256 `15f9d0de80456b8594088c3c19540726f5a5f00b74c31d07eff95cb41e2e717b` |
| `textures/spells/clairvoyance.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/clairvoyance.png` | Namespace/path only |
| `textures/spells/pocket_workbench.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/pocket_workbench.png` | Namespace/path only; SHA-256 `cc089017c8b82cfd56336e7996e18bcc1c7d476a3f47b257f9f389e34ee5a83d` |
| `textures/entity/force_arrow.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/force_arrow.png` | Namespace/path only; artwork unchanged, with linear/clamped sampling via our `.mcmeta` and half-texel-inset UVs for each atlas region to prevent body/ring/cap bleeding. SHA-256 `232fa2e07ac4c0ea3a083ba983265cd97fb4b66d72192b496401a4803be6aabf` |
| `textures/spells/life_drain.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/life_drain.png` | Namespace/path only |
| `textures/spells/summon_skeleton.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_skeleton.png` | Namespace/path only |
| `textures/spells/metamorphosis.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/metamorphosis.png` | Namespace/path only |
| `textures/spells/wither.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/wither.png` | Namespace/path only |
| `textures/spells/intimidate.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/intimidate.png` | Namespace/path only |
| `textures/spells/banish.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/banish.png` | Namespace/path only; SHA-256 `325376f9d3c7c6be15519151f787fe596fd17557db97ed9c8158833053e32c93` |
| `textures/spells/poison.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/poison.png` | Namespace/path only; SHA-256 `ef15f9285728df1142ed8f054743f80b5d5d54a275539dbf84c61696d362eb5b` |
| `textures/spells/growth_aura.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/growth_aura.png` | Namespace/path only; SHA-256 `fe14b5deb9ec4ce93841504d8cd68041afaf4406866ee28ab24edeaf7eea7bd9` |
| `textures/spells/bubble.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/bubble.png` | Namespace/path only; SHA-256 `aee90e1d98706efb50ec701d948465176dea185c780b7ab4fa6399fe3bd2081c` |
| `textures/spells/whirlwind.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/whirlwind.png` | Namespace/path only; SHA-256 `9ac54f3c695cfc1d587bb22577ec96bfcbd225f5052c36d69c6b0f5aea76dd0a` |
| `textures/spells/poison_bomb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/poison_bomb.png` | Namespace/path only; SHA-256 `50763f12dc466e23f06443f50c706326bf622750484531bc648a4cd9809ef1e4` |
| `textures/spells/summon_spirit_wolf.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_spirit_wolf.png` | Namespace/path only; SHA-256 `dde3172f5645d727d4816f04ebe65ef2fbbe294dd4dc132acb5be43d8464c8c1` |
| `textures/spells/summon_spirit_horse.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_spirit_horse.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `62f69c4d4830e7967c4dc394d472ea0843e22424873aa730f7b9c36d7756296b` |
| `textures/spells/spider_swarm.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/spider_swarm.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `1bc51e6b0ece6e42fed0fed5c629eedd3f1b8f930ead5b850993b78050cbf765` |
| `textures/spells/slime.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/slime.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `5308780d9e56f99263d3ef892a3ae3643cf9bef0f3e29e96b6a739d690016cfc` |
| `textures/spells/cobwebs.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/cobwebs.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `859b37c0526e9e0320634d4d70d4eabcc48b150d17bad702c162bceffaa2bbda` |
| `textures/spells/petrify.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/petrify.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `4dc0a92a1e83c18b09b4820b693fba87161bd9a9b49c8ce3ee0a697be3aa9e45` |
| `textures/spells/invisibility.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/invisibility.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `dce00d3921893dbe2dd8a6797009bf12dca814c75b5278eea0536498d11e10a4` |
| `textures/spells/levitation.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/levitation.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `a2e9844f5c79d666ef80f7a90e5c51eb95509aac2d3fc560041a92ce6c724eb5` |
| `textures/spells/force_orb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/force_orb.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `656b0579a8f308ea0beab134830bde4fe04d4e040c5f4726e83092e0a6cd805d` |
| `textures/entity/force_orb.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/force_orb.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; original ring detail retained byte-for-byte, with linear/clamped sampling via our `.mcmeta` and a runtime geometry taper on the outer two texels only. SHA-256 `e4ac862191f907ccfc66ace83848811bb25b052040fc95daffe2fb85366c1728` |
| `textures/spells/sixth_sense.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/sixth_sense.png` | Namespace/path only; SHA-256 `a668455bd8ba7777dbf9953a51a9ab50ec36689652df79c7af5bd1d5256f9ba7` |
| `textures/spells/darkvision.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/dark_vision.png` | Canonical 1.12 spell ID retained while adapting the Redux alias; SHA-256 `76071c8c9f83398160866def746519beadb1b32fc0e8e4b91bab3f6b1e14aa37` |
| `textures/spells/blink.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/blink.png` | Namespace/path only; SHA-256 `df05538b693a73604d2c6123cc5f7d49679625ae5c18cdfbde032f51cc6d6bf8` |
| `textures/spells/agility.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/agility.png` | Namespace/path only; SHA-256 `40b28be654c56ad2f67f68b590232ae9dc79754884b59ad39941d1d06a702b64` |
| `textures/spells/oakflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/oakflesh.png` | Namespace/path only; SHA-256 `00737df6ad31e761c0648bdd61fae162d1cd8b96b06d99e81dfd13d34d3f733e` |
| `textures/spells/conjure_sword.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/conjure_sword.png` | Namespace/path only; SHA-256 `be9199ef9c23bc68bf2ad48a307faa1c55a6c515d9141811b46d801e5e4fb556` |
| `textures/items/spectral_sword.png`, `textures/items/spectral_sword_conjuring_0.png` through `textures/items/spectral_sword_conjuring_7.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only; base SHA-256 `8b9d4d17c884d8bdc0df2fbb494896fe4ababed3786e9a4fbe9bcdf940c07545` |
| `textures/spells/conjure_pickaxe.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/conjure_pickaxe.png` | Namespace/path only; SHA-256 `02e82dda94a6534b111c8becabc1693f995c8b279953b9905ea7e0e603c6dc17` |
| `textures/items/spectral_pickaxe.png`, `textures/items/spectral_pickaxe_conjuring_0.png` through `textures/items/spectral_pickaxe_conjuring_7.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only; base SHA-256 `f90e3a7723f5f5a4dca81dab3843a9915a52daf881c42354ed44acc830599db0` |
| `textures/spells/conjure_bow.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/conjure_bow.png` | Namespace/path only; SHA-256 `a805e04f1e485dafb70be176ccdd2c92cba20d8fbe78d9c7ce50f50689743220` |
| `textures/items/spectral_bow_standby.png`, `textures/items/spectral_bow_pulling_0.png` through `textures/items/spectral_bow_pulling_2.png`, and `textures/items/spectral_bow_conjuring_0.png` through `textures/items/spectral_bow_conjuring_7.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only; standby SHA-256 `ad119c0378d3c067dc4065e784d66468a4f040c31598d32c634ef33780a79491` |
| `textures/spells/flaming_axe.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/flaming_axe.png` | Namespace/path only; SHA-256 `4030ece3db9be1881b3cb172c829d85d1b5f85b7c983ac89d34224c489139ec0` |
| `textures/spells/greater_fireball.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/greater_fireball.png` | Namespace/path only; SHA-256 `83509cf6b3223b56c95ab012c607e394543c609bbea96d28ed8f5db1c929d2ff` |
| `textures/spells/flaming_weapon.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/flaming_weapon.png` | Namespace/path only; SHA-256 `d1b2f20054739a6de7f96d15d9ba8ee35d9227094abc96b9ddba7050d05dec5c` |
| `textures/spells/blizzard.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/blizzard.png` | Namespace/path only; SHA-256 `27aa6a5f27e1dd0ccab5c2283adc0c2cd912d1c1793cbcc7dea7d22ac23f6745` |
| `textures/spells/summon_ice_wraith.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_ice_wraith.png` | Namespace/path only; SHA-256 `0df778e194a1c7ea7810e0cd767f2fc3961aea08da37b57f4ccb4b5dde69629d` |
| `textures/entity/ice_wraith.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_wraith.png` | Namespace/path only; SHA-256 `654658b5cc0c40210e7a269c4e56bc04c4fb0249b02a383674ba9ef5082a4813` |
| `textures/spells/ice_shroud.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_shroud.png` | Namespace/path only; SHA-256 `444fc7a32f1ae15104efd3e966b34768a91218109e00b5dc2bb34707bf1aa3a2` |
| `textures/gui/potion_icons/ice_shroud.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/ice_shroud.png` | Redux mob-effect icon mapped to the 1.7 potion-icon path; SHA-256 `54919e685ce195478ffe880a59f3d7b8c8e0f4af48a1afbcd8eec5be5470c915` |
| `textures/spells/ice_charge.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_charge.png` | Namespace/path only; SHA-256 `16f20b697ba15e8d0d024d38268bc1851a66ca3a4809e99a29a1893a5716b80f` |
| `textures/entity/ice_charge.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_charge.png` | Namespace/path only; SHA-256 `a687c08f0de891ed7f07fa2bbc265329441985fb4b9eba48fe9126eb9a66f26e` |
| `textures/spells/frost_axe.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/frost_axe.png` | Namespace/path only; SHA-256 `496cb2c6da135343f1caef89fc31eeadbc6bf0926dda67c22dbc65a7f08b2730` |
| `textures/items/frost_axe.png` and `textures/items/frost_axe_conjuring_0.png` through `textures/items/frost_axe_conjuring_7.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/items/` | Namespace/path only; base SHA-256 `9a0ccf70ae0a410d37b7dc33e1048fda87d2aec176e22a1ce74d86678caf654f` |
| `textures/spells/ice_lance.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_lance.png` | Namespace/path only; SHA-256 `6523ecfcef010e414453c752a0d701034d80730f39c8c8ca4505acbf3447007d` |
| `textures/entity/ice_lance.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_lance.png` | Namespace/path only; SHA-256 `18cd95beeb4b52efe6642ee75cc4418afaa14e7275dcd298f7921510da01bd48` |
| `textures/spells/freezing_weapon.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/freezing_weapon.png` | Namespace/path only; SHA-256 `54f50a2616698cab4a7c58cb09757219fd802fa5e4d7fd3f81029b7dfcddbe53` |
| `textures/spells/ice_spikes.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_spikes.png` | Namespace/path only; SHA-256 `2633ca8a3348b74508d5246b2cdcbb8082798eac6c1bad86f7cf06ffc25e0d7c` |
| `textures/spells/invoke_weather.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/invoke_weather.png` | Namespace/path only; SHA-256 `fcb0c58bd9116b0a6c54ddff0c56a3dba86154aa0cb03058ebb11979dac24b0c` |
| `textures/spells/chain_lightning.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/chain_lightning.png` | Namespace/path only; SHA-256 `91f6d56a8546d037e0ef8253dcddb03d1ebfc1743a1b96888f3adcc9b9e57e08` |
| `textures/spells/lightning_bolt.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_bolt.png` | Namespace/path only; SHA-256 `fb1eaf9728f42424a7d3208cc5ab04651ea5f96786f9029366dc0542c9837969` |
| `textures/spells/summon_lightning_wraith.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_lightning_wraith.png` | Namespace/path only; SHA-256 `41e565be5977aede9281abe830940b2d577d326ee5838d54a03bf513d52602f4` |
| `textures/entity/lightning_wraith.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/lightning_wraith.png` | Namespace/path only; SHA-256 `5aedbf5b57e1c22a9e9be541f45af39fab4a5e702dc53bae518b7791f490401c` |
| `textures/spells/static_aura.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/static_aura.png` | Namespace/path only; SHA-256 `e7a06ed95d096fd449f21944234a8004a025311b7d8e5bb2d2a0e7c78a19070c` |
| `textures/gui/potion_icons/static_aura.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/static_aura.png` | Redux mob-effect icon mapped to the 1.7 potion-icon path; SHA-256 `7ceca7035a8edd16d6d40887ff4e3b4fbc642f69d7e40a2e4b8a31a2582615c4` |
| `textures/spells/lightning_disc.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_disc.png` | Namespace/path only; SHA-256 `f61644b461d6c42f3283c58e67442c5b504dbd6a15c58135409248a587f7c54b` |
| `textures/entity/lightning_disc.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/lightning_sigil.png` | Byte-identical disc-only copy of the original sigil artwork, with linear/clamped sampling via our `.mcmeta`; this does not change Lightning Sigil's sampling. Cached runtime geometry fades only the outer two texels to remove the original 8.6%-alpha image boundary. SHA-256 `984800b2adfaabc5ca62532d3fdd6439c7d956e9e5ec387050964f94ae6e0985` |
| `textures/spells/lightning_pulse.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/lightning_pulse.png` | Namespace/path only; SHA-256 `69a5b240166fdc652a846066f2086f0591cb78034a23827806446a04543602f6` |
| `textures/blocks/particle/lightning_pulse_0.png` through `textures/blocks/particle/lightning_pulse_7.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/lightning_pulse_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/lightning_pulse_7.png` | Namespace plus 1.7 block-atlas path |
| `textures/spells/mind_control.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/mind_control.png` | Namespace/path only; SHA-256 `0eeaa17cd4fbdad4360e31eaebc84229dee80b48891f3eefcb9e6bf00bde6181` |
| `textures/gui/potion_icons/mind_control.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/mind_control.png` | Redux mob-effect icon mapped to the 1.7 potion-icon path; SHA-256 `f436983c048c6106955bfb491bb1de403a360275c1e48b2077ee1f7e2f8d0aab` |
| `textures/entity/mind_control_overlay.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/mind_control_overlay.png` | Namespace/path only; SHA-256 `8a29ee425ef51286cb2d33236a41f0427075e8f50d6d4441a559eb1db14150a9` |
| `textures/entity/ice_spike.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_spike.png` | Namespace/path only; SHA-256 `199ae4e4157c05fa46d66a61879cca8d3454df73813d3beb935ad8716948a496` |
| `textures/items/flaming_axe.png`, `textures/items/flaming_axe.png.mcmeta`, and `textures/items/flaming_axe_conjuring_0.png` through `textures/items/flaming_axe_conjuring_7.png` with their available `.mcmeta` files | Matching files under `common/src/main/resources/assets/ebwizardry/textures/item/` | Namespace/path only; animated base SHA-256 `30d06da4db2c3874ff9a729edd3725b174ea1268e128a4c3071781ba63858c9f` |
| `textures/entity/spirit_wolf.png` | None: original artwork by [anatevka](https://anatevka-xd.github.io/art/) | Replaces the Redux texture first imported from `common/src/main/resources/assets/ebwizardry/textures/entity/spirit_wolf.png` (SHA-256 `f63a50ef3b9d3c1a87057b8082614a4250ec2ead37113e4b21fc61faf66c2732`); SHA-256 `4b419dfecb8138407ebf3a5ebf013e73a1e1011068bf84774bb3eaa5067d2586` |
| `textures/entity/spirit_horse.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/spirit_horse.png` | Namespace/path only; sourced from later Redux commit `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`; SHA-256 `6ac241c2c1a2bb7945a0254c6c1ba87d1015cc082a7e47d7880fdf41c38a139e` |
| `textures/spells/firebolt.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/firebolt.png` | Namespace/path only |
| `textures/entity/firebolt.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/firebolt.png` | Namespace/path only |
| `textures/spells/pocket_furnace.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/pocket_furnace.png` | Namespace/path only |
| `textures/spells/frost_ray.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/frost_ray.png` | Namespace/path only |
| `textures/spells/summon_snow_golem.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_snow_golem.png` | Namespace/path only |
| `textures/spells/ice_shard.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_shard.png` | Namespace/path only |
| `textures/entity/ice_shard.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ice_shard.png` | Namespace/path only |
| `textures/spells/ice_statue.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ice_statue.png` | Namespace/path only; SHA-256 `5d84074111a72f5520f19a47b4b5494e9a958a3fed30992748fe0fb327d1c0e9` |
| `textures/spells/imbue_weapon.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/imbue_weapon.png` | Namespace/path only; SHA-256 `9c4d766d944a675272b6fbdf7158f65e9986508a7118931046e363b49f466611` |
| `textures/spells/shield.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/shield.png` | Namespace/path only; SHA-256 `0258836c7f122072c9dc32ac8634f0bdcaf832b8d400392aee61472b2a16a1a7` |
| `textures/spells/replenish_hunger.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/replenish_hunger.png` | Namespace/path only; SHA-256 `0959270d6abf4434a7ce5b51e74d8d466eb4db410262716c67fd32311d05ba08` |
| `textures/spells/heal_ally.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/heal_ally.png` | Namespace/path only; SHA-256 `66e8d3153aebc22776c14ac930642aacf57690001b3cc09d8611c7448aa88093` |
| `textures/spells/invigorating_presence.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/invigorating_presence.png` | Namespace/path only; SHA-256 `bb7b2f9155f922d813a3279c859040cc3a9f78180fae03cec5840e24fd938d6e` |
| `textures/spells/summon_blaze.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_blaze.png` | Namespace/path only; SHA-256 `19e6234a2a9f6a57fd2f9f682b25a3ac7342821b772c3d3996bc4f90889ca036` |
| `textures/spells/summon_wither_skeleton.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/summon_wither_skeleton.png` | Namespace/path only; SHA-256 `8fc9b00136c6762fd785feee6aa527cd820f66242158e4e01da49cecc8503af0` |
| `textures/spells/entrapment.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/entrapment.png` | Namespace/path only; SHA-256 `304a51e364cc21a6c00d28c563b8d6145440dea63bbad1fcb32f94755f78642f` |
| `textures/entity/entrapment.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/entrapment.png` | Namespace/path only; SHA-256 `c653d87376272c575799bdcc4b3bbbc99b7ebe49fbd25f62a500a8d7bfe63f90` |
| `textures/spells/darkness_orb.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/darkness_orb.png` | Namespace/path only; SHA-256 `ff44e270808dc9b058c21e886f1441cf10904dfcf0c71db44666b07fd7af278a` |
| `textures/entity/darkness_orb.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/darkness_orb.png` | Namespace/path only; artwork unchanged, with linear/clamped sampling via our `.mcmeta`. The original already has transparent borders, so no radial crop or alpha feather is applied. SHA-256 `dc45b09b5b36429b47b769b28779697d7fe8b5ceebf24010b336dac7dfa73075` |
| `textures/spells/shadow_ward.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/shadow_ward.png` | Namespace/path only; SHA-256 `9d9db53d48fdf7c3513cf765281e5563e16227eb2eef12db47057843f13e030a` |
| `textures/entity/shadow_ward.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/shadow_ward.png` | Namespace/path only; SHA-256 `f5efda1f8202cf0b11f6ecae0bf1ddb740b5132b8fc9bd0999e72317e0de0e59` |
| `textures/spells/decay.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/decay.png` | Namespace/path only; SHA-256 `cfe0bf5316f311be02f59792728edbfd412eed8799f17dae7fe609487af9d0df` |
| `textures/gui/potion_icons/decay.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/decay.png` | Redux mob-effect icon mapped to the 1.7 potion-icon path; SHA-256 `0b41bcd5be3b3849772357637eec9019578f7d591e775820e96fcd0a96cd2e41` |
| `textures/spells/curse_of_soulbinding.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/curse_of_soulbinding.png` | Namespace/path only; SHA-256 `87b0f62a0322e7bc204d3f4a44195a21507fb8557248ee8cf65ce9b3bfc2cb45` |
| `textures/gui/potion_icons/curse_of_soulbinding.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/curse_of_soulbinding.png` | Redux mob-effect icon mapped to the 1.7 potion-icon path; SHA-256 `cb799ddf6bf45ba4a116ea2db46762e6999236c0914666b0be02cfb5794e3839` |
| `textures/spells/water_breathing.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/water_breathing.png` | Namespace/path only; SHA-256 `8fbcb855cd3561ae9e52435be20a3f524f0cef3389178c40fe11e92945556715` |
| `textures/spells/tornado.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/tornado.png` | Namespace/path only; SHA-256 `f95eafc6aa6de6723eb8bf1881f6d732c4511f8f533981c2c6f27764a5c68f07` |
| `textures/spells/glide.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/glide.png` | Namespace/path only; SHA-256 `34ef565f4e460c464d98b2f47666be6e8e4a638d144e349e3277769fa1d1bb22` |
| `textures/entity/decay/decay_0.png` through `textures/entity/decay/decay_9.png` | Matching files under `common/src/main/resources/assets/ebwizardry/textures/entity/decay/` | Namespace/path only; SHA-256 values `51849486556f49b8fec5fbe55cda86b19638f39f8668242476c1d2c6e09c4e97`, `0df0ad5e6d8ff493e734d438fde22bede4f905c52857dff56966b68f7451e3c7`, `fb1cacd205285ed5f7e17c566b8d0f6fac0971122a41972517a81c77f0a01a8a`, `a93132fed28d2a7c8482d7745c245838fd41c97b685a3ed011459005c11877a4`, `a0f13211d68ba66fd3749454b63d2954a7befd30bdb42082a46424412adf86e6`, `4c8b50f375b151b8b66b262615fd10343b13d83c618a49fe473ef207e491300c`, `babb78d0be6fe414cacd9a2f0298735c0f40025d1e7c85870726c7664b110916`, `708953692a2ba4ef1df427e46fdd80da55051630d6e8f4dcb01c53633ae977e1`, `4bf746b932d54f4a9f1d58bfaa2530fcc13f7e493f3b616cb50bca2cf4046d5f`, and `08b27f4f7bf96c7796ba5d15843c5ca4aff630d52bed33df20a037ff335e9f4d` |
| `textures/spells/ring_of_fire.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/ring_of_fire.png` | Namespace/path only; SHA-256 `0cb2e1b2150530c1413186d7d0c3a972dd543abae230f84c828e9c19dbbb6d8e` |
| `textures/spells/detonate.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/detonate.png` | Namespace/path only; SHA-256 `2b7f3f4a770fe3d383f8b994864fcf2faebd70c3faf5c4e85dce2671835b67e6` |
| `textures/spells/fire_resistance.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/fire_resistance.png` | Namespace/path only; SHA-256 `8ecfcfbce81ae097fe069bfcf5c57e7e30716a47625d8aabd6f388c4b98e06e6` |
| `textures/spells/fireskin.png` | `common/src/main/resources/assets/ebwizardry/textures/spells/fire_skin.png` | Namespace plus canonical 1.12 spell-ID rename; SHA-256 `158fb2cb87cdc9464a0f9c27bd752ffcb74fe1d5360f00984e2df44e806c7c1a` |
| `textures/gui/potion_icons/fireskin.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/fireskin.png` | Namespace plus 1.7 custom potion-icon path; SHA-256 `01479e4ae30bab44a8a84cc41be4d3bf2b38fa84cdd93bf6d8c833072de56271` |
| `textures/entity/ring_of_fire.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/ring_of_fire.png` | Namespace/path only; SHA-256 `0bdc42b664f99667ee762791cca2d4610f435b778cea02604d63f18bfe7854df` |
| `textures/entity/shield.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/shield.png` | Namespace/path only; SHA-256 `29118883edbf0f990c1cf049873bab9f582d78f66b2afe76e8495a6d787469d5` |
| `textures/entity/ice_statue_skin.png` | Derived from `common/src/main/resources/assets/ebwizardry/textures/entity/frost_overlay.png` | Alpha channel made opaque so the renderer can apply one uniform, depth-writing translucency value without compounding the source overlay alpha; source SHA-256 `ef30f876fe5dbc8377f9b1e6d9eaea725f8df78c759f1141116d3e8551376a43`, derived SHA-256 `2909abc0dea5a6adfd5bdc6b92d4f7eba5ce80412b90a3f5b6556a4f2e3914b5` |
| `textures/entity/frost_overlay.png` | `common/src/main/resources/assets/ebwizardry/textures/entity/frost_overlay.png` | Namespace/path only; SHA-256 `ef30f876fe5dbc8377f9b1e6d9eaea725f8df78c759f1141116d3e8551376a43` |
| `textures/gui/frost_overlay.png` | `common/src/main/resources/assets/ebwizardry/textures/gui/frost_overlay.png` | Namespace/path only; SHA-256 `c9ba9b3cbf52170337142073072b3fccce0d6b860b1fda0f7e264d9c759342dc` |
| `textures/blocks/particle/ice_0.png` through `textures/blocks/particle/ice_7.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/ice_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/ice_7.png` | Namespace plus 1.7 block-atlas path |
| `textures/blocks/particle/snow_0.png` through `textures/blocks/particle/snow_3.png` | `common/src/main/resources/assets/ebwizardry/textures/particle/snow_0.png` through `common/src/main/resources/assets/ebwizardry/textures/particle/snow_3.png` | Namespace plus 1.7 block-atlas path |
| `sounds/magic.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/magic.ogg` | Namespace/path only |
| `sounds/ice.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/ice.ogg` | Namespace/path only |
| `sounds/arc1.ogg` through `sounds/arc3.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/arc1.ogg` through `common/src/main/resources/assets/ebwizardry/sounds/arc3.ogg` | Namespace/path only |
| `sounds/heal.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/heal.ogg` | Namespace/path only |
| `sounds/summon1.ogg`, `sounds/summon2.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/summon1.ogg`, `common/src/main/resources/assets/ebwizardry/sounds/summon2.ogg` | Namespace/path only |
| `sounds/conjure.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/conjure.ogg` | Namespace/path only |
| `sounds/buff.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/buff.ogg` | Namespace/path only; SHA-256 `555544b677425dfe93c2754386add753339deda3eade75ad40882a077b8c8304` |
| `sounds/small_aura_start.ogg`, `sounds/small_aura_loop.ogg`, `sounds/small_aura_end.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only; SHA-256 `3b5ba40b74741645fd3ad73fbc221bebd4daf962c186df788826d06973c4bc15`, `2f92ccaaa02aa1c4fe9316ac5b76a35194a8d0ff59d901e89cae5ec02bef5b99`, and `656be8ab1fcc19e88bb372d53aec799c04c1e597e55fd13c80b3dd6306d1315a` |
| `sounds/aura_start.ogg`, `sounds/aura_loop.ogg`, `sounds/aura_end.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only; SHA-256 `d6966035a76356889d7b4c81fb083176217deb959986348cbb8847235b1601f7`, `c9aecd41d6bc1f8fb8b1276b6399ccca195ebc8cbfc9d557b199ad85f8755540`, and `22fef05f58004157ce59fac92a5024fc212ce9c2d730fc58b1e2db977c60453b` |
| `sounds/whoosh1.ogg`, `sounds/whoosh2.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/whoosh1.ogg`, `common/src/main/resources/assets/ebwizardry/sounds/whoosh2.ogg` | Namespace/path only; SHA-256 `5223525d8c1da15b489980906d26bdf454f780593f9214579d99db12e6cefe4e` and `bb1069c74534d81f0ed53b711d1432279081414ace50dc0d2aadc746728e149b` |
| `sounds/slice.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/slice.ogg` | Namespace/path only; SHA-256 `18c9e292a1cead174969e959c9cbb74db8f52f438775b64e8c8d39b3c397134d` |
| `sounds/conjure_large.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/conjure_large.ogg` | Namespace/path only; SHA-256 `58772fde8f930d693655fb98cba2fef96f4682fbe641fbe92b481bf20a3b5969` |
| `sounds/flames_start.ogg`, `sounds/flames_loop.ogg`, `sounds/flames_end.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/flames_start.ogg`, `common/src/main/resources/assets/ebwizardry/sounds/flames_loop.ogg`, `common/src/main/resources/assets/ebwizardry/sounds/flames_end.ogg` | Namespace/path only |
| `sounds/frost_start.ogg`, `sounds/frost_loop.ogg`, `sounds/frost_end.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only |
| `sounds/lightning_ray_start.ogg`, `sounds/lightning_ray_loop.ogg`, `sounds/lightning_ray_end.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only |
| `sounds/shockwave.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/shockwave.ogg` | Namespace/path only; SHA-256 `43e0581e496cee68c31d77733a6f420ab66b1c87af06078d52424261ad776b66` |
| `sounds/dark_aura_start.ogg`, `sounds/dark_aura_loop.ogg`, `sounds/dark_aura_end.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only |
| `sounds/freeze.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/freeze.ogg` | Namespace/path only; used for the snow-golem dissolve cue as in the official Ice Giant despawn |
| `sounds/select.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/select.ogg` | Namespace/path only |
| `sounds/spellbind.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/spellbind.ogg` | Namespace/path only |
| `sounds/book.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/book.ogg` | Namespace/path only |
| `sounds/chargeup.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/chargeup.ogg` | Namespace/path only |
| `sounds/ice_age.ogg`, `sounds/wind.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only; SHA-256 `2b32a4dc4b88a3f25e25acf9f19e78d30e46c2bd61b6549e3d3c6e7de9fe3d8a` and `f6bbb93781e7f36a00ed9975b1de3ef21a6031b5f5a552b49faa15efd097fd43` |
| `sounds/zoom1.ogg` through `sounds/zoom3.ogg` | Matching files under `common/src/main/resources/assets/ebwizardry/sounds/` | Namespace/path only; SHA-256 `221361da0e5c16f7a614fa6fa9606248ed13ae8a6e10dad5160cadb32085bf67`, `c6bad5e2d166551d5d0553e1575208c262bae4c5ad03efb48c1800dc1dd72b86`, and `2816de4991e136668f9c1a990d02f8fecffa54dd73735b34bfb904469c7d5c8a` |
| `textures/gui/potion_icons/frost.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/frost.png` | Namespace/path only |
| `textures/gui/potion_icons/mind_trick.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/mind_trick.png` | Namespace/path only |
| `textures/gui/potion_icons/fear.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/fear.png` | Namespace/path only |
| `textures/gui/potion_icons/sixth_sense.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/sixth_sense.png` | Moved to the 1.7 custom potion-icon path; SHA-256 `15f6640ba4832080c2b8980c86c4be97ba1a1f23b95489675d4c9b0e73e6c8be` |
| `textures/gui/potion_icons/oakflesh.png` | `common/src/main/resources/assets/ebwizardry/textures/mob_effect/oakflesh.png` | Moved to the 1.7 custom potion-icon path; SHA-256 `75f2e44975541d31ef9690d30b67e225c25b276490dcd8af743f7f9b0489742b` |
| `sounds/effect1.ogg`, `sounds/effect2.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/effect1.ogg`, `common/src/main/resources/assets/ebwizardry/sounds/effect2.ogg` | Namespace/path only |
| `sounds/combust.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/combust.ogg` | Namespace/path only |
| `sounds/force.ogg` | `common/src/main/resources/assets/ebwizardry/sounds/force.ogg` | Namespace/path only; SHA-256 `b49461171b277343a086e90a8bb597d67efac0956017878444f649c7b15b1d93` |

## Minecraft 1.12 compatibility sounds

Source: Minecraft Java Edition 1.12 asset index

The official Glide spell references sounds introduced after Minecraft 1.7.
These compatibility copies preserve that sound design on the older runtime.

| Uralte Zauber path | Upstream asset | Changes |
| --- | --- | --- |
| `sounds/glide_loop.ogg` | `minecraft/sounds/item/elytra/elytra_loop.ogg` (SHA-1 `90d599a1760137a7c4d7a52c77f5c65c02f137d4`) | Downmixed from stereo 48 kHz to positional mono 44.1 kHz Ogg Vorbis; SHA-256 `29faeaf22c3d398fae47ddec4e774f0e1e9580745ba4bcd5782a89e63db11ed6` |
| `sounds/glide_end.ogg` | `minecraft/sounds/ui/toast/out.ogg` (SHA-1 `167a4f93c12d2d03d9ce266b8cb67065281bd218`) | Downmixed from stereo 48 kHz to positional mono 44.1 kHz Ogg Vorbis; SHA-256 `3339623486387b1c589aceb43f15b8d13767d1e3f5740edf67066e7169b32572` |

## Electroblob's Wizardry 1.12 placeholders

Source: <https://github.com/Electroblob77/Wizardry>

Commit: `d6087dfb9b82653ba688b70a1d8f049862dbcf1b`

These non-Redux GUI assets are temporary development placeholders requested
for visual parity. They must be replaced with commissioned originals before a
public release.

| Uralte Zauber path | Upstream path | Changes |
| --- | --- | --- |
| `textures/gui/sixth_sense_overlay.png` | `src/main/resources/assets/ebwizardry/textures/gui/sixth_sense_overlay.png` | Namespace/path only; SHA-256 `fdbbc01fd91c06c5597f2de3275e5a5573aa1405233abf7bd281e0b28eceb367` |
| `textures/gui/blink_overlay.png` | `src/main/resources/assets/ebwizardry/textures/gui/blink_overlay.png` | Namespace/path only; shared by Sixth Sense activation/expiry and Banish; SHA-256 `3dd48c454004ef93a9695db664813bb8723735e69ab2ed64ca18dd02e3a03b91` |
| `textures/gui/sixth_sense_marker_passive.png` | `src/main/resources/assets/ebwizardry/textures/gui/sixth_sense_marker_passive.png` | Namespace/path only; SHA-256 `352a5f67e7115effc45afa62898f28fc80b837c6bdb8b19b84412958e42c35e5` |
| `textures/gui/sixth_sense_marker_hostile.png` | `src/main/resources/assets/ebwizardry/textures/gui/sixth_sense_marker_hostile.png` | Namespace/path only; reserved for Dire Wolf Pelt support; SHA-256 `f0e48363266a509a959137e889ca60bac36ef752e08c7935a57e82439cae0460` |
| `textures/gui/sixth_sense_marker_player.png` | `src/main/resources/assets/ebwizardry/textures/gui/sixth_sense_marker_player.png` | Namespace/path only; reserved for Dire Wolf Pelt support; SHA-256 `ee50402adbc4e2a9c9757e37214bc38f320fa2e4633ea07cff39f19b1ad08d90` |
| `shaders/post/sixth_sense.json` | `src/main/resources/assets/ebwizardry/shaders/post/sixth_sense.json` | Reformatted for the project; retains the exact 1.12 saturation, color-matrix, phosphor, and blit passes against Minecraft 1.7's equivalent built-in shader programs; SHA-256 `cc327b611a16b6158b75ef7b16979cf7da07bceabff735ad8b294e10d2675784` |

## ZapSplat / Plasma Core

Source: <https://www.zapsplat.com>

License: [ZapSplat Standard License](https://www.zapsplat.com/license-type/standard-license/)

| Uralte Zauber path | Original asset | Changes |
| --- | --- | --- |
| `sounds/thunderbolt.ogg` | `PM_DSGNMisc_Electrick_Arc_Energy_Impact_Zap_Arc_Light_Saber_Force_25_PMSFX_PLASMCO_4175.mp3`, Plasma Core/PMSFX, (c) 2025 | Downmixed from stereo 48 kHz MP3 to mono 44.1 kHz Ogg Vorbis; original SHA-256 `4463193349630f6868c651ddb9bf1cfa7619f4306db0403399cddd6bbbf2bbd6`; converted SHA-256 `d055545011bc3271eebe2e2e26dc4cbf155938598d851dd7a7e5f8fafb8ce8db` |

## Luxbound

Source: <https://github.com/JackOfNoneTrades/luxbound> at commit `56e7c6b433943e05e5651f8e075516b9fe9dc37d`

License: LGPL-3.0

| Uralte Zauber path | Upstream path | Changes |
| --- | --- | --- |
| `textures/gui/magic_bars.png` | `src/main/resources/assets/luxbound/textures/gui/icons.png` | Path only; the reserve and stamina bars and the mental-health brains; SHA-256 `e5b1deaeffe29c9f473080d0c9348f2ade6a58478b7639e1d949283b3d9ad79f` |

## Original magic HUD icons

`textures/gui/magic_icons.png` holds two 9x9 icons drawn for Uralte Zauber: a flask for the mana reserve and a
running figure with a lightning bolt for stamina, after line-art references the project owner chose. SHA-256
`9861425b0d5d080cc3ba9a8a8a02adc1bdd5235d2d4d89428465a6c9ff9567f0`.

## Frost on the screen

`textures/gui/frost_hit_0.png` through `textures/gui/frost_hit_2.png` are original 1280x720 overlays for frost spell
hits under Enhanced Visuals: ice ferns grown from the edges over a rime crust, generated procedurally for Uralte
Zauber from seeds 7, 21 and 33. SHA-256 values
`e90f63afd677ec0dbe4103328f77ec524ad3acbfb3cee73675cbf815420a59d5`,
`16fe7e6a65138ea4bb2d5a508bfb3ad7c09691fc3f48c4f93e418ee374241bd2` and
`a9e15a91d9f1d994b4e19544e55e35806643b544c71ac525451aebb71dc4a39f`.

## Enhanced Visuals Legacy

Source: <https://github.com/AngelicIndustries/EnhancedVisualsLegacy> at commit `aae454f84f9be0fa157268eb03b00550bda0c5bd`, based on CreativeMD's Enhanced Visuals

License: GPL-3.0

| Uralte Zauber path | Upstream path | Changes |
| --- | --- | --- |
| `sounds/magic/heartbeat_in.ogg` | `src/main/resources/assets/sonicvisuals/sounds/heartbeatIn.ogg` | Path only; SHA-256 `ffb7413675c53f6ec48622e3b6a9976b770e9788e567924435a150eebec763cb` |
| `sounds/magic/heartbeat_out.ogg` | `src/main/resources/assets/sonicvisuals/sounds/heartbeatOut.ogg` | Path only; SHA-256 `ec4ad313e6014b72379b0d6d15cb7a9024d25ea2d503a3488f0f2b76e409dc9c` |

## Mana well

[Malcolm Riley's Unused Textures](https://github.com/malcolmriley/unused-textures/tree/8b85ad732023174d9a9da74e6bf2272d6c0bef17)
supplies `blocks/block_gem_sapphire_2.png` under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
The original is packaged in `textures/well/` with its credit. The renderer
uses the gem's facets with the neutral crystal palette and a moving highlight.
Riley's `blocks/brooding_brick_empowered.png` was the animation reference.
Minecraft supplies the stone bricks at runtime.

## Wizard towers

The seven NBT files in `assets/uraltezauber/structures/` are unchanged from
[Electroblob's Wizardry Redux](https://github.com/Binaris00/ElectroblobsWizardryRedux/tree/c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c/common/src/main/resources/data/ebwizardry/structures)
at revision `c1e9b6de8a69a8c226334cb1fddd1b6b4f046f1c`. The upstream directory is
`common/src/main/resources/data/ebwizardry/structures/`. The files retain their names
`wizard_tower_0.nbt`, `wizard_tower_1.nbt`, `wizard_tower_2.nbt`, `wizard_tower_3.nbt`,
`wizard_tower_chest_1.nbt`, `wizard_tower_chest_2.nbt` and `wizard_tower_chest_3.nbt`.

The pinned checkout's `gradle.properties` declares MIT. See the notice in
`assets/uraltezauber/structures/CREDITS.txt`. The 1.7 reader translates block states,
uses UZ lecterns in place of workbenches and supplies its own loot. The village
generator draws from the two plain layouts numbered 0 and 2.

## Tower residents

The eleven wizard skins and six evil wizard skins in `textures/entity/wizard/`
and `textures/entity/evil_wizard/` come unchanged from the same pinned Redux
checkout as the towers, under `common/src/main/resources/assets/ebwizardry/textures/entity/`.
The 1.7 renderer adds UZ armour and wands. The residents use the vanilla villager
sounds referenced by Redux. The tower reader takes only the resident type from
the template and places a new UZ mage beside the study lectern.

Both wizard spawn eggs use Minecraft's two vanilla spawn egg texture layers at
runtime, with the colours of the corresponding spawn eggs in Redux's `EBItems.java`.
