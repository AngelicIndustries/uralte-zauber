package industries.angelic.uraltezauber.common.magic;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/**
 * A spell whose cast can cost more than its dial, by what it acts on: the creature it takes over, the curses it lifts,
 * the way it carries its caster. Its price is known before the cast, on either side where the spell can see what it
 * acts on: the HUD shows it, and a cast that can't meet it, or that finds nothing to act on, is refused before any
 * mana is drawn. The spell still pays the rest within the cast, through {@link CastPayment}.
 */
public interface PricedSpell {

    /** What casting {@code definition} now would take, as the caster aims and stands, cast at this notch. */
    Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch);

    /**
     * A price: the whole mana the cast needs, which the dial's cost covers when it is no more; or, for a cast that
     * would come to nothing, why, as a message key.
     */
    @Desugar
    record Price(double mana, String refusal) {

        /** Nothing beyond the dial, or nothing known of more, as on a client that can't see what it acts on. */
        public static final Price DIAL = new Price(0, null);

        public static Price of(double mana) {
            return new Price(mana, null);
        }

        public static Price refused(String refusal) {
            return new Price(0, refusal);
        }
    }

    /** The price of the channelled spell {@code spellId} for this caster now; {@link Price#DIAL} for one without. */
    static Price of(EntityPlayer caster, ResourceLocation spellId, ChannelProfile profile, int notch) {
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        SpellBehavior behavior = definition == null ? null
            : SpellCasting.behaviors()
                .get(definition.getBehaviorId());
        return behavior instanceof PricedSpell priced ? priced.price(caster, definition, profile, notch) : Price.DIAL;
    }

    /** Whether the caster can push {@code mana} for a spell of this element in one cast: outflux, wand and reserve. */
    static boolean within(MagicStats stats, SpellElement element, ItemStack wand, double mana) {
        return within(stats, element, wand, mana, mana);
    }

    /** As {@link #within(MagicStats, SpellElement, ItemStack, double)}, the reserve paying only {@code drawn} of it. */
    static boolean within(MagicStats stats, SpellElement element, ItemStack wand, double mana, double drawn) {
        return mana <= stats.outflux(element) * (1 + 1.0E-9)
            && mana <= MagicChanneling.wandConductivity(wand) * (1 + 1.0E-9)
            && drawn <= stats.getReserve() + 1.0E-9;
    }

    /** Whether more than its outflux or its wand lets through is what keeps the caster from {@code mana}. */
    static boolean beyondFlow(MagicStats stats, SpellElement element, ItemStack wand, double mana) {
        return mana > stats.outflux(element) * (1 + 1.0E-9)
            || mana > MagicChanneling.wandConductivity(wand) * (1 + 1.0E-9);
    }
}
