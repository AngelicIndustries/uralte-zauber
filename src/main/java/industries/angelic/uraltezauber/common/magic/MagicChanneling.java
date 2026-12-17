package industries.angelic.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/** Draws on a mage's reserve, and makes their body pay the strain: stamina first, then health, never mana. */
public final class MagicChanneling {

    /** Strain the body cannot bear: no armour or potion softens it. */
    public static final DamageSource STRAIN = new DamageSource("uraltezauber.strain").setDamageBypassesArmor()
        .setDamageIsAbsolute();

    /**
     * A cast the reserve covers, within the outflux: it tires the body in proportion, and whatever stamina cannot pay,
     * health does. Callers make sure it can be cast; the body never supplies mana.
     */
    public static MagicDraw.Result cast(EntityPlayer player, SpellElement element, double cost, int ticks,
        String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, cost, ticks);
        hurt(player, stats.take(draw, element, label, true));
        return draw;
    }

    /**
     * One tick of a spell held and paid for as it goes, drawn like a cast: it tires the body, and pauses its recovery.
     * A tick the reserve cannot cover returns false, taking nothing.
     */
    public static boolean channel(EntityPlayer player, SpellElement element, double cost, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, cost, 1);
        if (!draw.covers()) return false;
        hurt(player, stats.take(draw, element, label, true));
        return true;
    }

    /** Keeps a sustained spell up for another while. Upkeep the reserve cannot cover returns false, taking nothing. */
    public static boolean upkeep(EntityPlayer player, SpellElement element, double cost, int ticks, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.preview(element, cost, ticks);
        if (!draw.covers()) return false;
        hurt(player, stats.take(draw, element, label, false));
        return true;
    }

    /**
     * Meets a blow of {@code force} with the mage's magic, in the one tick it lands. Returns the share of it they
     * covered: 1 when they stopped it. Short of that, beyond their outflux or their reserve, the barrier gives way,
     * and the shortfall jolts their stamina, then their health.
     */
    public static double absorb(EntityPlayer player, SpellElement element, double force, String label) {
        MagicStats stats = MagicStats.getOrCreate(player);
        MagicDraw.Result draw = stats.previewBlock(element, force);
        hurt(player, stats.take(draw, element, label, true));
        return draw.need() <= 0 ? 1 : draw.covered() / draw.need();
    }

    /**
     * This wand's conductivity, times its knob: the most mana a tick it lets through. A spell that needs more each tick
     * never forms, and chokes the wand.
     */
    public static double wandConductivity(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) return 0;
        WandParts parts = WandParts.read(stack);
        if (parts != null) return parts.conductivity();
        SpellTier tier = wand.getTier(stack);
        double conductivity = tier == null ? MagicConfig.noviceWandConductivity : switch (tier) {
            case NOVICE -> MagicConfig.noviceWandConductivity;
            case APPRENTICE -> MagicConfig.apprenticeWandConductivity;
            case ADVANCED -> MagicConfig.advancedWandConductivity;
            case MASTER -> MagicConfig.masterWandConductivity;
        };
        return conductivity * MagicKnobsConfig.wandConductivity;
    }

    /**
     * How many times its conductivity a cast must need before a wand combusts rather than only choking, times the
     * wand burst knob; never below the conductivity itself.
     */
    public static double wandBurstsAt() {
        return Math.max(1, MagicConfig.wandCombustsAt * MagicKnobsConfig.wandBurst);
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
        player.attackEntityFrom(
            STRAIN,
            (float) (unpaidStamina / MagicConfig.staminaPerHealth * MagicKnobsConfig.healthCost));
        player.hurtResistantTime = Math.max(immunity, player.hurtResistantTime);
    }

    private MagicChanneling() {}
}
