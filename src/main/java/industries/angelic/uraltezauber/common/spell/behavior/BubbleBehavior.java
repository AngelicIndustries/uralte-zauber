package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.entity.EntityBubble;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official Bubble ray and rising-captive construct. */
public final class BubbleBehavior extends RaySpellBehavior {

    private static final String SHOOT_SOUND = UralteZauber.MODID + ":spell.bubble.shoot";
    private static final String SPLASH_SOUND = UralteZauber.MODID + ":spell.bubble.splash";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float SPLASH_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.1F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    /** Refusal for a creature a bubble or an Entrapment orb already holds. */
    static final String ALREADY_CAPTIVE = "message.uraltezauber.cast.already_captive";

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

    /** A creature already held in a bubble or an orb can't be caught again: refused. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return target instanceof EntityLivingBase && hasActiveBubble(target) ? ALREADY_CAPTIVE
            : super.refuseEntity(context, trace, target);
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
