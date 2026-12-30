package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.DetonateStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official block-only flame ray and distance-falloff blast damage. */
public final class DetonateBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.detonate";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    @SuppressWarnings("unchecked")
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        DetonateStats stats = DetonateStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        double radius = stats.getBlastRadius();
        double damageX = hit.blockX + 0.5;
        double damageY = hit.blockY + 0.5;
        double damageZ = hit.blockZ + 0.5;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            damageX - radius,
            damageY - radius,
            damageZ - radius,
            damageX + radius,
            damageY + radius,
            damageZ + radius);
        List<EntityLivingBase> targets = context.getWorld()
            .getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = radius * radius;
        for (EntityLivingBase target : targets) {
            if (!isWithinRadius(target, damageX, damageY, damageZ, radiusSquared)) {
                continue;
            }
            float damage = stats.damageAtDistance(target.getDistance(damageX, damageY, damageZ));
            damageTarget(context, target, damage);
        }

        UralteZauberNetwork
            .sendSpellAreaEffect(SpellIds.DETONATE, context.getWorld(), damageX, damageY, damageZ, radius);
        return true;
    }

    /** It bursts on any block it strikes. */
    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return null;
    }

    static boolean damageTarget(SpellCastContext context, EntityLivingBase target, float damage) {
        if (damage <= 0 || SpellDamage.isImmune(SpellDamageType.BLAST, target)) {
            return false;
        }
        if (target == context.getCaster()) {
            return target.attackEntityFrom(
                SpellDamage.directSource(SpellIds.DETONATE, context.requireCaster(), SpellDamageType.BLAST),
                damage);
        }
        return SpellDamage.attackDirect(SpellIds.DETONATE, context.getOwner(), target, damage, SpellDamageType.BLAST);
    }

    static boolean isWithinRadius(EntityLivingBase target, double x, double y, double z, double radiusSquared) {
        return target.getDistanceSq(x, y, z) <= radiusSquared;
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.DETONATE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = 0.7F + 0.14F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 4, pitch);
    }
}
