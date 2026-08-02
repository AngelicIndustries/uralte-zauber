package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.entity.EntityThunderbolt;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Official 1.12 Thunderbolt launch behavior. Since the projectile has no
 * gravity, its velocity is simply configured range divided by its lifetime.
 */
public final class ThunderboltBehavior implements SpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.thunderbolt";
    private static final float CAST_SOUND_VOLUME = 0.8F;
    private static final float CAST_SOUND_PITCH = 0.9F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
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
        double damage = context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double knockback = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.KNOCKBACK_STRENGTH);
        if (damage > Float.MAX_VALUE || knockback > Float.MAX_VALUE
            || range <= 0
            || range > MAX_RANGE
            || !Double.isFinite(range)) {
            return false;
        }

        EntityLivingBase caster = context.getCaster();
        EntityThunderbolt projectile = caster == null
            ? new EntityThunderbolt(
                context.getWorld(),
                context.getOwner(),
                context.getX(),
                context.getY(),
                context.getZ(),
                (float) damage,
                (float) knockback)
            : new EntityThunderbolt(context.getWorld(), caster, (float) damage, (float) knockback);
        Vec3 look = context.getDirection();
        projectile.setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, calculateLaunchVelocity(range), 1);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(projectile);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(
                context,
                EtFuturumAssets.soundOrFallback(EtFuturumAssets.EVOKER_CAST_SPELL, FALLBACK_CAST_SOUND),
                CAST_SOUND_VOLUME,
                pitch);
        }
        return spawned;
    }

    static float calculateLaunchVelocity(double range) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        return (float) (range / EntityThunderbolt.LIFETIME);
    }
}
