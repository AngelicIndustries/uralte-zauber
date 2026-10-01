package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityHailstorm;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class HailstormBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        return spawn(context, entity.posX, entity.boundingBox.minY, entity.posZ);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return hit.sideHit == 1 && spawn(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    private static boolean spawn(SpellCastContext context, double x, double y, double z) {
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        float damage = (float) (SpellDataManager.current()
            .require(SpellIds.ICE_SHARD)
            .getBaseProperties()
            .require(BuiltInSpellProperties.DAMAGE) * potency);
        if (radius <= 0 || radius > 64 || duration <= 0 || !Double.isFinite(radius) || !Float.isFinite(damage))
            return false;
        double dx = context.hasCaster() ? context.requireCaster().posX - x : -context.getDirection().xCoord;
        double dz = context.hasCaster() ? context.requireCaster().posZ - z : -context.getDirection().zCoord;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > 0) {
            x += dx / distance * 3;
            z += dz / distance * 3;
        }
        EntityHailstorm storm = new EntityHailstorm(context.getWorld());
        storm.initialize(context.getOwner(), x, y + 5, z, duration, radius, damage, 0);
        var shardProperties = SpellDataManager.current()
            .require(SpellIds.ICE_SHARD)
            .getBaseProperties();
        storm.setFrost(
            shardProperties.require(BuiltInSpellProperties.EFFECT_DURATION),
            shardProperties.require(BuiltInSpellProperties.EFFECT_STRENGTH));
        if (storm.boundingBox.maxY >= context.getWorld()
            .getHeight()) return false;
        storm.rotationYaw = context.hasCaster() ? context.requireCaster().rotationYawHead
            : (float) Math.toDegrees(Math.atan2(-context.getDirection().xCoord, context.getDirection().zCoord));
        if (!context.getWorld()
            .getEntitiesWithinAABB(EntityHailstorm.class, storm.boundingBox)
            .isEmpty()
            || !context.getWorld()
                .spawnEntityInWorld(storm))
            return false;
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.hailstorm", 1, 1);
    }
}
