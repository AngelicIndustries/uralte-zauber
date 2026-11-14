package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledCasting;
import org.fentanylsolutions.uraltezauber.common.magic.MagicChanneling;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

/** What casting the shown shape would take from the player now. */
final class ChannelPreview {

    final MagicStats stats;
    final ChannelProfile profile;
    final SpellDefinition definition;
    final int[] shape;
    final MagicDraw.Result draw;
    /**
     * The most this cast can draw before it overdraws: the lower of the reserve and what the outflow channels over the
     * cast, in its own mana.
     */
    final double limit;
    /** The most the wand lets this cast draw, in the same mana. */
    final double wandLimit;
    /** Whether the player can channel even the weakest form of the spell. */
    final boolean formable;
    /** Whether the reserve holds what the cast needs. */
    final boolean affordable;
    /** Whether the wand lets this shape through. */
    final boolean carried;
    /** Stamina the cast would cost, overdraw included. */
    final double stamina;

    private ChannelPreview(MagicStats stats, ChannelProfile profile, SpellDefinition definition, int[] shape,
        ItemStack wand) {
        this.stats = stats;
        this.profile = profile;
        this.definition = definition;
        this.shape = shape;
        SpellElement element = definition.getElement();
        draw = stats.preview(profile, shape, element);
        int ticks = profile.formationTicks();
        limit = Math.min(stats.getReserve(), stats.outflow(element) * ticks);
        wandLimit = MagicChanneling.wandOutflow(wand) * ticks;
        formable = stats.canForm(profile, element);
        affordable = draw.covers();
        carried = ChanneledCasting.carries(wand, stats, profile, shape, element);
        stamina = draw.staminaDrain();
    }

    /** The preview of the shown channelled spell, or {@code null} when none is shown. */
    static ChannelPreview current() {
        if (!ChannelControls.displayed()) return null;
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        ChannelProfile profile = ChannelControls.profile();
        SpellDefinition definition = SpellDataManager.current()
            .get(ChannelControls.spell());
        if (stats == null || profile == null || definition == null) return null;
        // With a field up, a tap only lets it go and costs nothing; charging still shows what a new one would cost
        if (profile.sustained() && !ChannelControls.charging()
            && org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield.sustainedBy(minecraft.thePlayer)
                != null)
            return null;
        return new ChannelPreview(stats, profile, definition, ChannelControls.shape(), ChannelControls.wand());
    }

    /**
     * Whether a cast now would draw any mana: anything the player can form and their reserve covers, even if the wand
     * then chokes on it.
     */
    boolean draws() {
        return formable && affordable;
    }

    /** How hard the cast pushes the player's outflow: 1 at the sweet spot, more when it overdraws. */
    double load() {
        return draw.load();
    }

    /** Stamina a cast of the same spell at this load would cost the player now. */
    double staminaAt(double load) {
        return stats.staminaFor(load, profile.formationTicks());
    }

    /** How many times what the wand carries the cast needs each tick; above 1 it chokes the wand. */
    double wandStrain() {
        return wandLimit <= 0 ? Double.POSITIVE_INFINITY : draw.need() / wandLimit;
    }

    /** Whether the cast would cost more stamina than the player has, so that health pays the rest. */
    boolean hurts() {
        return stamina > stats.getStamina();
    }
}
