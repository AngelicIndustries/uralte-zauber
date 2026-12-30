package industries.angelic.uraltezauber.common.magic;

import java.util.Locale;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.event.SpellCastEvent;
import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.network.PacketCastCue;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.Possession;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.behavior.BlinkBehavior;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.wand.WandProgression;
import industries.angelic.uraltezauber.config.MagicConfig;

/**
 * Casting channelled spells from a wand. The client charges them; the server is told the notch and what to do with it,
 * and casts from the caster's reserve. Any spell can be bound to any wand. A spell beyond its caster or their reserve
 * draws nothing; one
 * beyond the wand chokes it, spending the mana for nothing, and pushed far beyond, the wand combusts. Wand mana, tier
 * and modifiers play no other part.
 */
public final class ChanneledCasting {

    /** How far ahead of the caster's eyes, and how far below them, a held wand's end is taken to be. */
    private static final double TIP_REACH = 0.8, TIP_DROP = 0.25;

    public enum Action {
        /** Only remember the notch on the wand, as each turn of the dial does. */
        REMEMBER,
        /** Turn the wand's dial for the spell back to its weakest form. */
        RESET,
        /** A tap: casts at the wand's notch. */
        TAP,
        /** Cast from charge mode: casts at the notch. */
        LAUNCH
    }

