package industries.angelic.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.config.MagicConfig;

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
    /** Keep the original size at 5 damage and the original ceiling at 25. */
    private static final double BASE_DAMAGE = 5, FULL_DAMAGE = 25, MAX_SIZE = 5;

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
        if (damage <= BASE_DAMAGE) return Math.max(.5, damage / BASE_DAMAGE);
        // Front-load the growth so even the first turn of the dial changes the silhouette.
        double t = Math.min(1, (damage - BASE_DAMAGE) / (FULL_DAMAGE - BASE_DAMAGE));
        return 1 + (MAX_SIZE - 1) * t * (1 + .7 * (1 - t));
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
