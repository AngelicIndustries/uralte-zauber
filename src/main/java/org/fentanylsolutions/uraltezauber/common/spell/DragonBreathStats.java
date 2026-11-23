package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;

/** Vanilla dragon cloud defaults, exposed in JSON and snapshotted by the projectile. */
@com.github.bsideup.jabel.Desugar
public record DragonBreathStats(int duration, int waitTicks, int reapplicationDelay, double radius, double finalRadius,
    float damage, float undeadHealing) {

    public DragonBreathStats {
        if (duration < 1 || duration > 72000
            || waitTicks < 0
            || waitTicks > 1200
            || reapplicationDelay < 1
            || reapplicationDelay > 72000
            || !Double.isFinite(radius)
            || radius <= 0
            || radius > 32
            || !Double.isFinite(finalRadius)
            || finalRadius <= 0
            || finalRadius > 32
            || !Float.isFinite(damage)
            || damage < 0
            || !Float.isFinite(undeadHealing)
            || undeadHealing < 0) throw new IllegalArgumentException("Invalid dragon breath properties");
    }

    public static DragonBreathStats defaults() {
        return new DragonBreathStats(600, 20, 20, 3, 7, 6, 4);
    }

    public static DragonBreathStats resolve(ResolvedSpellProfile profile) {
        return new DragonBreathStats(
            profile.base(BuiltInSpellProperties.DURATION),
            profile.base(BuiltInSpellProperties.WAIT_TICKS),
            profile.base(BuiltInSpellProperties.REAPPLICATION_DELAY),
            profile.base(BuiltInSpellProperties.EFFECT_RADIUS),
            profile.base(BuiltInSpellProperties.FINAL_RADIUS),
            profile.base(BuiltInSpellProperties.DAMAGE)
                .floatValue(),
            profile.base(BuiltInSpellProperties.HEALTH)
                .floatValue());
    }

    public double radiusAt(double age) {
        return radius + (finalRadius - radius) * Math.max(0, Math.min(1, (age - waitTicks) / duration));
    }

    public void write(NBTTagCompound nbt) {
        nbt.setInteger("cloudDuration", duration);
        nbt.setInteger("cloudWait", waitTicks);
        nbt.setInteger("reapplicationDelay", reapplicationDelay);
        nbt.setDouble("cloudRadius", radius);
        nbt.setDouble("cloudFinalRadius", finalRadius);
        nbt.setFloat("cloudDamage", damage);
        nbt.setFloat("cloudHealing", undeadHealing);
    }

    public static DragonBreathStats read(NBTTagCompound nbt) {
        return new DragonBreathStats(
            nbt.getInteger("cloudDuration"),
            nbt.getInteger("cloudWait"),
            nbt.getInteger("reapplicationDelay"),
            nbt.getDouble("cloudRadius"),
            nbt.getDouble("cloudFinalRadius"),
            nbt.getFloat("cloudDamage"),
            nbt.getFloat("cloudHealing"));
    }
}
