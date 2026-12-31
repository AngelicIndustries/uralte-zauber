package industries.angelic.uraltezauber.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.input.ChannelControls;
import industries.angelic.uraltezauber.client.render.DispelPreview;
import industries.angelic.uraltezauber.common.casting.HungerCasting;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicDraw;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.TelekinesisChannel;
import industries.angelic.uraltezauber.common.spell.Possession;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/** What casting the shown spell at the shown notch would take from the player now. */
final class ChannelPreview {

    final MagicStats stats;
    final ChannelProfile profile;
    final SpellDefinition definition;
    final int notch;
    final MagicDraw.Result draw;
    /**
     * The most this cast can draw: limited by both the available payment and the outflux.
     */
    final double limit;
    /** Required and available flux, independent of how long the mana draw is spread over. */
    final double flux, conductivity;
    /** Whether each tick of the cast fits within the player's outflux for its element. */
    final boolean fits;
    /** Whether the reserve or a Demonic Seal can cover the cast. */
    final boolean affordable;
    /** A Demonic Seal pays the whole cost, leaving the reserve untouched. */
    final boolean hunger;
    /** Whether the wand's conductivity lets a cast at this notch through. */
    final boolean conducted;
    /** Stamina the cast would cost. */
    final double stamina;
    final double instability;
    /**
     * For a spell that costs by what it acts on, a Telekinesis aimed at someone holding something or a creature to take
     * over: whether that price is beyond the player now, though the dial itself is not. Within reach, the draw is the
     * whole price.
     */
    final boolean targetBeyond;
    private final boolean refused;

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
        PricedSpell.Price price = PricedSpell.of(player, definition.getId(), profile, notch);
        boolean rejected = price.refusal() != null;
        if (profile instanceof TelekinesisChannel) {
            // The disarm costs what the target's hold takes, if the player can push it at all
            TelekinesisChannel.AimedDisarm disarm = TelekinesisChannel.aimedDisarm(player, stats, notch, element, wand);
            if (disarm != null && disarm.cost() > cast.need()) {
                if (disarm.within()) cast = stats.preview(element, disarm.cost(), ticks);
                else beyond = true;
            }
        } else if (!rejected && price.mana() > cast.need()) {
            cast = stats.preview(element, price.mana(), ticks);
            rejected = !PricedSpell.within(stats, element, wand, price.mana());
        }
        refused = rejected;
        draw = cast;
        targetBeyond = beyond;
        int food = HungerCasting.budget(player, profile);
        limit = Math.min(Math.max(stats.getReserve(), food), stats.outflux(element) * ticks);
        flux = Math.max(profile.requiredFlux(notch), draw.need() / ticks);
        conductivity = MagicChanneling.wandConductivity(wand);
        fits = stats.canChannel(profile, notch, element);
        hunger = !draw.covers() && draw.need() <= food;
        affordable = profile.continuous() ? draw.need() / ticks <= stats.getReserve() + 1e-9 : draw.covers() || hunger;
        conducted = ChanneledCasting.conducts(wand, stats, profile, notch, element);
        stamina = draw.staminaDrain();
    }

    /** The preview of the shown channelled spell, or {@code null} when none is shown. */
    static ChannelPreview current() {
        if (!ChannelControls.displayed() || DispelPreview.dispelling()) return null;
        Minecraft minecraft = Minecraft.getMinecraft();
        MagicStats stats = minecraft.thePlayer == null ? null : MagicStats.get(minecraft.thePlayer);
        ChannelProfile profile = ChannelControls.profile();
        SpellDefinition definition = SpellDataManager.current()
            .get(ChannelControls.spell());
        if (stats == null || profile == null || definition == null) return null;
        // Steering a creature, the player has no spell at the ready
        if (Possession.active(minecraft.thePlayer)) return null;
        return new ChannelPreview(
            minecraft.thePlayer,
            stats,
            profile,
            definition,
            ChannelControls.notch(),
            ChannelControls.wand());
    }

    /** Whether this cast would spend resources, even if the wand then chokes on it. */
    boolean draws() {
        return !refused && fits && affordable;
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
