package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFireSigil;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.FireSigilStats;

/** Official floor-only ranged placement for permanent Fire Sigils. */
public final class FireSigilBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.fire_sigil";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (hit.sideHit != ForgeDirection.UP.ordinal() || !context.getWorld()
            .isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP)
            || !SpellProtections
                .canEditBlock(context.getOwner(), context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        FireSigilStats stats = FireSigilStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        EntityFireSigil sigil = new EntityFireSigil(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            stats);
        List<EntityFireSigil> overlaps = context.getWorld()
            .getEntitiesWithinAABB(EntityFireSigil.class, sigil.boundingBox);
        if (!overlaps.isEmpty()) {
            return false;
        }
        return context.getWorld()
            .spawnEntityInWorld(sigil);
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected boolean blocksOnly() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
    }
}
