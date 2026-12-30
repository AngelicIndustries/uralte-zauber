package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.ChainLightningStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official three-tier lightning chain with protected, deterministic secondary targeting. */
public final class ChainLightningBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.chain_lightning";
    private static final float AIM_ASSIST = 0.6F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return applyChain(context, target, false);
    }

    static boolean applyChain(SpellCastContext context, Entity target, boolean continuous) {
        if (!(target instanceof EntityLivingBase primary) || !SpellDamage.canAffect(context.getOwner(), primary)) {
            return false;
        }
        ChainLightningStats stats = ChainLightningStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        // A single cue for the aimed target. An immune link still carries the arc onward.
        if (!continuous && SpellDamage.isImmune(SpellDamageType.SHOCK, primary))
            SpellBehaviorEffects.resisted(context.getCaster());
        electrocute(context, primary, stats.getPrimaryDamage(), continuous);
        Set<EntityLivingBase> secondaryExclusions = secondaryExclusions(context, primary);
        List<EntityLivingBase> secondaryTargets = chainTargets(
            context,
            primary,
            stats.getSecondaryRange(),
            secondaryExclusions,
            stats.getSecondaryMaxTargets());
        Set<EntityLivingBase> tertiaryExclusions = tertiaryExclusions(secondaryExclusions, secondaryTargets);

        for (EntityLivingBase secondary : secondaryTargets) {
            electrocute(context, secondary, stats.getSecondaryDamage(), continuous);
            sendArc(context, primary, secondary);
            List<EntityLivingBase> tertiaryTargets = chainTargets(
                context,
                secondary,
                stats.getTertiaryRange(),
                tertiaryExclusions,
                stats.getTertiaryMaxTargets());
            for (EntityLivingBase tertiary : tertiaryTargets) {
                electrocute(context, tertiary, stats.getTertiaryDamage(), continuous);
                sendArc(context, secondary, tertiary);
            }
        }
        return true;
    }

    /** Never struck again further down the chain: the primary and the caster. */
    private static Set<EntityLivingBase> secondaryExclusions(SpellCastContext context, EntityLivingBase primary) {
        Set<EntityLivingBase> exclusions = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        exclusions.add(primary);
        if (context.getOwner()
            .getEntity() instanceof EntityLivingBase ownerEntity) {
            exclusions.add(ownerEntity);
        }
        return exclusions;
    }

    private static Set<EntityLivingBase> tertiaryExclusions(Set<EntityLivingBase> secondaryExclusions,
        List<EntityLivingBase> secondaryTargets) {
        Set<EntityLivingBase> exclusions = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        exclusions.addAll(secondaryExclusions);
        exclusions.addAll(secondaryTargets);
        return exclusions;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected float aimAssist() {
        return AIM_ASSIST;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CHAIN_LIGHTNING,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = 1.7F + 0.2F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
    }

    private static List<EntityLivingBase> chainTargets(SpellCastContext context, EntityLivingBase source, double range,
        Set<EntityLivingBase> excluded, int maximumTargets) {
        double x = source.posX;
        double y = source.posY + source.height / 2;
        double z = source.posZ;
        AxisAlignedBB area = AxisAlignedBB
            .getBoundingBox(x - range, y - range, z - range, x + range, y + range, z + range);
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> candidates = context.getWorld()
            .getEntitiesWithinAABB(EntityLivingBase.class, area);
        return selectTargets(
            candidates,
            x,
            y,
            z,
            range,
            excluded,
            target -> SpellDamage.canAffect(context.getOwner(), target),
            maximumTargets);
    }

    static List<EntityLivingBase> selectTargets(Iterable<? extends EntityLivingBase> candidates, double x, double y,
        double z, double range, Set<EntityLivingBase> excluded, Predicate<EntityLivingBase> valid, int maximumTargets) {
        if (!Double.isFinite(range) || range < 0 || maximumTargets < 0) {
            throw new IllegalArgumentException("Chain selection bounds must be non-negative and finite");
        }
        List<EntityLivingBase> selected = new ArrayList<>();
        double rangeSquared = range * range;
        for (EntityLivingBase candidate : candidates) {
            if (candidate == null || candidate.isDead
                || candidate.deathTime > 0
                || excluded.contains(candidate)
                || candidate.getDistanceSq(x, y, z) > rangeSquared
                || !valid.test(candidate)) {
                continue;
            }
            selected.add(candidate);
        }
        selected.sort(
            Comparator.comparingDouble((EntityLivingBase target) -> target.getDistanceSq(x, y, z))
                .thenComparingInt(Entity::getEntityId));
        return selected.size() <= maximumTargets ? selected : new ArrayList<>(selected.subList(0, maximumTargets));
    }

    static boolean electrocute(SpellCastContext context, EntityLivingBase target, double damage) {
        return electrocute(context, target, damage, false);
    }

    private static boolean electrocute(SpellCastContext context, EntityLivingBase target, double damage,
        boolean continuous) {
        if (SpellDamage.isImmune(SpellDamageType.SHOCK, target)) return false;
        var id = context.getProfile()
            .getDefinition()
            .getId();
        return continuous
            ? SpellDamage
                .attackDirectWithoutKnockback(id, context.getOwner(), target, (float) damage, SpellDamageType.SHOCK)
            : SpellDamage.attackDirect(id, context.getOwner(), target, (float) damage, SpellDamageType.SHOCK);
    }

    private static void sendArc(SpellCastContext context, EntityLivingBase source, EntityLivingBase target) {
        Vec3 origin = Vec3.createVectorHelper(source.posX, source.posY + source.height / 2, source.posZ);
        Vec3 end = Vec3.createVectorHelper(target.posX, target.posY + target.height / 2, target.posZ);
        // 1.7 Vec3#subtract is reversed: argument minus receiver.
        Vec3 offset = origin.subtract(end);
        double distance = offset.lengthVector();
        Vec3 direction = distance < 1.0E-6 ? Vec3.createVectorHelper(0, 1, 0) : offset.normalize();
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CHAIN_LIGHTNING,
            new SpellRayTrace(origin, direction, new MovingObjectPosition(target, end), distance),
            context.getWorld().provider.dimensionId);
    }
}
