package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityHailstorm;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class HailstormBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        return spawn(context, entity.posX, entity.boundingBox.minY, entity.posZ);
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return hit.sideHit == 1 ? placement(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord)
            : super.refuseBlock(context, trace, hit);
    }

    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        return placement(context, entity.posX, entity.boundingBox.minY, entity.posZ);
    }

    private static String placement(SpellCastContext context, double x, double y, double z) {
        Vec3 at = AreaPlacement.rainOrigin(context, x, y, z);
        if (at.yCoord + 5 >= context.getWorld()
            .getHeight()) return "message.uraltezauber.cast.no_room";
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        return AreaPlacement.occupied(context, EntityHailstorm.class, at, radius, 5)
            ? "message.uraltezauber.cast.occupied"
            : null;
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
        Vec3 at = AreaPlacement.rainOrigin(context, x, y, z);
        EntityHailstorm storm = new EntityHailstorm(context.getWorld());
        storm.initialize(context.getOwner(), at.xCoord, at.yCoord, at.zCoord, duration, radius, damage, 0);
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
