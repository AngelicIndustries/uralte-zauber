package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBubble;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official Bubble ray and rising-captive construct. */
public final class BubbleBehavior extends RaySpellBehavior {

    private static final String SHOOT_SOUND = UralteZauber.MODID + ":spell.bubble.shoot";
    private static final String SPLASH_SOUND = UralteZauber.MODID + ":spell.bubble.splash";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float SPLASH_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.1F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return true;
        }
        if (hasActiveBubble(living)) {
            return false;
        }
        if (!SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime <= 0) {
            return false;
        }

        // The official spell deliberately deals a token point first so mobs
        // attribute the hostile action to the caster.
        SpellDamage.attackDirect(SpellIds.BUBBLE, context.getOwner(), living, 1, SpellDamageType.MAGIC);

        EntityBubble bubble = new EntityBubble(context.getWorld(), context.getOwner(), lifetime, living);
        bubble.setPosition(living.posX, living.posY, living.posZ);
        if (context.getWorld()
            .spawnEntityInWorld(bubble)) {
            living.mountEntity(bubble);
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        MovingObjectPosition hit = trace.getHit();
        return hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.ENTITY
            || !hasActiveBubble(hit.entityHit);
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.BUBBLE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float shootPitch = randomPitch(context);
        float splashPitch = randomPitch(context);
        SpellBehaviorEffects.playSound(context, SHOOT_SOUND, CAST_SOUND_VOLUME, shootPitch);
        SpellBehaviorEffects.playSound(context, SPLASH_SOUND, SPLASH_SOUND_VOLUME, splashPitch);
    }

    private static float randomPitch(SpellCastContext context) {
        return CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
    }

    static boolean hasActiveBubble(Entity entity) {
        return entity != null && entity.ridingEntity instanceof EntityBubble bubble && !bubble.isDead;
    }
}
