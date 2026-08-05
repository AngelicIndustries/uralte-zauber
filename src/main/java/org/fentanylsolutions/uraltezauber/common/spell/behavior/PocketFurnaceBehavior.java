package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.entity.ActiveConstructs;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.PocketFurnaceStats;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;

/** Places Uralte Zauber's explicit dropped-item Pocket Furnace construct. */
public final class PocketFurnaceBehavior extends RaySpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.pocket_furnace";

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
        PocketFurnaceStats stats = PocketFurnaceStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }
        EntityPocketFurnace furnace = new EntityPocketFurnace(
            context.getWorld(),
            context.getOwner(),
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            stats);
        List<EntityPocketFurnace> overlaps = context.getWorld()
            .getEntitiesWithinAABB(EntityPocketFurnace.class, furnace.boundingBox);
        if (ActiveConstructs.hasForeignOverlap(
            overlaps,
            context.getOwner()
                .getId())
            || !context.getWorld()
                .spawnEntityInWorld(furnace)) {
            return false;
        }
        ActiveConstructs.activate(furnace, ConstructType.POCKET_FURNACE);
        return true;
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
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.FURNACE_FIRE_CRACKLE, FALLBACK_CAST_SOUND),
            1,
            1);
    }
}
