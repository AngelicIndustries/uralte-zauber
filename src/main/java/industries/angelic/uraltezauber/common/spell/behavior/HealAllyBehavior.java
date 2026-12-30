package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Exact Wizardry 1.12 Heal Ally ray, including its full-health success quirk. */
public final class HealAllyBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.heal_ally";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return false;
        }

        // Official behavior treats every living hit as successful, even when
        // full health means no healing, particles, or sound are produced.
        if (canHeal(living)) {
            float health = (float) context.getProfile()
                .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
            industries.angelic.uraltezauber.common.spell.SpellHealing.heal(living, health);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.HEAL_ALLY, living, context);

            float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
            context.getWorld()
                .playSoundAtEntity(living, CAST_SOUND, 0.7F, pitch);
        }
        return true;
    }

    /** Any living creature that is hurt, friend or foe; one unhurt would take the cast for nothing. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) return NOT_A_TARGET;
        return canHeal(living) ? null : "message.uraltezauber.cast.target_unhurt";
    }

    private static boolean canHeal(EntityLivingBase living) {
        return living.getHealth() < living.getMaxHealth() && living.getHealth() > 0;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected boolean supportsNpcCast() {
        return false;
    }
}
