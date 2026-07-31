package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySigil;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;

/** Shared official floor placement and overlap rules for permanent sigils. */
public abstract class SigilBehavior extends RaySpellBehavior {

    @Override
    protected final boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    protected final boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (hit.sideHit != ForgeDirection.UP.ordinal() || !context.getWorld()
            .isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP)
            || !SpellProtections
                .canEditBlock(context.getOwner(), context.getWorld(), hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        EntitySigil sigil = createSigil(context, hit);
        if (sigil == null) {
            return false;
        }
        List overlaps = context.getWorld()
            .getEntitiesWithinAABB(getSigilClass(), sigil.boundingBox);
        return overlaps.isEmpty() && context.getWorld()
            .spawnEntityInWorld(sigil);
    }

    protected abstract EntitySigil createSigil(SpellCastContext context, MovingObjectPosition hit);

    protected abstract Class<? extends EntitySigil> getSigilClass();

    protected abstract String getCastSound();

    @Override
    protected final boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected final boolean ignoreUncollidables() {
        return false;
    }

    @Override
    protected final boolean blocksOnly() {
        return true;
    }

    @Override
    protected final void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, getCastSound(), 1, 1);
    }
}
