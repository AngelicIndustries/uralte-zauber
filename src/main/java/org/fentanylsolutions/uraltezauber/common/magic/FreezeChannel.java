package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Freeze, a novice spell of Quell: damage, then how long its Frost lasts, as {@link MagicConfig.Freeze} sets them. Its
 * weakest form deals 3 damage and Frost II for 10 seconds over 10 blocks, for 8 mana. Damage grows as Magic Missile's
 * does, each point costing about 1.4 times the last; each step of duration adds 5 seconds for 1 mana, up to 30. A
 * backfire frosts its caster for as long.
 */
public final class FreezeChannel extends ChannelProfile {

    public static final int POWER = 0, DURATION = 1;
    /** The spell data's own damage, effect length and range; the modifiers scale the first two. */
    private static final double SPELL_DAMAGE = 3, SPELL_EFFECT_TICKS = 200, SPELL_RANGE = 10;
    /** Power steps at which the wand's crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 8;

    FreezeChannel() {
        super(new Stat("damage", FreezeChannel::powerSteps, () -> 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("duration", () -> config().frostSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return number(seconds(step));
            }

            @Override
            public net.minecraft.potion.Potion status() {
                return ModPotions.frost;
            }
        });
    }

    private static MagicConfig.Freeze config() {
        return MagicConfig.freeze;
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

    /** Seconds of Frost at this step of duration. */
    static double seconds(int step) {
        return config().baseFrostSeconds + config().frostSecondsPerStep * step;
    }

    @Override
    protected double mana(int[] steps) {
        return powerMana(steps[POWER]) + config().manaPerFrostStep * steps[DURATION];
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
            .addPotionEffect(new PotionEffect(ModPotions.frost.id, (int) Math.round(seconds(steps[DURATION]) * 20), 0));
    }
}
