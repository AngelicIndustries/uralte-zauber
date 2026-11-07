package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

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
        if (living.getHealth() < living.getMaxHealth() && living.getHealth() > 0) {
            float health = (float) context.getProfile()
                .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
            org.fentanylsolutions.uraltezauber.common.spell.SpellHealing.heal(living, health);
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.HEAL_ALLY, living);

            float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
            context.getWorld()
                .playSoundAtEntity(living, CAST_SOUND, 0.7F, pitch);
        }
        return true;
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
