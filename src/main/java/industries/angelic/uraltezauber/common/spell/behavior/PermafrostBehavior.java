package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityTransientIce;

public final class PermafrostBehavior extends ContinuousRaySpellBehavior {

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity entity) {
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        double radius = MineBehavior.miningRadius(
            context.getProfile()
                .getModifiers()
                .get(BuiltInSpellModifiers.BLAST_RADIUS));
        int bound = (int) Math.ceil(radius), duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0) return false;
        var world = context.getWorld();
        int cy = hit.blockY + (world.getBlock(hit.blockX, hit.blockY, hit.blockZ) == ModBlocks.PERMAFROST ? 0 : 1);
        boolean placed = false;
        for (int dx = -bound; dx <= bound; dx++)
            for (int dy = -bound; dy <= bound; dy++) for (int dz = -bound; dz <= bound; dz++) {
                if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                int x = hit.blockX + dx, y = cy + dy, z = hit.blockZ + dz;
                if (y < 1 || y >= world.getHeight()
                    || !world.blockExists(x, y, z)
                    || !ModBlocks.PERMAFROST.canBlockStay(world, x, y, z)
                    || world.getTileEntity(x, y, z) != null
                    || !world.getBlock(x, y, z)
                        .isReplaceable(world, x, y, z))
                    continue;
                if (SpellBlockPlacement.place(context.getOrigin(), x, y, z, 1, ModBlocks.PERMAFROST, 0)
                    && world.getTileEntity(x, y, z) instanceof TileEntityTransientIce ice) {
                    placed = true;
                    ice.configure(
                        context.getOwner(),
                        Math.min(72000, duration),
                        context.getProfile()
                            .base(BuiltInSpellProperties.DAMAGE)
                            .floatValue(),
                        context.getProfile()
                            .base(BuiltInSpellProperties.EFFECT_DURATION),
                        context.getProfile()
                            .base(BuiltInSpellProperties.EFFECT_STRENGTH));
                }
            }
        if (placed) UralteZauberNetwork
            .sendSpellAreaEffect(SpellIds.PERMAFROST, world, hit.blockX + .5, cy, hit.blockZ + .5, radius);
        return true;
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.PERMAFROST,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }
}
