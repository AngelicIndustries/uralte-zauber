package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceLance;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official player, NPC, dispenser, and command casting for Ice Lance. */
public final class IceLanceBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.ice_lance";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;
    private static final double DISPENSER_LAUNCH_HEIGHT = 0.375;
    private static final double MAX_RANGE = 1024;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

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
        double knockback = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.KNOCKBACK_STRENGTH);
        if (range <= 0 || range > MAX_RANGE
            || !Double.isFinite(range)
            || !Double.isFinite(damage)
            || damage > Float.MAX_VALUE
            || !Double.isFinite(knockback)
            || knockback > Float.MAX_VALUE) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        EntityIceLance lance;
        if (caster == null) {
            lance = new EntityIceLance(
                context.getWorld(),
                context.getOwner(),
                (float) damage,
                duration,
                strength,
                (float) knockback);
            lance.launch(
                context.getX(),
                context.getY(),
                context.getZ(),
                context.getDirection(),
                DartBehavior.calculateLaunchVelocity(range, DISPENSER_LAUNCH_HEIGHT),
                1);
        } else {
            lance = new EntityIceLance(
                context.getWorld(),
                caster,
                (float) damage,
                duration,
                strength,
                (float) knockback);
            lance.aim(caster, DartBehavior.calculateLaunchVelocity(range, caster));
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(lance);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }
}
