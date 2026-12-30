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
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.entity.EntityBubble;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official Advanced Necromancy ray which traps a target in a damaging dark orb. */
public final class EntrapmentBehavior extends RaySpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.entrapment";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 0.85F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.3F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return true;
        }
        if (BubbleBehavior.hasActiveBubble(living)) {
            return false;
        }
        if (!SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime <= 0) {
            return false;
        }
        int damageInterval = context.getProfile()
            .base(BuiltInSpellProperties.DAMAGE_INTERVAL);
        float damageMultiplier = (float) context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);

        // As in the original spell, this token hit makes hostile mobs attribute
        // the attack to the caster before the construct starts dealing damage.
        SpellDamage.attackDirect(SpellIds.ENTRAPMENT, context.getOwner(), living, 1, SpellDamageType.MAGIC);

        EntityBubble bubble = new EntityBubble(
            context.getWorld(),
            context.getOwner(),
            lifetime,
            living,
            damageInterval,
            damageMultiplier);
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
        return target instanceof EntityLivingBase && BubbleBehavior.hasActiveBubble(target)
            ? BubbleBehavior.ALREADY_CAPTIVE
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
            || !BubbleBehavior.hasActiveBubble(hit.entityHit);
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.ENTRAPMENT,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.EVOKER_PREPARE_ATTACK, FALLBACK_CAST_SOUND),
            CAST_SOUND_VOLUME,
            pitch);
    }
}
