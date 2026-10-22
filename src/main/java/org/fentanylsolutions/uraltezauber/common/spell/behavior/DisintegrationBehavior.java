package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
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
            disintegrate(context.getOwner(), target, context.getProfile(), 1);
        }
        return true;
    }

    static boolean applyHit(SpellCastContext context, EntityLivingBase target) {
        if (!SpellDamage.canAffect(context.getOwner(), target) || SpellDamage.isImmune(SpellDamageType.FIRE, target))
            return false;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Float.isFinite(damage) || damage < 0) return false;
        int burn = burnSeconds(context.getProfile());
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

    private static int burnSeconds(ResolvedSpellProfile profile) {
        return Math.min(
            3600,
            profile.scale(BuiltInSpellProperties.BURN_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR));
    }

    /** Shared spell/ring death effect: retain the real mob and normal death/loot processing. */
    public static void disintegrate(OwnerIdentity owner, EntityLivingBase target, ResolvedSpellProfile profile,
        int copies) {
        if (target.worldObj.isRemote || target.getHealth() > 0 || copies <= 0) return;
        target.extinguish();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.DISINTEGRATION, target);
        var world = target.worldObj;
        var properties = profile.getDefinition()
            .getBaseProperties();
        int count = Math.min(128, properties.require(BuiltInSpellProperties.EMBER_COUNT)) * Math.min(2, copies);
        int lifetime = Math.min(71970, properties.require(BuiltInSpellProperties.EMBER_LIFETIME));
        if (lifetime <= 0) return;
        for (int i = 0; i < count; i++) {
            double x = (world.rand.nextDouble() - .5) * target.width, y = world.rand.nextDouble() * target.height,
                z = (world.rand.nextDouble() - .5) * target.width;
            var ember = new EntityEmber(world);
            ember.configure(
                owner,
                target.posX + x,
                target.boundingBox.minY + y,
                target.posZ + z,
                lifetime + world.rand.nextInt(30),
                burnSeconds(profile));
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
