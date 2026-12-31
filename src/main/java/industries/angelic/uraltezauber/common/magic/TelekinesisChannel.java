package industries.angelic.uraltezauber.common.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/**
 * Telekinesis, a novice spell of Raum: its reach, as {@link MagicConfig.Telekinesis} sets it. The shortest reaches 8
 * blocks for 8 mana; each doubling of the mana adds 7 blocks, up to 32 for about 85 mana. Disarming a
 * target costs what the spell finds it needs: half a mana for each point of the target's current health, times their
 * Raum affinity, halved by full exhaustion and halved again by no composure. The cast costs the larger of that and its
 * reach; a caster who cannot push that much disarms nothing and pays nothing more. A backfire loosens the caster's own
 * grip, dropping what one of their hands holds.
 */
public final class TelekinesisChannel extends ChannelProfile {

    /** The spell data's own range, which the range modifier scales. */
    private static final double SPELL_RANGE = 8;
    /** The channelled cast going on now on this thread, which a disarm pays from; empty for other casts. */
    private static final ThreadLocal<Casting> CASTING = new ThreadLocal<>();

    TelekinesisChannel() {
        super(Property.of("reach", () -> config().baseRange, () -> config().rangePerDoubling, () -> config().maxRange));
    }

    private static MagicConfig.Telekinesis config() {
        return MagicConfig.telekinesis;
    }

    @Override
    protected double weakestMana() {
        return config().weakestMana;
    }

    @Override
    public double instability() {
        return config().instability;
    }

    @Override
    protected double[] misfireWeights() {
        return new double[] { config().fizzleWeight, config().backfireWeight, config().surgeWeight };
    }

