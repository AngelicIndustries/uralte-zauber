package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/**
 * Fireball, an apprentice spell: its damage and its reach, as {@link MagicConfig.Fireball} sets them. Its weakest form
 * deals 5 damage over 20 blocks for 16 mana, more than a novice can push at once. Damage grows with the log of the mana
 * poured in, 7 for each doubling, ever less for each mana more: about 27 for an expert's 150, 34 for 300. Reach grows
 * 14 blocks a doubling, to 60.
 */
public final class FireballChannel extends ChannelProfile {

    public static final int DAMAGE = 0, REACH = 1;
    /** The spell data's own damage and range, which the potency and range modifiers scale. */
    private static final double SPELL_DAMAGE = 5, SPELL_RANGE = 20;
    /** How the fireball's size follows its damage: today's at 5, twice that at 15, at most three times. */
    private static final double SIZE_DAMAGE = 5, DAMAGE_PER_SIZE = 10, MIN_SIZE = 0.5, MAX_SIZE = 3;

    FireballChannel() {
        super(
            Property
                .of("damage", () -> config().baseDamage, () -> config().damagePerDoubling, () -> config().maxDamage),
            Property.of("reach", () -> config().baseRange, () -> config().rangePerDoubling, () -> config().maxRange));
    }

    private static MagicConfig.Fireball config() {
        return MagicConfig.fireball;
    }

    /** How big a fireball dealing {@code damage} looks. */
    public static double sizeFor(double damage) {
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, 1 + (damage - SIZE_DAMAGE) / DAMAGE_PER_SIZE));
    }

    private double damage(int notch) {
        return value(DAMAGE, notch);
    }

    private double range(int notch) {
        return value(REACH, notch);
    }

    @Override
    protected double weakestMana() {
        return config().weakestMana;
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
    public SpellModifiers modifiers(int notch) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, damage(notch) / SPELL_DAMAGE)
            .multiply(BuiltInSpellModifiers.RANGE, range(notch) / SPELL_RANGE)
            .build();
    }

    @Override
    public double reach(int notch) {
        return range(notch);
    }

    @Override
    public void backfire(EntityPlayerMP caster, int notch) {
        caster.setFire(config().backfireFireSeconds);
        caster.attackEntityFrom(DamageSource.inFire, (float) (damage(notch) * config().backfireDamageShare));
    }
}
