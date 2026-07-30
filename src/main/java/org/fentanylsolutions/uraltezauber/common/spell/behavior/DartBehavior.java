package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDart;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicArrow;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class DartBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.dart";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float CAST_SOUND_PITCH = 0.4F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    private static final double GRAVITY = 0.05;
    private static final double MAX_RANGE = 1024;

    @Override
    public boolean cast(SpellCastContext context) {
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int strength = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        if (range <= 0 || range > MAX_RANGE || damage > Float.MAX_VALUE) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        EntityDart dart = new EntityDart(context.getWorld(), caster, (float) damage, duration, strength);
        dart.aim(caster, calculateLaunchVelocity(range, caster));
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(dart);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            context.getWorld()
                .playSoundAtEntity(caster, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range, EntityLivingBase caster) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        double launchHeight = caster.getEyeHeight() - EntityMagicArrow.LAUNCH_Y_OFFSET;
        return (float) (range / Math.sqrt(2 * launchHeight / GRAVITY));
    }
}
