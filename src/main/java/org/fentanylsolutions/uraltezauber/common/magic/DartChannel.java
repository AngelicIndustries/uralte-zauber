package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Dart, a novice spell of Wald: damage, then how long its Weakness lasts, as {@link MagicConfig.Dart} sets them. Its
 * weakest form deals 4 damage and Weakness II for 10 seconds over 15 blocks, for 8 mana. Damage grows as Magic
 * Missile's does, each point costing about 1.4 times the last; each step of duration adds 5 seconds for 1 mana, up to
 * 30. A backfire weakens its caster for as long.
 */
public final class DartChannel extends ChannelProfile {

    public static final int POWER = 0, DURATION = 1;
    /** The spell data's own damage, effect length and range; the modifiers scale the first two. */
    private static final double SPELL_DAMAGE = 4, SPELL_EFFECT_TICKS = 200, SPELL_RANGE = 15;
    /** Power steps at which the wand's crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 8;

    DartChannel() {
        super(new Stat("damage", DartChannel::powerSteps, () -> 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("duration", () -> config().weaknessSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return number(seconds(step));
            }

            @Override
            public net.minecraft.potion.Potion status() {
                return Potion.weakness;
            }
        });
    }

    private static MagicConfig.Dart config() {
        return MagicConfig.dart;
    }

    /** Damage steps from the weakest damage to the highest, a point each. */
    static int powerSteps() {
        return Math.max(1, (int) Math.floor(config().maxDamage - config().baseDamage) + 1);
    }

    static double damage(int power) {
        return config().baseDamage + power;
    }

    /** Mana that buys the damage of this step. */
    static double powerMana(int power) {
        return config().weakestMana * Math.exp(power / config().damagePerEFold);
    }

    /** Seconds of Weakness at this step of duration. */
    static double seconds(int step) {
        return config().baseWeaknessSeconds + config().weaknessSecondsPerStep * step;
    }

    @Override
    protected double mana(int[] steps) {
        return powerMana(steps[POWER]) + config().manaPerWeaknessStep * steps[DURATION];
    }

    @Override
    public double shaping(int[] steps) {
        return Math.min(1, Math.max(steps[POWER] / TUNED_POWER, share(steps, DURATION)));
    }

    @Override
    public double instability() {
        return config().instability;
    }

    @Override
    protected double[] misfireWeights() {
        return new double[] { config().fizzleWeight, config().backfireWeight, config().surgeWeight };
    }

    @Override
    public SpellModifiers modifiers(int[] steps) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, damage(steps[POWER]) / SPELL_DAMAGE)
            .multiply(BuiltInSpellModifiers.DURATION, seconds(steps[DURATION]) * 20 / SPELL_EFFECT_TICKS)
            .build();
    }

    @Override
    public double reach(int[] steps) {
        return SPELL_RANGE;
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        caster
            .addPotionEffect(new PotionEffect(Potion.weakness.id, (int) Math.round(seconds(steps[DURATION]) * 20), 0));
    }
}
