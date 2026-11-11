package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/** Draws on a mage's reserve, and makes their body pay for what it could not cover. */
public final class MagicChanneling {

    /** Strain the body cannot bear: no armour or potion softens it. */
    public static final DamageSource STRAIN = new DamageSource("uraltezauber.strain").setDamageBypassesArmor()
        .setDamageIsAbsolute();

    /**
     * A cast always goes off. Whatever its draw needs beyond the reserve or throughput is paid in stamina at a steep
     * rate, and whatever stamina cannot pay, in health.
     */
    public static MagicDraw.Result cast(EntityPlayer player, SpellElement element, double baseCost, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, baseCost);
        double unpaid = stats.take(draw, label, true);
        if (!draw.covers()) unpaid += stats.drainStamina(draw.shortfall() * MagicConfig.overdrawStaminaPerMana);
        hurt(player, unpaid);
        return draw;
    }

    /** Keeps a sustained spell up for another while. Upkeep never overdraws: returns false, taking nothing. */
    public static boolean upkeep(EntityPlayer player, SpellElement element, double baseCost, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, baseCost);
        if (!draw.covers()) return false;
        hurt(player, stats.take(draw, label, false));
        return true;
    }

    /**
     * Meets a blow of {@code force} with the mage's magic. Returns the share of it they covered: 1 when they stopped
     * it. Short of that, the barrier gives way, and the shortfall jolts their stamina, then their health.
     */
    public static double absorb(EntityPlayer player, SpellElement element, double force, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, force);
        double unpaid = stats.take(draw, label, true);
        if (!draw.covers()) unpaid += stats.drainStamina(draw.shortfall() * MagicConfig.shatterStaminaPerMana);
        hurt(player, unpaid);
        return draw.need() <= 0 ? 1 : draw.covered() / draw.need();
    }

    /** Further strain on top of a draw, such as a surge. */
    public static void strain(EntityPlayer player, double stamina) {
        hurt(
            player,
            MagicStats.getOrCreate(player)
                .drainStamina(stamina));
    }

    private static void hurt(EntityPlayer player, double unpaidStamina) {
        if (unpaidStamina <= 0 || player.isDead) return;
        // Strain comes on top of whatever else hit this tick, so a blow's immunity frames must not swallow it.
        int immunity = player.hurtResistantTime;
        player.hurtResistantTime = 0;
        player.attackEntityFrom(STRAIN, (float) (unpaidStamina / MagicConfig.staminaPerHealth));
        player.hurtResistantTime = Math.max(immunity, player.hurtResistantTime);
    }

    private MagicChanneling() {}
}
