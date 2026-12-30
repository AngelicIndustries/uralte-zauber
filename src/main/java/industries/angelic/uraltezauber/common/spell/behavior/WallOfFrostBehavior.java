package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

public final class WallOfFrostBehavior extends ContinuousRaySpellBehavior {

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        EntityLivingBase living = MultipartEntitySupport.resolveLivingOwner(target);
        if (living != null && SpellDamage.canAffect(context.getOwner(), living)) {
            int duration = duration(context);
            if (duration > 0 && FrozenEntityState.freeze(living, duration)) {
                context.getWorld()
                    .playSoundAtEntity(
                        living,
                        "uraltezauber:spell.ice_statue.freeze",
                        1,
                        0.8F + context.getWorld().rand.nextFloat() * 0.4F);
            }
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ, side = hit.sideHit;
        if (context.getWorld()
            .getBlock(x, y, z) == ModBlocks.DRY_FROSTED_ICE) return true;
        if (!context.getWorld()
            .getBlock(x, y, z)
            .isReplaceable(context.getWorld(), x, y, z)) {
            x += Facing.offsetsXForSide[side];
            y += Facing.offsetsYForSide[side];
            z += Facing.offsetsZForSide[side];
        }
        double dx = x + 0.5 - context.getX(), dy = y - context.getY(), dz = z + 0.5 - context.getZ();
        if (dx * dx + dy * dy + dz * dz <= 4) return true;
        int duration = duration(context);
        if (duration <= 0) return false;
        place(context, x, y, z, side, duration);
        if (side == 1) place(context, x, y + 1, z, side, duration);
        return true;
    }

    private static void place(ContinuousSpellCastContext context, int x, int y, int z, int side, int duration) {
        if (y < 0 || y >= context.getWorld()
            .getHeight()
            || !context.getWorld()
                .blockExists(x, y, z)
            || context.getWorld()
                .getTileEntity(x, y, z) != null
            || !context.getWorld()
                .getBlock(x, y, z)
                .isReplaceable(context.getWorld(), x, y, z))
            return;
        if (SpellBlockPlacement.place(context.getOrigin(), x, y, z, side, ModBlocks.DRY_FROSTED_ICE, 0)) {
            ((TileEntityExpiringSpellBlock) context.getWorld()
                .getTileEntity(x, y, z)).initialize(duration);
            UralteZauberNetwork.sendSpellAreaEffect(SpellIds.WALL_OF_FROST, context.getWorld(), x + .5, y, z + .5, .5);
        }
    }

    private static int duration(ContinuousSpellCastContext context) {
        return context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.WALL_OF_FROST,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }
}
