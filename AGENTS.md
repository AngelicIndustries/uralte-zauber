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
