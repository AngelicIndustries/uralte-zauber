package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityEmber;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class DisintegrationBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        if (!(entity instanceof EntityLivingBase target) || !SpellDamage.canAffect(context.getOwner(), target)
            || SpellDamage.isImmune(SpellDamageType.FIRE, target)) return true;
        boolean killed = applyHit(context, target);
        if (killed) {
            spawnEmbers(context, target);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.DISINTEGRATION, target);
        }
        return true;
    }

    static boolean applyHit(SpellCastContext context, EntityLivingBase target) {
        if (!SpellDamage.canAffect(context.getOwner(), target) || SpellDamage.isImmune(SpellDamageType.FIRE, target))
            return false;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Float.isFinite(damage) || damage < 0) return false;
        int burn = burnSeconds(context);
        if (burn > 0) target.setFire(burn);
        SpellDamage.attackDirectWithoutKnockback(
            SpellIds.DISINTEGRATION,
            context.getOwner(),
            target,
            damage,
            SpellDamageType.FIRE);
        if (target.getHealth() > 0) return false;
        target.extinguish();
        return true;
    }

    private static int burnSeconds(SpellCastContext context) {
        return Math.min(
            3600,
            context.getProfile()
                .scale(BuiltInSpellProperties.BURN_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR));
    }

    private static void spawnEmbers(SpellCastContext context, EntityLivingBase target) {
        var world = context.getWorld();
        var properties = context.getProfile()
            .getDefinition()
            .getBaseProperties();
        int count = Math.min(128, properties.require(BuiltInSpellProperties.EMBER_COUNT));
        int lifetime = Math.min(71970, properties.require(BuiltInSpellProperties.EMBER_LIFETIME));
        if (lifetime <= 0) return;
        for (int i = 0; i < count; i++) {
            double x = (world.rand.nextDouble() - .5) * target.width, y = world.rand.nextDouble() * target.height,
                z = (world.rand.nextDouble() - .5) * target.width;
            var ember = new EntityEmber(world);
            ember.configure(
                context.getOwner(),
                target.posX + x,
                target.boundingBox.minY + y,
                target.posZ + z,
                lifetime + world.rand.nextInt(30),
                burnSeconds(context));
            ember.motionX = x * .2;
            ember.motionY = y * .1;
            ember.motionZ = z * .2;
            world.spawnEntityInWorld(ember);
        }
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return true;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.DISINTEGRATION,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.disintegration", 1, 1);
    }
}
