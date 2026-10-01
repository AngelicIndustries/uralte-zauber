package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellLightningBolt;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Ring of natural strikes, each with secondary and tertiary protected lightning chains. */
public final class ThunderstormBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.hasCaster() && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase caster = context.getCaster();
        if (caster == null || !context.getWorld()
            .canBlockSeeTheSky(
                MathHelper.floor_double(caster.posX),
                MathHelper.floor_double(caster.posY),
                MathHelper.floor_double(caster.posZ)))
            return false;
        var properties = context.getProfile()
            .getDefinition()
            .getBaseProperties();
        double radius = properties.require(BuiltInSpellProperties.EFFECT_RADIUS), blast = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.BLAST_RADIUS);
        double secondaryRange = properties.require(BuiltInSpellProperties.SECONDARY_RANGE),
            tertiaryRange = properties.require(BuiltInSpellProperties.TERTIARY_RANGE);
        int count = properties.require(BuiltInSpellProperties.LIGHTNING_BOLTS),
            secondaryCount = properties.require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS),
            tertiaryCount = properties.require(BuiltInSpellProperties.TERTIARY_MAX_TARGETS);
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.SECONDARY_DAMAGE, BuiltInSpellModifiers.POTENCY);
        double tertiaryDamage = context.getProfile()
            .scale(BuiltInSpellProperties.TERTIARY_DAMAGE, BuiltInSpellModifiers.POTENCY);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (radius <= 0 || radius > 32
            || radius * (0.5 + blast * 0.5) > 64
            || count > 32
            || secondaryCount > 32
            || tertiaryCount > 16
            || secondaryRange > 64
            || tertiaryRange > 64
            || damage > Float.MAX_VALUE
            || tertiaryDamage > Float.MAX_VALUE
            || potency > Float.MAX_VALUE / 5) return false;
        for (int i = 0; i < count; i++) {
            double r = radius * 0.5 + context.getWorld().rand.nextDouble() * radius * 0.5 * blast;
            double angle = context.getWorld().rand.nextDouble() * Math.PI * 2;
            double x = caster.posX + Math.cos(angle) * r, z = caster.posZ + Math.sin(angle) * r;
            Integer y = floor(
                context,
                MathHelper.floor_double(x),
                MathHelper.floor_double(caster.boundingBox.minY),
                MathHelper.floor_double(z),
                (int) radius);
            if (y == null) continue;
            context.getWorld()
                .addWeatherEffect(
                    EntitySpellLightningBolt
                        .create(context.getWorld(), context.getOwner(), x, y, z, (float) (5 * potency)));
            List<EntityLivingBase> secondaries = targets(
                context,
                x,
                y + 1,
                z,
                secondaryRange,
                Collections.singleton(caster),
                secondaryCount);
            Set<EntityLivingBase> excluded = new HashSet<>(secondaries);
            excluded.add(caster);
            Vec3 strike = Vec3.createVectorHelper(x, y, z);
            for (EntityLivingBase target : secondaries) {
                shock(context, strike, target, damage);
                for (EntityLivingBase third : targets(
                    context,
                    target.posX,
                    target.posY + target.height / 2,
                    target.posZ,
                    tertiaryRange,
                    excluded,
                    tertiaryCount)) {
                    shock(
                        context,
                        Vec3.createVectorHelper(target.posX, target.posY + target.height / 2, target.posZ),
                        third,
                        tertiaryDamage);
                }
            }
        }
        return true;
    }

    private static Integer floor(SpellCastContext context, int x, int y, int z, int range) {
        for (int offset = 0; offset <= range; offset++) for (int side = 0; side < (offset == 0 ? 1 : 2); side++) {
            int candidate = y + (side == 0 ? -offset : offset);
            if (candidate < 1 || candidate >= context.getWorld()
                .getHeight()
                || !context.getWorld()
                    .blockExists(x, candidate, z))
                continue;
            if (context.getWorld()
                .getBlock(x, candidate - 1, z)
                .getMaterial()
                .blocksMovement()
                && !context.getWorld()
                    .getBlock(x, candidate, z)
                    .getMaterial()
                    .blocksMovement())
                return candidate;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static List<EntityLivingBase> targets(SpellCastContext context, double x, double y, double z, double range,
        Set<EntityLivingBase> excluded, int count) {
        List<EntityLivingBase> candidates = context.getWorld()
            .getEntitiesWithinAABB(
                EntityLivingBase.class,
                AxisAlignedBB.getBoundingBox(x - range, y - range, z - range, x + range, y + range, z + range));
        return ChainLightningBehavior.selectTargets(
            candidates,
            x,
            y,
            z,
            range,
            excluded,
            t -> SpellDamage.canAffect(context.getOwner(), t),
            count);
    }

    private static void shock(SpellCastContext context, Vec3 origin, EntityLivingBase target, double damage) {
        SpellDamage
            .attackDirect(SpellIds.THUNDERSTORM, context.getOwner(), target, (float) damage, SpellDamageType.SHOCK);
        Vec3 end = Vec3.createVectorHelper(target.posX, target.posY + target.height / 2, target.posZ),
            offset = origin.subtract(end);
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.CHAIN_LIGHTNING,
            new SpellRayTrace(origin, offset.normalize(), new MovingObjectPosition(target, end), offset.lengthVector()),
            context.getWorld().provider.dimensionId);
        context.getWorld()
            .playSoundAtEntity(
                target,
                "uraltezauber:spell.thunderstorm",
                1,
                1.7F + 0.2F * (context.getWorld().rand.nextFloat() - 0.5F));
    }
}
