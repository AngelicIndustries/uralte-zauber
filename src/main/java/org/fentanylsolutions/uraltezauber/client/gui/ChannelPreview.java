package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/** What casting the shown shape would take from the player now. */
final class ChannelPreview {

    final MagicStats stats;
    final ChannelProfile profile;
    final SpellDefinition definition;
    final int[] shape;
    final MagicDraw.Result draw;
    /** The most this cast could draw before the edge: the lower of reserve and throughput, in its own mana. */
    final double limit;
    /** Stamina the cast would cost, overdraw included. */
    final double stamina;

    private ChannelPreview(MagicStats stats, ChannelProfile profile, SpellDefinition definition, int[] shape) {
        this.stats = stats;
        this.profile = profile;
        this.definition = definition;
        this.shape = shape;
        draw = stats.preview(definition.getElement(), profile.baseCost(shape));
        limit = Math.min(stats.getReserve(), stats.getThroughput() * stats.effectiveAffinity(definition.getElement()));
        stamina = draw.staminaDrain() + draw.shortfall() * MagicConfig.overdrawStaminaPerMana;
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
        return new ChannelPreview(stats, profile, definition, ChannelControls.shape());
    }

    /** How much of what can be drawn this cast uses: 1 at the edge, beyond it when it overdraws. */
    double fill() {
        if (limit <= 0) return draw.need() > 0 ? 2 : 0;
        return draw.need() / limit;
    }
}
