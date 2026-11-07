# Uralte Zauber implementation notes

## Minecraft 1.7 custom potion synchronization

Vanilla 1.7 sends active potion effects when a client starts tracking an
entity, but ordinary non-player living entities do not broadcast potion
effects that are added, changed, or removed at runtime. This creates a
misleading failure mode: a saved mob renders an effect after loading, while a
newly affected mob does not render client particles or model overlays.

Any custom potion with client-visible behavior must explicitly synchronize
runtime changes through `PotionEffectNetworkSync`. Call `broadcastApplied`
from `applyAttributesModifiersToEntity` and `broadcastRemoved` from
`removeAttributesModifiersFromEntity`, following `PotionFrost` and
`PotionOakflesh`. Always verify both a persisted effect loaded with an entity
and an effect freshly applied to an already tracked non-player mob.

## Generic living-entity render hooks

Do not assume an injection inside `RendererLivingEntity.renderModel` covers
all living entities. Vanilla horses and dragons override that method, and
modded renderers may do the same. Cross-entity model effects should wrap the
virtual `renderModel` invocation in the common `doRender` loop, preserving its
resolved animation arguments while allowing overridden implementations to
draw the base model. Verify at least a biped, a creeper, and a horse whenever
adding a generic living-model effect.

## Centered construct spawn coordinates

Forge calls `setLocationAndAngles` before reading custom entity spawn data.
Vanilla adds `yOffset` there, unlike subsequent tracking updates. Centered
area constructs must retain the correction in `EntityTimedArea`, not add a
second correction in subclasses. Check initial spawn using the constructor's
radius, then read the configured radius and apply a tracking update: the
position and interpolation anchors must stay unchanged throughout.

## Deaths other mods divert

Other mods may cancel `LivingDeathEvent` after Uralte Zauber's listeners have
seen it: Dimensional Doors' Limbo does so at LOWEST priority, after dropping
the inventory through its own `PlayerDropsEvent`. Never assume a recorded
death or a held-back Immortal wand belongs to a real death; `Resurrection`
drops the record and releases the wand once the player is seen alive. To keep
a resurrection possible where Limbo takes the dead, postpone Limbo with
Dimensional Doors' `LimboDeathEvent` and skip it on revival with
`LimboRespawnEvent` (see `compat/dimdoors`), not with event priorities.
Grave mods gather the drops after the Immortal holds its wand back (OpenBlocks
at LOW); a revival stands the player where the grave stood and restores it
through `Resurrection.GraveKeeper` (see `compat/openblocks`). Game tests that
expect drops on the ground turn graves off with the `openblocks:spawn_graves`
gamerule. Cover each such path with a game
test, including one that cancels the death late, as `LateDeathDiverter` does.

## Moving a player after a respawn

`respawnPlayer` queues the chunks around the old body to unload. Code that
then moves the new player back there, as Resurrection does, must at once
claim those chunks and move the player into its new chunk:
`updatePlayerPertinentChunks`, then `updateEntityWithOptionalForce(player,
false)`, as dimension changes do. Otherwise an unload that comes before the
client confirms the move drops the player from the world's entity list, and
the client never receives terrain. `immortalRevivalAloneKeepsThePlayerInTheWorld`
forces that order.

## In-world game tests

`org.fentanylsolutions.uraltezauber.gametest` runs `@GameTest` methods in an
arena 40 blocks east of spawn, with scripted `TestPlayer`s: real
`EntityPlayerMP`s behind a connection that drops every packet. Run them
headless with `./gradlew runServer -PgameTests[=<name or prefix>]`, which uses
a fresh flat world in `run/gametest`, writes JUnit XML to
`run/gametest/gametest-results/` and fails the build on a failed test. In a
debug-mode game, `/uztest` lists and runs them. Prefer a game test whenever
behaviour depends on events, ticks, Baubles or entities; keep manual review
for visuals, sounds, GUIs and feel.

The harness already handles these test-player pitfalls; keep them in mind
when extending it:

- Every spawn gets a unique name and UUID. Baubles caches inventories by
  name, bound to the first entity, and prunes them once it is dead.
- The connection's channel has no FML dispatcher, so FML skips the player as
  it does fake players. A null channel throws inside FML's pipeline instead
  and can break the mod channel for real clients.
- Fall distance and pertinent chunks are updated every tick with
  `handleFalling` and `updatePlayerPertinentChunks`, as the server does for
  movement packets; `updateFallState` is a no-op for `EntityPlayerMP`. Test
  players are on the world's PlayerManager, so they load and are sent chunks
  like a client.
- A test player is not on the server's player list unless `list()` is
  called, and Resurrection requires it. Take over a respawned player with
  `TestContext.adopt`.
- `DamageSource.generic` bypasses armour and so is unblockable; use `anvil`
  for a blockable non-spell hit.
