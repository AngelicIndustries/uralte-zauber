package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/** Draws on a mage's reserve, and makes their body pay the strain: stamina first, then health, never mana. */
public final class MagicChanneling {

    /** Strain the body cannot bear: no armour or potion softens it. */
    public static final DamageSource STRAIN = new DamageSource("uraltezauber.strain").setDamageBypassesArmor()
        .setDamageIsAbsolute();

    /**
     * A cast the reserve covers. Pushed past the outflow, it tires the body steeply and without end, and whatever
     * stamina cannot pay, health does. Callers make sure the reserve covers it; the body never supplies mana.
     */
    public static MagicDraw.Result cast(EntityPlayer player, SpellElement element, double baseCost, int ticks,
        String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, baseCost, ticks);
        hurt(player, stats.take(draw, label, true));
        return draw;
    }

    /** Keeps a sustained spell up for another while. Upkeep never overdraws: returns false, taking nothing. */
    public static boolean upkeep(EntityPlayer player, SpellElement element, double baseCost, int ticks, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, baseCost, ticks);
        if (!draw.covers()) return false;
        hurt(player, stats.take(draw, label, false));
        return true;
    }

    /**
     * Meets a blow of {@code force} with the mage's magic, in the one tick it lands. Returns the share of it they
     * covered: 1 when they stopped it. Short of that, beyond their outflow or their reserve, the barrier gives way,
     * and the shortfall jolts their stamina, then their health.
     */
    public static double absorb(EntityPlayer player, SpellElement element, double force, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.previewBlock(element, force);
        hurt(player, stats.take(draw, label, true));
        return draw.need() <= 0 ? 1 : draw.covered() / draw.need();
    }

    /** The most mana a tick this wand lets through; a cast that needs more each tick cannot be cast with it. */
    public static double wandOutflow(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) return 0;
        SpellTier tier = wand.getTier(stack);
        if (tier == null) return MagicConfig.noviceWandOutflow;
        return switch (tier) {
            case NOVICE -> MagicConfig.noviceWandOutflow;
            case APPRENTICE -> MagicConfig.apprenticeWandOutflow;
            case ADVANCED -> MagicConfig.advancedWandOutflow;
            case MASTER -> MagicConfig.masterWandOutflow;
        };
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
