package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicMissile;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MagicMissileBehavior implements SpellBehavior {

    private static final String CAST_SOUND = "uraltezauber:spell.magic_missile";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;

    @Override
    public boolean cast(SpellCastContext context) {
        double resolvedDamage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double resolvedRange = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (resolvedDamage > Float.MAX_VALUE || resolvedRange <= 0) {
            return false;
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(
                new EntityMagicMissile(context.getWorld(), context.getCaster(), (float) resolvedDamage, resolvedRange));
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            context.getWorld()
                .playSoundAtEntity(context.getCaster(), CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }
}