    @Override
    public SpellModifiers modifiers(int notch) {
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.RANGE, reach(notch) / SPELL_RANGE)
            .build();
    }

    @Override
    public double reach(int notch) {
        return value(0, notch);
    }

    @Override
    public boolean cast(EntityPlayerMP caster, SpellBehavior behavior, SpellCastContext context, int notch) {
        return casting(
            caster,
            context.getProfile()
                .getDefinition()
                .getElement(),
            cost(notch),
            () -> behavior.cast(context));
    }

    /**
     * Runs {@code action} as a channelled Telekinesis by {@code caster}, which has already paid {@code paid}: a disarm
     * inside it pays what more it needs from them.
     */
    public static <T> T casting(EntityPlayerMP caster, SpellElement element, double paid, Supplier<T> action) {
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
     * Mana disarming {@code target} needs: half a mana for each point of their current health, times their Raum
     * affinity (a creature's too) and, for a mage, their resolve, times the spell cost knob.
     */
    public static double disarmCost(EntityLivingBase target) {
        double cost = config().disarmManaPerHealth * Math.max(0, target.getHealth())
            * MobMagic.affinity(target, MagicElement.RAUM)
            * MagicKnobsConfig.spellCost;
        if (target instanceof EntityPlayer player) {
            MagicStats stats = MagicStats.get(player);
            if (stats != null) cost *= resolve(stats.getStamina() / stats.getMaxStamina(), config().exhaustedResolve)
                * resolve(stats.getComposure() / stats.getMaxComposure(), config().brokenResolve);
        }
        return cost;
    }

    /** A disarm a caster aims at: whom, what it costs, and whether they could push that much now. */
    @Desugar
    public record AimedDisarm(EntityLivingBase target, double cost, boolean within) {}

    /**
     * The disarm this caster's Telekinesis at this notch would make, as they aim now, or null when they aim at no one
     * to disarm. It is within them when the cast's own cost already covers it, or when their outflux, the wand and the
     * reserve can meet it.
     */
    public static AimedDisarm aimedDisarm(EntityPlayer caster, MagicStats stats, int notch, SpellElement element,
        ItemStack wand) {
        EntityLivingBase target = aimedTarget(caster, notch);
        if (target == null) return null;
        double cost = disarmCost(target), needed = Math.max(
            cost,
            ChanneledSpells.get(SpellIds.TELEKINESIS)
                .cost(notch));
        boolean within = needed <= stats.outflux(element) * (1 + 1.0E-9)
            && needed <= MagicChanneling.wandConductivity(wand) * (1 + 1.0E-9)
            && needed <= stats.getReserve() + 1.0E-9;
        return new AimedDisarm(target, cost, within);
    }

    /** The living target this caster's Telekinesis at this notch would disarm, as they aim now, or null. */
    public static EntityLivingBase aimedTarget(EntityPlayer caster, int notch) {
        net.minecraft.util.MovingObjectPosition hit = industries.angelic.uraltezauber.common.casting.RayCasting
            .traceView(
                caster,
                ChanneledSpells.get(SpellIds.TELEKINESIS)
                    .reach(notch),
                false,
                true,
                industries.angelic.uraltezauber.common.spell.behavior.TelekinesisBehavior.AIM_ASSIST,
                false)
            .getHit();
        if (hit == null || !(hit.entityHit instanceof EntityLivingBase target)) return null;
        return industries.angelic.uraltezauber.common.spell.behavior.TelekinesisBehavior.canDisarm(caster, target)
            ? target
            : null;
    }

    /**
     * How firmly a mage holds on with this share of their stamina or composure left: {@code atNone} at none, 1 full.
     */
    static double resolve(double share, double atNone) {
        return atNone + (1 - atNone) * Math.max(0, Math.min(1, share));
    }

    /**
     * Pays for disarming {@code target} within the channelled cast going on, returning whether it may be disarmed. A
     * cast from anything but a channelling wand always may, as it always could. Within one, the cast costs the larger
     * of
     * what it paid and the disarm's cost: when the caster's outflux, the wand or the reserve cannot meet that, nothing
     * is disarmed and nothing more is drawn.
     */
    public static boolean payToDisarm(EntityLivingBase target) {
        Casting casting = CASTING.get();
        if (casting == null) return true;
        double needed = Math.max(casting.paid, disarmCost(target)), extra = needed - casting.paid;
        if (extra <= 0) return true;
        MagicStats stats = MagicStats.getOrCreate(casting.caster);
        boolean held = needed <= stats.outflux(casting.element) * (1 + 1.0E-9)
            && needed <= MagicChanneling.wandConductivity(casting.caster.getHeldItem()) * (1 + 1.0E-9)
            && extra <= stats.getReserve() + 1.0E-9;
        if (!held) {
            // Shown, not told: the arc goes grey for a moment, as the target showed grey before the cast
            UralteZauberNetwork
                .sendCastCue(casting.caster, industries.angelic.uraltezauber.common.network.PacketCastCue.Cue.RESISTED);
            return false;
        }
        MagicChanneling.cast(casting.caster, casting.element, extra, 1, "telekinesis disarm");
        casting.paid = needed;
        return true;
    }

    @Override
    public void backfire(EntityPlayerMP caster, int notch) {
        // The caster's own grip slips: one of their hands drops what it holds
        List<CastingHand> holding = new ArrayList<>();
        for (CastingHand hand : CastingHand.values())
            if (PlayerHandCompat.getItem(caster, hand) != null) holding.add(hand);
        if (holding.isEmpty()) return;
        CastingHand hand = holding.get(
            caster.getRNG()
                .nextInt(holding.size()));
        ItemStack held = PlayerHandCompat.getItem(caster, hand);
        PlayerHandCompat.setItem(caster, hand, null);
        caster.dropPlayerItemWithRandomChoice(held, false);
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    private static final class Casting {

        final EntityPlayerMP caster;
        final SpellElement element;
        double paid;

        Casting(EntityPlayerMP caster, SpellElement element, double paid) {
            this.caster = caster;
            this.element = element;
            this.paid = paid;
        }
    }
}
