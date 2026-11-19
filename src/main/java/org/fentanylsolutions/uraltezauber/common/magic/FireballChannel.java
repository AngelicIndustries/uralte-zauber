package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Fireball, an apprentice spell: power, then reach, as {@link MagicConfig.Fireball} sets them. Its weakest form, which
 * an
 * untuned wand raises to its wielder's sweet spot, deals 5 damage over 20 blocks for 16 mana, more than a novice can
 * channel at once. Each step of power adds a point of damage, and each costs more than the last: damage grows with
 * the log of the mana poured in, {@code 5 + 10 ln(mana / 16)}, so there is no cap, only ever less for each mana more:
 * about 27 for an expert's 150, 34 for 300. Each step of reach adds 10 blocks for 2 mana.
 */
public final class FireballChannel extends ChannelProfile {

    public static final int POWER = 0, REACH = 1;
    /** The spell data's own damage and range, which the potency and range modifiers scale. */
    private static final double SPELL_DAMAGE = 5, SPELL_RANGE = 20;
    /** How the fireball's size follows its damage: today's at 5, twice that at 15, at most three times. */
    private static final double SIZE_DAMAGE = 5, DAMAGE_PER_SIZE = 10, MIN_SIZE = 0.5, MAX_SIZE = 3;
    /** Power steps at which the wand's crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 20;

    FireballChannel() {
        super(new Stat("damage", FireballChannel::powerSteps, () -> 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("reach", () -> MagicConfig.fireball.reachSteps + 1, () -> 0) {

            @Override
            public String value(int step) {
                return number(range(step));
            }
        });
    }

    /** How big a fireball dealing {@code damage} looks. */
    public static double sizeFor(double damage) {
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, 1 + (damage - SIZE_DAMAGE) / DAMAGE_PER_SIZE));
    }

    /** Power steps from the weakest damage to the highest, a point of damage each. */
    static int powerSteps() {
        return Math.max(1, (int) Math.floor(MagicConfig.fireball.maxDamage - MagicConfig.fireball.baseDamage) + 1);
    }

    static double damage(int power) {
        return MagicConfig.fireball.baseDamage + power;
    }

    /** Mana that buys a fireball's damage at this power step. */
    static double powerMana(int power) {
        return MagicConfig.fireball.weakestMana * Math.exp(power / MagicConfig.fireball.damagePerEFold);
    }

    static double range(int reach) {
        return MagicConfig.fireball.baseRange + MagicConfig.fireball.rangePerStep * reach;
    }

    @Override
    protected double mana(int[] steps) {
        return powerMana(steps[POWER]) + MagicConfig.fireball.manaPerReachStep * steps[REACH];
    }

    @Override
    public double shaping(int[] steps) {
        return Math.min(1, Math.max(steps[POWER] / TUNED_POWER, share(steps, REACH)));
    }

    @Override
    public double instability() {
        return MagicConfig.fireball.instability;
    }

    @Override
    protected double[] misfireWeights() {
        return new double[] { MagicConfig.fireball.fizzleWeight, MagicConfig.fireball.backfireWeight,
            MagicConfig.fireball.surgeWeight };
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
    public double previewScale(int[] steps) {
        return sizeFor(damage(steps[POWER]));
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        caster.setFire(MagicConfig.fireball.backfireFireSeconds);
        caster.attackEntityFrom(
            DamageSource.inFire,
            (float) (damage(steps[POWER]) * MagicConfig.fireball.backfireDamageShare));
    }
}
