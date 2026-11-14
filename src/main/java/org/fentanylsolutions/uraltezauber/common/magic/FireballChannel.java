package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/**
 * Fireball, an apprentice spell: power, then reach. Its weakest form, which a tap casts until it is tuned, deals 5
 * damage over 20 blocks for 16 mana, more than a novice can channel at once. Each step of power adds a point of
 * damage, and each costs more than the last: damage grows with the log of the mana poured in,
 * {@code 5 + 10 ln(mana / 16)}, so there is no cap, only ever less for each mana more: about 27 for an expert's 150,
 * 34 for 300. Each step of reach adds 10 blocks for 2 mana.
 */
public final class FireballChannel extends ChannelProfile {

    public static final int POWER = 0, REACH = 1;
    static final int POWER_STEPS = 46, REACH_STEPS = 5;
    private static final double BASE_DAMAGE = 5, BASE_RANGE = 20, WEAKEST_MANA = 16, DAMAGE_PER_E = 10;
    private static final double RANGE_PER_STEP = 10, MANA_PER_REACH_STEP = 2;
    /** Power steps at which the crystal shows the shape as fully tuned. */
    private static final double TUNED_POWER = 20;

    FireballChannel() {
        super(0.02, 0.4, 0.3, 0.3, new Stat("damage", POWER_STEPS, 0) {

            @Override
            public String value(int step) {
                return number(damage(step));
            }
        }, new Stat("reach", REACH_STEPS, 0) {

            @Override
            public String value(int step) {
                return number(range(step));
            }
        });
    }

    /** How big a fireball dealing {@code damage} looks: today's at 5, twice that at 15. */
    public static double sizeFor(double damage) {
        return Math.max(0.5, Math.min(3, 1 + (damage - BASE_DAMAGE) / 10));
    }

    static double damage(int power) {
        return BASE_DAMAGE + power;
    }

    /** Mana that buys a fireball's damage at this power step. */
    static double powerMana(int power) {
        return WEAKEST_MANA * Math.exp((damage(power) - BASE_DAMAGE) / DAMAGE_PER_E);
    }

    static double range(int reach) {
        return BASE_RANGE + RANGE_PER_STEP * reach;
    }

    @Override
    public double baseCost(int[] steps) {
        return powerMana(steps[POWER]) + MANA_PER_REACH_STEP * steps[REACH];
    }

    @Override
    public double shaping(int[] steps) {
        return Math.min(1, Math.max(steps[POWER] / TUNED_POWER, share(steps, REACH)));
    }

    @Override
    public SpellModifiers modifiers(int[] steps) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, damage(steps[POWER]) / BASE_DAMAGE)
            .multiply(BuiltInSpellModifiers.RANGE, range(steps[REACH]) / BASE_RANGE)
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
        caster.setFire(3);
        caster.attackEntityFrom(DamageSource.inFire, (float) (damage(steps[POWER]) * 0.3));
    }
}
