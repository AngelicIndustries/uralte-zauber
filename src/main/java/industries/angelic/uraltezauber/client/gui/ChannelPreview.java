package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.input.ChannelControls;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicDraw;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.magic.TelekinesisChannel;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/** What casting the shown spell at the shown notch would take from the player now. */
final class ChannelPreview {

    final MagicStats stats;
    final ChannelProfile profile;
    final SpellDefinition definition;
    final int notch;
    final MagicDraw.Result draw;
    /**
     * The most this cast can draw: the lower of the reserve and what the outflux pushes over the cast, in its own
     * mana.
     */
    final double limit;
    /** Required and available flux, independent of how long the mana draw is spread over. */
    final double flux, conductivity;
    /** Whether each tick of the cast fits within the player's outflux for its element. */
    final boolean fits;
    /** Whether the reserve holds what the cast needs. */
    final boolean affordable;
    /** Whether the wand's conductivity lets a cast at this notch through. */
    final boolean conducted;
    /** Stamina the cast would cost. */
    final double stamina;
    final double instability;
    /**
     * For a Telekinesis aimed at someone holding something: whether disarming them is beyond the player now, though
     * the cast itself is not. Within reach, the draw is the disarm's whole price.
     */
    final boolean disarmBeyond;

    private ChannelPreview(EntityPlayer player, MagicStats stats, ChannelProfile profile, SpellDefinition definition,
        int notch, ItemStack wand) {
        this.stats = stats;
        this.profile = profile;
        this.definition = definition;
        this.notch = notch;
        SpellElement element = definition.getElement();
        int ticks = profile.formationTicks();
        MagicDraw.Result cast = stats.preview(profile, notch, element);
        // Misfires are rolled at formation, before a target can incur extra cost.
        instability = stats.castInstability(profile, element, cast, wand);
        boolean beyond = false;
        if (profile instanceof TelekinesisChannel) {
            // The disarm costs what the target's hold takes, if the player can push it at all
            TelekinesisChannel.AimedDisarm disarm = TelekinesisChannel.aimedDisarm(player, stats, notch, element, wand);
            if (disarm != null && disarm.cost() > cast.need()) {
                if (disarm.within()) cast = stats.preview(element, disarm.cost(), ticks);
                else beyond = true;
            }
        }
        draw = cast;
        disarmBeyond = beyond;
        limit = Math.min(stats.getReserve(), stats.outflux(element) * ticks);
        flux = Math.max(profile.requiredFlux(notch), draw.need() / ticks);
        conductivity = MagicChanneling.wandConductivity(wand);
        fits = stats.canChannel(profile, notch, element);
        affordable = profile.continuous() ? draw.need() / ticks <= stats.getReserve() + 1e-9 : draw.covers();
        conducted = ChanneledCasting.conducts(wand, stats, profile, notch, element);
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
            && industries.angelic.uraltezauber.common.entity.EntityForcefield.sustainedBy(minecraft.thePlayer) != null)
            return null;
        return new ChannelPreview(
            minecraft.thePlayer,
            stats,
            profile,
            definition,
            ChannelControls.notch(),
            ChannelControls.wand());
    }

    /**
     * Whether a cast now would draw any mana: anything within the player's outflux that their reserve covers, even if
     * the wand then chokes on it.
     */
    boolean draws() {
        return fits && affordable;
    }

    /** How much of the player's outflux each tick of the cast takes, from 0 to 1. */
    double load() {
        return flux / stats.outflux(definition.getElement());
    }

    /** The arc measures required flux, but its colour reflects only the actual stamina spent. */
    double staminaAt(double position) {
        return stamina * position / Math.max(1e-9, load());
    }

    /** How many times its conductivity the cast needs each tick; above 1 it chokes the wand. */
    double wandStrain() {
        return conductivity <= 0 ? Double.POSITIVE_INFINITY : flux / conductivity;
    }

    /** Whether the cast would cost more stamina than the player has, so that health pays the rest. */
    boolean hurts() {
        return stamina > stats.getStamina();
    }
}
