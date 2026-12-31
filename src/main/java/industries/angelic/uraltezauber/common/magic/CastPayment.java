package industries.angelic.uraltezauber.common.magic;

import java.util.function.Supplier;

import net.minecraft.entity.player.EntityPlayerMP;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.network.PacketCastCue;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;

/**
 * What a channelled cast costs beyond its dial, found as the spell goes: the strength of a creature it takes over, the
 * curses it lifts, the way it carries its caster. The cast has paid for its dial; the spell asks here for the whole it
 * needs, and the caster pays the rest if their outflux, their wand and their reserve can meet it. A {@link PricedSpell}
 * has had its price checked before the cast, so that this refuses only what changed in between.
 */
public final class CastPayment {

    private static final ThreadLocal<Casting> CASTING = new ThreadLocal<>();

    private static final class Casting {

        private final EntityPlayerMP caster;
        private final SpellElement element;
        private double paid;

        private Casting(EntityPlayerMP caster, SpellElement element, double paid) {
            this.caster = caster;
            this.element = element;
            this.paid = paid;
        }
    }

    /** Runs {@code action} as a channelled cast by {@code caster} that has already paid {@code paid}. */
    public static <T> T during(EntityPlayerMP caster, SpellElement element, double paid, Supplier<T> action) {
        Casting previous = CASTING.get();
        CASTING.set(new Casting(caster, element, paid));
        try {
            return action.get();
        } finally {
            if (previous == null) CASTING.remove();
            else CASTING.set(previous);
        }
    }

    /**
     * Brings what the cast going on has paid up to {@code total}, returning whether it may go ahead. A cast from
     * anything but a channelling wand always may, as it always could. One whose caster can't push the whole pays
     * nothing more, is shown what fell short, as a refused cast is, and goes no further.
     */
    public static boolean atLeast(double total, String label) {
        Casting casting = CASTING.get();
        if (casting == null) return true;
        double extra = total - casting.paid;
        if (extra <= 0) return true;
        MagicStats stats = MagicStats.getOrCreate(casting.caster);
        if (!PricedSpell.within(stats, casting.element, casting.caster.getHeldItem(), total, extra)) {
            UralteZauberNetwork.sendCastCue(
                casting.caster,
                PricedSpell.beyondFlow(stats, casting.element, casting.caster.getHeldItem(), total)
                    ? PacketCastCue.Cue.OUTFLUX
                    : PacketCastCue.Cue.RESERVE);
            return false;
        }
        MagicChanneling.cast(casting.caster, casting.element, extra, 1, label);
        casting.paid = total;
        return true;
    }

    /** What the cast going on has paid so far, or 0 outside one. */
    public static double paid() {
        Casting casting = CASTING.get();
        return casting == null ? 0 : casting.paid;
    }

    private CastPayment() {}
}
