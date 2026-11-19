package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Thunderbolt, a novice spell of Eldorn: damage, then knockback, as {@link MagicConfig.Thunderbolt} sets them. Its
 * weakest form deals 3 damage with knockback 0.2 for 12 mana: its old cost times 1.6, held to a novice wand's 12.
 * Damage grows as Magic Missile's does, each point costing about 1.4 times the last; each step of knockback adds 0.2
 * for 1 mana, up to 1.0. A backfire shocks its caster.
 */
public final class ThunderboltChannel extends ChannelProfile {

    public static final int POWER = 0, KNOCKBACK = 1;
    /** The spell data's own damage, knockback and range; the modifiers scale the first two. */
    private static final double SPELL_DAMAGE = 3, SPELL_KNOCKBACK = 0.2, SPELL_RANGE = 12;
    /** Power steps at which the wand's crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 8;

    ThunderboltChannel() {
        super(new Stat("damage", ThunderboltChannel::powerSteps, () -> 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("knockback", () -> config().knockbackSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return number(knockback(step));
            }
        });
    }

    private static MagicConfig.Thunderbolt config() {
        return MagicConfig.thunderbolt;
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

    static double knockback(int step) {
        return config().baseKnockback + config().knockbackPerStep * step;
    }

    @Override
    protected double mana(int[] steps) {
        return powerMana(steps[POWER]) + config().manaPerKnockbackStep * steps[KNOCKBACK];
    }

    @Override
    public double shaping(int[] steps) {
        return Math.min(1, Math.max(steps[POWER] / TUNED_POWER, share(steps, KNOCKBACK)));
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
            .multiply(BuiltInSpellModifiers.KNOCKBACK, knockback(steps[KNOCKBACK]) / SPELL_KNOCKBACK)
            .build();
    }

    @Override
    public double reach(int[] steps) {
        return SPELL_RANGE;
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        // The bolt shocks its caster
        caster.attackEntityFrom(DamageSource.magic, (float) (damage(steps[POWER]) * config().backfireDamageShare));
    }
}
