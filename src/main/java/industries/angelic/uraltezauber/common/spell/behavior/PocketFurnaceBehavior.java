package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.entity.ActiveConstructs;
import industries.angelic.uraltezauber.common.entity.EntityPocketFurnace;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.PocketFurnaceStats;
import industries.angelic.uraltezauber.common.world.ActiveConstructData.ConstructType;

/** Places Uralte Zauber's explicit dropped-item Pocket Furnace construct. */
public final class PocketFurnaceBehavior extends RaySpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.pocket_furnace";
    /** How tall a furnace stands, as EntityPocketFurnace sizes it. */
    private static final float FURNACE_HEIGHT = 0.35F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (refuseFooting(context, hit) != null) {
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

    /** Why a furnace couldn't stand on this face, or null: it needs the solid top of a block it may build on. */
    private static String refuseFooting(SpellCastContext context, MovingObjectPosition hit) {
        var world = context.getWorld();
        if (hit.sideHit != ForgeDirection.UP.ordinal()) return "message.uraltezauber.cast.top_face";
        if (!world.isSideSolid(hit.blockX, hit.blockY, hit.blockZ, ForgeDirection.UP))
            return "message.uraltezauber.cast.solid_ground";
        // Claims and locks are known to the server alone
        if (!world.isRemote
            && !SpellProtections.canEditBlock(context.getOwner(), world, hit.blockX, hit.blockY, hit.blockZ))
            return "message.uraltezauber.cast.protected";
        return null;
    }

    /** The solid top of a block, where no one else's furnace stands; the caster's own gives way to the new one. */
    @Override
    @SuppressWarnings("unchecked")
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        String refusal = refuseFooting(context, hit);
        if (refusal != null) return refusal;
        PocketFurnaceStats stats = PocketFurnaceStats.resolve(context.getProfile());
        if (!stats.isSupported()) return null;
        // The bounds the furnace takes once sized and placed
        double half = (float) (stats.getEffectRadius() * 2) / 2;
        double x = hit.hitVec.xCoord, y = hit.hitVec.yCoord, z = hit.hitVec.zCoord;
        List<EntityPocketFurnace> overlaps = context.getWorld()
            .getEntitiesWithinAABB(
                EntityPocketFurnace.class,
                net.minecraft.util.AxisAlignedBB
                    .getBoundingBox(x - half, y, z - half, x + half, y + FURNACE_HEIGHT, z + half));
        return ActiveConstructs.hasForeignOverlap(
            overlaps,
            context.getOwner()
                .getId()) ? "message.uraltezauber.cast.occupied" : null;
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
