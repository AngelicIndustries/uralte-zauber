package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class HealBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.heal";
    private static final float CAST_SOUND_VOLUME = 0.7F;
    private static final float CAST_SOUND_PITCH = 1.2F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase caster = context.getCaster();
        if (caster.getHealth() <= 0 || caster.getHealth() >= caster.getMaxHealth()) {
            return false;
        }

        float health = (float) context.getProfile()
            .scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY);
        caster.heal(health);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.HEAL, caster);

        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        context.getWorld()
            .playSoundAtEntity(caster, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        return true;
    }
}