    /** Carries out a request for the channelled spell selected on the wand in {@code hand}. */
    public static SpellCastResult request(EntityPlayerMP caster, CastingHand hand, ResourceLocation spellId, int notch,
        Action action) {
        ItemStack stack = hand == null ? null : PlayerHandCompat.getItem(caster, hand);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) return SpellCastResult.INVALID_CASTING_ITEM;
        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0 || !spellId.equals(WandData.getSelectedSpell(stack, slotCount)))
            return SpellCastResult.INVALID_CASTING_ITEM;
        ChannelProfile profile = ChanneledSpells.get(spellId);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (profile == null || definition == null) return SpellCastResult.UNKNOWN_SPELL;
        int shape = profile.firstEquivalent(notch);
        // Each wand keeps its own dial for each spell, as each turn of it leaves it
        if (action == Action.REMEMBER || action == Action.RESET) {
            if (action == Action.REMEMBER) WandShapes.remember(stack, spellId, shape);
            else WandShapes.clear(stack, spellId);
            syncInventory(caster);
            return SpellCastResult.SUCCESS;
        }

        if (!caster.isEntityAlive() || FrozenEntityState.isFrozen(caster)
            || caster.openContainer != caster.inventoryContainer
            || Possession.active(caster)) return SpellCastResult.CANCELED;
        if (!SpellCastSource.WAND.isEnabledFor(definition)) return SpellCastResult.SOURCE_DISABLED;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        if (behavior == null) return SpellCastResult.UNREGISTERED_BEHAVIOR;
        if (!behavior.supportsCast(origin(caster), SpellCastSource.WAND)) return SpellCastResult.UNSUPPORTED_ORIGIN;
        // Undoing what the spell made costs nothing: a conjured sword, a spectral door
        if (caster.isSneaking() && behavior instanceof SneakCastUndoes undoing) {
            SpellCastContext undo = new SpellCastContext(
                origin(caster),
                ResolvedSpellProfile.resolve(definition, profile.modifiers(shape)),
                SpellCastSource.WAND);
            if (PlayerHandCompat.withHand(caster, hand, () -> undoing.undo(undo))) {
                caster.swingItem();
                syncInventory(caster);
                return SpellCastResult.SUCCESS;
            }
            if (!undoing.castsWhenNothingIsUndone()) return SpellCastResult.FAILED;
        }
        // Sneaking lets a sustained spell that is up go rather than cast anew; what it placed in the world goes when
        // the caster looks at it, with any spell selected
        if (caster.isSneaking() && profile.sustained()) {
            SustainedCasts.Dispel dispel = SustainedCasts.dispel(caster, spellId);
            if (dispel == SustainedCasts.Dispel.DONE) {
                caster.swingItem();
                return SpellCastResult.SUCCESS;
            }
            if (dispel == SustainedCasts.Dispel.PLACED) return SpellCastResult.CANCELED;
        }
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        if (!caster.capabilities.isCreativeMode && WandData.getCooldown(stack, slotCount, selectedSlot) > 0)
            return SpellCastResult.ON_COOLDOWN;
        // A bad target never loads the wand, even if the selected setting would overload it.
        PricedSpell.Price price = PlayerHandCompat
            .withHand(caster, hand, () -> PricedSpell.of(caster, spellId, profile, shape));
        if (price.refusal() != null) {
            UralteZauberNetwork.sendStatusMessage(caster, price.refusal());
            return SpellCastResult.FAILED;
        }
        MagicStats stats = MagicStats.getOrCreate(caster);
        // Outflux is a hard limit: nothing needing more mana a tick than it lets out is cast
        if (!stats.canChannel(profile, shape, definition.getElement())) return SpellCastResult.INSUFFICIENT_OUTFLUX;
        // Mana only ever comes from the reserve: stamina and health pay the strain, never the mana itself
        if (!stats.preview(profile, shape, definition.getElement())
            .covers()) return SpellCastResult.INSUFFICIENT_RESERVE;
        // So is the wand's conductivity, but pushing past it is punished: the mana is lost on the wand
        if (!conducts(stack, stats, profile, shape, definition.getElement())) {
            overload(caster, hand, stack, definition, profile, shape);
            return SpellCastResult.CONDUCTIVITY_EXCEEDED;
        }
        if (price.mana() > profile.cost(shape)
            && !PricedSpell.within(stats, definition.getElement(), stack, price.mana()))
            return PricedSpell.beyondFlow(stats, definition.getElement(), stack, price.mana())
                ? SpellCastResult.INSUFFICIENT_OUTFLUX
                : SpellCastResult.INSUFFICIENT_RESERVE;
        return cast(caster, stack, hand, wand, definition, behavior, profile, shape);
    }

    /**
     * Check the channel's flux and one tick of mana, then roll for a misfire once. A misfire spends a second's
     * mana. A normal hold pays only as its effect runs, starting with the first tick.
     */
    public static SpellCastResult beginHold(EntityPlayerMP caster, CastingHand hand, ItemStack stack,
        SpellDefinition definition, ChannelProfile profile, int requested) {
        int notch = profile.firstEquivalent(requested);
        if (!caster.isEntityAlive() || FrozenEntityState.isFrozen(caster)
            || caster.openContainer != caster.inventoryContainer
            || Possession.active(caster)) return SpellCastResult.CANCELED;
        if (!SpellCastSource.WAND.isEnabledFor(definition)) return SpellCastResult.SOURCE_DISABLED;
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(definition.getBehaviorId());
        if (behavior == null) return SpellCastResult.UNREGISTERED_BEHAVIOR;
        if (!behavior.supportsCast(origin(caster), SpellCastSource.WAND)) return SpellCastResult.UNSUPPORTED_ORIGIN;
        if (behavior instanceof PricedSpell priced) {
            PricedSpell.Price price = PlayerHandCompat
                .withHand(caster, hand, () -> priced.price(caster, definition, profile, notch));
            if (price.refusal() != null) {
                UralteZauberNetwork.sendStatusMessage(caster, price.refusal());
                return SpellCastResult.FAILED;
            }
        }
        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        if (!stats.canChannel(profile, notch, element)) return SpellCastResult.INSUFFICIENT_OUTFLUX;
        if (!stats.preview(element, profile.cost(notch) / profile.formationTicks(), 1)
            .covers()) return SpellCastResult.INSUFFICIENT_RESERVE;
        if (!conducts(stack, stats, profile, notch, element)) {
            overload(caster, hand, stack, definition, profile, notch);
            return SpellCastResult.CONDUCTIVITY_EXCEEDED;
        }
        double chance = stats.castInstability(profile, element, stats.preview(profile, notch, element), stack);
        ChannelProfile.Misfire misfire = caster.getRNG()
            .nextDouble() < chance ? profile.misfire(
                caster.getRNG()
                    .nextDouble())
                : null;
        if (misfire == null) return SpellCastResult.SUCCESS;
        String label = definition.getId()
            .getResourcePath() + " (misfire)";
        MagicDraw.Result draw = MagicChanneling
            .cast(caster, element, profile.cost(notch), profile.formationTicks(), label);
        stats.syncNow();
        if (misfire == ChannelProfile.Misfire.SURGE) {
            UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.misfire.surge");
            MagicChanneling.strain(caster, draw.staminaDrain() * (MagicConfig.surgeStaminaMultiplier - 1));
            return SpellCastResult.SUCCESS;
        }
        fizzle(caster);
        if (misfire == ChannelProfile.Misfire.FIZZLE) UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.FIZZLE);
        else {
            UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.misfire.backfire");
            profile.backfire(caster, notch);
        }
        syncInventory(caster);
        return SpellCastResult.CANCELED;
    }

    /**
     * One tick of a held spell: its share of a second's mana, from the reserve, within the outflux. Returns the cue for
     * why it stops, or null while it goes on.
     */
    public static PacketCastCue.Cue holdTick(EntityPlayerMP caster, SpellDefinition definition, ChannelProfile profile,
        int notch) {
        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        if (!stats.canChannel(profile, notch, element)) return PacketCastCue.Cue.OUTFLUX;
        if (!MagicChanneling.channel(
            caster,
            element,
            profile.cost(notch) / profile.formationTicks(),
            definition.getId()
                .getResourcePath()))
            return PacketCastCue.Cue.RESERVE;
        return null;
    }

    /** Tells the caster why a held spell could not begin, as a cast's failure is told. */
    public static void reportHold(EntityPlayerMP caster, SpellCastResult result) {
        if (!result.shouldNotifyPlayer()) return;
        if (result == SpellCastResult.INSUFFICIENT_OUTFLUX)
            UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.OUTFLUX);
        else if (result == SpellCastResult.INSUFFICIENT_RESERVE)
            UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.RESERVE);
        else UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.cast." + result.getSerializedName());
    }

    /** Whether the wand meets this setting's flux requirement. */
    public static boolean conducts(ItemStack wand, MagicStats stats, ChannelProfile profile, int notch,
        SpellElement element) {
        return stats.flowOf(profile, notch, element) <= MagicChanneling.wandConductivity(wand) * (1 + 1.0E-9);
    }

    /** As {@link #request}, telling the caster why it failed. */
    public static void requestAndReport(EntityPlayerMP caster, CastingHand hand, ResourceLocation spellId, int notch,
        Action action) {
        int told = UralteZauberNetwork.told();
        SpellCastResult result = request(caster, hand, spellId, notch, action);
        if (!result.shouldNotifyPlayer()) return;
        // What the mage lacks shows on their HUD, flashing, not in words
        if (result == SpellCastResult.INSUFFICIENT_OUTFLUX)
            UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.OUTFLUX);
        else if (result == SpellCastResult.INSUFFICIENT_RESERVE)
            UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.RESERVE);
        // A spell that has told its caster why it came to nothing is not told so again in the generic words
        else if (result != SpellCastResult.FAILED || UralteZauberNetwork.told() == told)
            UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.cast." + result.getSerializedName());
    }

    private static SpellCastResult cast(EntityPlayerMP caster, ItemStack stack, CastingHand hand, WandItem wand,
        SpellDefinition definition, SpellBehavior behavior, ChannelProfile profile, int notch) {
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            definition,
            caster,
            profile.modifiers(notch));
        if (MinecraftForge.EVENT_BUS.post(pre)) return SpellCastResult.CANCELED;
        ResolvedSpellProfile resolved = pre.getProfile();

        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        SpellCastContext context = new SpellCastContext(origin(caster), resolved, SpellCastSource.WAND, notch);
        double ward = behavior instanceof BlinkBehavior ? BlinkBehavior.wardCost(context, caster) : 0;
        if (ward > 0) {
            if (!Double.isFinite(ward)) return SpellCastResult.FAILED;
            if (stats.channelDays() <= 0) {
                UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.cast.blink_ward");
                return SpellCastResult.CANCELED;
            }
            if (ward > stats.outflux(element) * (1 + 1.0E-9)
                || ward > MagicChanneling.wandConductivity(stack) * (1 + 1.0E-9))
                return SpellCastResult.INSUFFICIENT_OUTFLUX;
            if (ward > stats.getReserve() + 1.0E-9) return SpellCastResult.INSUFFICIENT_RESERVE;
        }
        double cost = Math.max(profile.cost(notch), ward);
        double chance = stats.castInstability(profile, element, stats.preview(profile, notch, element), stack);
        double roll = caster.getRNG()
            .nextDouble();
        ChannelProfile.Misfire misfire = roll < chance ? profile.misfire(
            caster.getRNG()
                .nextDouble())
            : null;
        stats.noteRoll(
            String.format(
                Locale.ROOT,
                "%s %.3f < %.3f: %s",
                definition.getId()
                    .getResourcePath(),
                roll,
                chance,
                misfire == null ? "stable"
                    : misfire.name()
                        .toLowerCase(Locale.ROOT)));

        MagicDraw.Result draw = MagicChanneling.cast(
            caster,
            element,
            cost,
            profile.formationTicks(),
            definition.getId()
                .getResourcePath());
        // No cooldown: stamina is what limits how often a mage casts
        stats.syncNow();
        if (misfire == ChannelProfile.Misfire.FIZZLE || misfire == ChannelProfile.Misfire.BACKFIRE) {
            fizzle(caster);
            if (misfire == ChannelProfile.Misfire.FIZZLE)
                UralteZauberNetwork.sendCastCue(caster, PacketCastCue.Cue.FIZZLE);
            else UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.misfire.backfire");
            if (misfire == ChannelProfile.Misfire.BACKFIRE) profile.backfire(caster, notch);
            syncInventory(caster);
            return SpellCastResult.SUCCESS;
        }
        if (misfire == ChannelProfile.Misfire.SURGE) {
            UralteZauberNetwork.sendStatusMessage(caster, "message.uraltezauber.misfire.surge");
            MagicChanneling.strain(caster, draw.staminaDrain() * (MagicConfig.surgeStaminaMultiplier - 1));
        }
        if (!caster.isEntityAlive()) return SpellCastResult.SUCCESS;

        boolean succeeded = PlayerHandCompat.withHand(
            caster,
            hand,
            () -> behavior instanceof BlinkBehavior ? BlinkBehavior.castPlayer(context, cost)
                : profile.cast(caster, behavior, context, notch));
        caster.swingItem();
        if (!succeeded) {
            syncInventory(caster);
            return SpellCastResult.FAILED;
        }
        MinecraftForge.EVENT_BUS
            .post(new SpellCastEvent.Post(SpellCastSource.WAND, definition, caster, resolved.getModifiers()));
        WandProgression.awardSuccessfulCast(caster, stack, wand, resolved);
        SpellDiscovery.discover(caster, definition.getId(), SpellDiscoverEvent.Source.CASTING);
        UralteZauberNetwork.syncPlayerData(caster);
        syncInventory(caster);
        return SpellCastResult.SUCCESS;
    }

    /**
     * The mage pushes more through the wand than it conducts: the spell never forms, the mana is drawn and lost, the
     * wand smokes and chokes, and pushed far enough past its conductivity, it combusts, burning away and setting the
     * mage alight.
     */
    private static void overload(EntityPlayerMP caster, CastingHand hand, ItemStack stack, SpellDefinition definition,
        ChannelProfile profile, int notch) {
        MagicStats stats = MagicStats.getOrCreate(caster);
        SpellElement element = definition.getElement();
        double over = stats.flowOf(profile, notch, element) / Math.max(1.0E-9, MagicChanneling.wandConductivity(stack));
        MagicChanneling.cast(
            caster,
            element,
            profile.cost(notch),
            profile.formationTicks(),
            definition.getId()
                .getResourcePath() + " (wand overload)");
        stats.noteRoll(String.format(Locale.ROOT, "wand overloaded x%.2f", over));
        stats.syncNow();
        if (over > MagicChanneling.wandBurstsAt()) combust(caster, hand, stack);
        else wandHiss(caster, wandTip(caster));
        caster.swingItem();
        syncInventory(caster);
    }

    /** Smoke and sound only. The caller handles the cost of a cast or failed binding. */
    public static void wandHiss(EntityPlayerMP caster, net.minecraft.util.Vec3 tip) {
        double x = tip.xCoord, y = tip.yCoord, z = tip.zCoord;
        if (caster.worldObj instanceof WorldServer world)
            world.func_147487_a("largesmoke", x, y, z, 12, 0.15, 0.15, 0.15, 0.03);
        caster.worldObj.playSoundEffect(x, y, z, "random.fizz", 0.9F, 0.6F);
    }

    private static void combust(EntityPlayerMP caster, CastingHand hand, ItemStack stack) {
        net.minecraft.util.Vec3 tip = wandTip(caster);
        double x = tip.xCoord, y = tip.yCoord, z = tip.zCoord;
        if (caster.worldObj instanceof WorldServer world) {
            world.func_147487_a("largesmoke", x, y, z, 24, 0.15, 0.15, 0.15, 0.03);
            world.func_147487_a("flame", x, y, z, 30, 0.25, 0.25, 0.25, 0.06);
            world.func_147487_a("lava", x, y, z, 6, 0.1, 0.1, 0.1, 0);
            world.func_147487_a(
                "iconcrack_" + net.minecraft.item.Item.getIdFromItem(stack.getItem()),
                x,
                y,
                z,
                16,
                0.1,
                0.1,
                0.1,
                0.08);
        }
        caster.worldObj.playSoundEffect(x, y, z, "mob.ghast.fireball", 0.8F, 0.9F);
        caster.worldObj.playSoundEffect(x, y, z, "fire.ignite", 1, 0.8F);
        caster.worldObj.playSoundEffect(x, y, z, "random.break", 0.9F, 0.8F);
        caster.setFire(MagicConfig.wandCombustionFireSeconds);
        PlayerHandCompat.setItem(caster, hand, null);
    }

    private static void syncInventory(EntityPlayerMP caster) {
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    /** About where a held wand's end is: ahead of the caster's eyes and a little below, where they can see it. */
    public static net.minecraft.util.Vec3 wandTip(EntityPlayerMP caster) {
        net.minecraft.util.Vec3 look = caster.getLookVec();
        return net.minecraft.util.Vec3.createVectorHelper(
            caster.posX + look.xCoord * TIP_REACH,
            caster.posY + caster.getEyeHeight() - TIP_DROP + look.yCoord * TIP_REACH,
            caster.posZ + look.zCoord * TIP_REACH);
    }

    /** Smoke from the wand's end, in front of the caster where they can see it, and a fizz. */
    private static void fizzle(EntityPlayerMP caster) {
        net.minecraft.util.Vec3 tip = wandTip(caster);
        double x = tip.xCoord, y = tip.yCoord, z = tip.zCoord;
        caster.worldObj.playSoundEffect(x, y, z, "random.fizz", 0.9F, 1.2F);
        if (caster.worldObj instanceof WorldServer world)
            world.func_147487_a("largesmoke", x, y, z, 14, 0.15, 0.15, 0.15, 0.02);
    }

    private static SpellCastOrigin origin(EntityPlayerMP caster) {
        return SpellCastOrigin.entity(caster, SpellOwnership.resolve(caster));
    }

    private ChanneledCasting() {}
}
