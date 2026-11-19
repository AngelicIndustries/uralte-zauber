package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Magic Missile, a novice spell of Lys: damage, then reach, as {@link MagicConfig.MagicMissile} sets them. Its weakest
 * form deals 3 damage over 18 blocks for 8 mana, within a new player's outflux. Each step of damage adds a point and
 * costs about 1.4 times the last, {@code 3 + 3 ln(mana / 8)}: 5 for 16 mana, as much as the weakest Fireball, and 13
 * for 300, so it stays a starter. Each step of reach adds 6 blocks for 1 mana.
 */
public final class MagicMissileChannel extends ChannelProfile {

    public static final int POWER = 0, REACH = 1;
    /** The spell data's own damage and range, which the potency and range modifiers scale. */
    private static final double SPELL_DAMAGE = 3, SPELL_RANGE = 18;
    /** Power steps at which the wand's crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 8;

    MagicMissileChannel() {
        super(new Stat("damage", MagicMissileChannel::powerSteps, () -> 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("reach", () -> config().reachSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return number(range(step));
            }
        });
    }

    private static MagicConfig.MagicMissile config() {
        return MagicConfig.magicMissile;
    }

    /** Damage steps from the weakest damage to the highest, a point each. */
    static int powerSteps() {
        return Math.max(1, (int) Math.floor(config().maxDamage - config().baseDamage) + 1);
    }

    static double damage(int power) {
        return config().baseDamage + power;
    }

    /** Mana that buys a missile's damage at this step. */
    static double powerMana(int power) {
        return config().weakestMana * Math.exp(power / config().damagePerEFold);
    }

    static double range(int reach) {
        return config().baseRange + config().rangePerStep * reach;
    }

    @Override
    protected double mana(int[] steps) {
        return powerMana(steps[POWER]) + config().manaPerReachStep * steps[REACH];
    }

    @Override
    public double shaping(int[] steps) {
        return Math.min(1, Math.max(steps[POWER] / TUNED_POWER, share(steps, REACH)));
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
            .multiply(BuiltInSpellModifiers.RANGE, range(steps[REACH]) / SPELL_RANGE)
            .build();
    }

    @Override
    public double reach(int[] steps) {
        return range(steps[REACH]);
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        caster.attackEntityFrom(DamageSource.magic, (float) (damage(steps[POWER]) * config().backfireDamageShare));
    }
}
