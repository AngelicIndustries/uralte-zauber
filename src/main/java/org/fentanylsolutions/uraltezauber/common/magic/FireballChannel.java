package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;

/**
 * Fireball: power, then reach. Power costs about three times as much as reach. The tap default is today's fireball:
 * 5 damage, 20 blocks, 10 mana.
 */
public final class FireballChannel extends ChannelProfile {

    public static final int POWER = 0, REACH = 1;
    static final int POWER_STEPS = 11, REACH_STEPS = 6, DEFAULT_REACH = 1;
    private static final double BASE_DAMAGE = 5, BASE_RANGE = 20;
    private static final net.minecraft.util.ResourceLocation TEXTURE = new net.minecraft.util.ResourceLocation(
        "uraltezauber",
        "textures/entity/magic_fireball.png");

    FireballChannel() {
        super(0.04, 0.4, 0.3, 0.3, new Stat("damage", POWER_STEPS, 0) {

            @Override
            public String value(int step) {
                return number(damage((double) step / (POWER_STEPS - 1)));
            }
        }, new Stat("reach", REACH_STEPS, DEFAULT_REACH) {

            @Override
            public String value(int step) {
                return number(range((double) step / (REACH_STEPS - 1)));
            }
        });
    }

    /** How big a fireball dealing {@code damage} looks: today's at 5, twice that at 15. */
    public static double sizeFor(double damage) {
        return Math.max(0.5, Math.min(3, 1 + (damage - BASE_DAMAGE) / 10));
    }

    static double damage(double power) {
        return BASE_DAMAGE + 10 * power;
    }

    static double range(double reach) {
        return 10 + 50 * reach;
    }

    private static double defaultReach() {
        return (double) DEFAULT_REACH / (REACH_STEPS - 1);
    }

    @Override
    public double baseCost(int[] steps) {
        return 10 * (1 + 4 * share(steps, POWER) + 1.5 * (share(steps, REACH) - defaultReach()));
    }

    @Override
    public SpellModifiers modifiers(int[] steps) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.POTENCY, damage(share(steps, POWER)) / BASE_DAMAGE)
            .multiply(BuiltInSpellModifiers.RANGE, range(share(steps, REACH)) / BASE_RANGE)
            .build();
    }

    @Override
    public double reach(int[] steps) {
        return range(share(steps, REACH));
    }

    @Override
    public net.minecraft.util.ResourceLocation previewTexture() {
        return TEXTURE;
    }

    @Override
    public double previewScale(int[] steps) {
        return sizeFor(damage(share(steps, POWER)));
    }

    @Override
    public void backfire(EntityPlayerMP caster, int[] steps) {
        caster.setFire(3);
        caster.attackEntityFrom(DamageSource.inFire, (float) (damage(share(steps, POWER)) * 0.3));
    }
}
