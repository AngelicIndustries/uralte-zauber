package industries.angelic.uraltezauber.common.casting;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.scroll.SpellScrollItem;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehaviorRegistry;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.event.SpellCastEvent;
import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.behavior.ContinuousRaySpellBehavior;
import industries.angelic.uraltezauber.common.spell.behavior.GreaterTelekinesisBehavior;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.wand.WandProgression;

public final class SpellCasting {

    private static final int CONTINUOUS_STATE_REFRESH_INTERVAL = 40;
    private static final int MAX_CONTINUOUS_SCROLL_TICKS = 120;
    private static final SpellBehaviorRegistry BEHAVIORS = new SpellBehaviorRegistry();
    private static final Map<UUID, WandCastSession> ACTIVE_WAND_CASTS = new HashMap<>();
    private static final Map<UUID, ContinuousScrollSession> ACTIVE_CONTINUOUS_SCROLL_CASTS = new HashMap<>();

    public static SpellBehaviorRegistry behaviors() {
        return BEHAVIORS;
    }

    public static SpellCastResult castCommand(EntityLivingBase caster, ResourceLocation spellId) {
        Objects.requireNonNull(caster, "caster");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        return castInternal(entityOrigin(caster), spellId, SpellCastSource.COMMAND, SpellModifiers.empty(), null, null);
    }

    /**
     * Casts a spell from an NPC or other living non-player caster.
     */
    public static SpellCastResult castNpc(EntityLivingBase caster, ResourceLocation spellId, SpellModifiers modifiers) {
        Objects.requireNonNull(caster, "caster");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        return castInternal(entityOrigin(caster), spellId, SpellCastSource.NPC, modifiers, null, null);
    }

    /**
     * Runs one tick of a continuous spell an NPC channels, as the Phoenix does its Flame Ray. Tick 0 is an ordinary
     * NPC cast; later ticks skip the cast's start events and post a tick event instead.
     */
    public static SpellCastResult castNpcTick(EntityLivingBase caster, ResourceLocation spellId,
        SpellModifiers modifiers, int castingTick) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(modifiers, "modifiers");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        if (castingTick <= 0) {
            return castInternal(
                entityOrigin(caster),
                spellId,
                SpellCastSource.NPC,
                modifiers,
                null,
                (definition, behavior) -> behavior instanceof ContinuousSpellBehavior ? null : SpellCastResult.FAILED);
        }
        if (FrozenEntityState.isFrozen(caster)
            || industries.angelic.uraltezauber.common.spell.Possession.active(caster)) {
            return SpellCastResult.CANCELED;
        }
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        if (!SpellCastSource.NPC.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }
        SpellCastOrigin origin = entityOrigin(caster);
        if (!(BEHAVIORS.get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior behavior)
            || !behavior.supportsCast(origin, SpellCastSource.NPC)) {
            return SpellCastResult.FAILED;
        }
        SpellCastEvent.Tick event = new SpellCastEvent.Tick(
            SpellCastSource.NPC,
            definition,
            origin,
            modifiers,
            castingTick);
        if (MinecraftForge.EVENT_BUS.post(event)) {
            return SpellCastResult.CANCELED;
        }
        return behavior
            .castTick(new ContinuousSpellCastContext(origin, event.getProfile(), SpellCastSource.NPC, castingTick))
                ? SpellCastResult.SUCCESS
                : SpellCastResult.FAILED;
    }

    /**
     * Casts a spell from a source which does not use a wand or scroll payment
     * lifecycle. The origin carries the authoritative owner used by protection
     * integrations.
     *
     * @throws IllegalArgumentException if the source does not match the origin,
     *                                  or attempts to bypass a held-item lifecycle
     */
    public static SpellCastResult castFromOrigin(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source, SpellModifiers modifiers) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(source, "source");
        if (source == SpellCastSource.WAND || source == SpellCastSource.SCROLL) {
            throw new IllegalArgumentException("Wand and scroll casts must use their item casting lifecycle");
        }
        if (source == SpellCastSource.NPC && !origin.hasCaster()) {
            throw new IllegalArgumentException("NPC casts require an entity origin");
        }
        if (source == SpellCastSource.DISPENSER && origin.hasCaster()) {
            throw new IllegalArgumentException("Dispenser casts require a position-based origin");
        }
        return castInternal(origin, spellId, source, modifiers, null, null);
    }

    /**
     * Convenience entry point for an explicitly owned dispenser mouth.
     */
    public static SpellCastResult castDispenser(World world, int x, int y, int z, ForgeDirection direction,
        OwnerIdentity owner, ResourceLocation spellId, SpellModifiers modifiers) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(direction, "direction");
        if (direction == ForgeDirection.UNKNOWN) {
            throw new IllegalArgumentException("Dispenser direction cannot be UNKNOWN");
        }
        if (world.isSideSolid(
            x + direction.offsetX,
            y + direction.offsetY,
            z + direction.offsetZ,
            direction.getOpposite())) {
            return SpellCastResult.FAILED;
        }
        return castFromOrigin(
            SpellCastOrigin.dispenser(world, x, y, z, direction, owner),
            spellId,
            SpellCastSource.DISPENSER,
            modifiers);
    }

    /**
     * Returns whether a registered behavior can physically execute from the
     * supplied origin. Source availability and pre-cast event cancellation are
     * intentionally left to the cast itself.
     */
    public static boolean supportsOrigin(SpellCastOrigin origin, ResourceLocation spellId) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(spellId, "spellId");
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return false;
        }
        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        return behavior != null && behavior.supportsOrigin(origin)
            && (origin.hasCaster() || !(behavior instanceof ContinuousSpellBehavior));
    }

    /**
     * Returns whether a registered behavior supports the supplied origin and
     * invocation source. Definition availability is checked separately by the
     * cast lifecycle.
     */
    public static boolean supportsCast(SpellCastOrigin origin, ResourceLocation spellId, SpellCastSource source) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return false;
        }
        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        return behavior != null && behavior.supportsCast(origin, source)
            && (origin.hasCaster() || !(behavior instanceof ContinuousSpellBehavior));
    }

    /**
     * Returns whether the spell uses a continuous behavior which explicitly
     * supports the supplied origin.
     */
    public static boolean supportsContinuousOrigin(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        SpellBehavior behavior = definition == null ? null : BEHAVIORS.get(definition.getBehaviorId());
        return behavior instanceof ContinuousSpellBehavior && behavior.supportsCast(origin, source);
    }

    public static SpellCastResult castHeldWand(EntityPlayerMP caster) {
        Objects.requireNonNull(caster, "caster");
        CastingHand hand = PlayerHandCompat.getActiveHand(caster);
        return beginHeldWandCast(caster, PlayerHandCompat.getItem(caster, hand), hand);
    }

    public static SpellCastResult castHeldScroll(EntityPlayerMP caster, ItemStack stack) {
        Objects.requireNonNull(caster, "caster");
        CastingHand hand = PlayerHandCompat.findHand(caster, stack);
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        if (stack == null || PlayerHandCompat.getItem(caster, hand) != stack
            || !(stack.getItem() instanceof SpellScrollItem scroll)) {
            return SpellCastResult.INVALID_CASTING_ITEM;
        }
        ResourceLocation spellId = scroll.getSpellId(stack);
        if (spellId == null || WandData.EMPTY_SPELL.equals(spellId)) {
            return SpellCastResult.NO_SPELL;
        }
        CastPayment payment = new CastPayment() {

            @Override
            public boolean reserve(int ignored) {
                return caster.capabilities.isCreativeMode
                    || (PlayerHandCompat.getItem(caster, hand) == stack && stack.stackSize > 0);
            }

            @Override
            public void refund() {}

            @Override
            public void commit() {
                consumeHeldScroll(caster, stack, hand);
            }
        };
        SpellCastResult result = castInternal(
            entityOrigin(caster),
            spellId,
            SpellCastSource.SCROLL,
            SpellModifiers.empty(),
            payment,
            (definition, behavior) -> behavior instanceof ContinuousSpellBehavior ? SpellCastResult.FAILED : null);
        if (result.isSuccess() || result == SpellCastResult.FORFEIT) {
            syncInventory(caster);
        }
        return result;
    }

    /**
     * Returns whether the currently selected spell uses the held-item continuous
     * casting lifecycle. Safe to call on either logical side.
     */
    public static boolean usesHeldWandLifecycle(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return false;
        }
        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0) {
            return false;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(stack, slotCount);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return false;
        }
        return BEHAVIORS.get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior
            || ResolvedSpellProfile.resolve(definition, wand.getSpellModifiers(stack))
                .getChargeUpTicks() > 0;
    }

    /** Returns the configured charge duration of the wand's selected spell. */
    public static int getHeldWandChargeUpTicks(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return 0;
        }
        int slotCount = wand.getSpellSlotCount(stack);
        if (slotCount <= 0) {
            return 0;
        }
        ResourceLocation spellId = WandData.getSelectedSpell(stack, slotCount);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        return definition == null ? 0
            : ResolvedSpellProfile.resolve(definition, wand.getSpellModifiers(stack))
                .getChargeUpTicks();
    }

    public static boolean isContinuousScrollCast(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof SpellScrollItem scroll)) {
            return false;
        }
        ResourceLocation spellId = scroll.getSpellId(stack);
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        return definition != null && BEHAVIORS.get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior;
    }

    public static boolean isContinuousSpell(ResourceLocation spellId) {
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        return definition != null && BEHAVIORS.get(definition.getBehaviorId()) instanceof ContinuousSpellBehavior;
    }

    /** Returns whether the spell uses the shared continuous ray archetype. */
    public static boolean isContinuousRaySpell(ResourceLocation spellId) {
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        // Telekinesis keeps a locked target instead of retracing every tick, but still uses the ray casting pose.
        return definition != null && (BEHAVIORS.get(definition.getBehaviorId()) instanceof ContinuousRaySpellBehavior
            || BEHAVIORS.get(definition.getBehaviorId()) instanceof GreaterTelekinesisBehavior);
    }

    /**
     * Resolves one pre-cast event, then either casts immediately or snapshots a
     * charged/continuous held-wand session for vanilla's item-use ticks.
     */
    public static SpellCastResult beginHeldWandCast(EntityPlayerMP caster, ItemStack stack) {
        return beginHeldWandCast(caster, stack, PlayerHandCompat.findHand(caster, stack));
    }

    public static SpellCastResult beginHeldWandCast(EntityPlayerMP caster, ItemStack stack, CastingHand hand) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(hand, "hand");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        if (FrozenEntityState.isFrozen(caster) || hasOpenCastingContainer(caster)
            || industries.angelic.uraltezauber.common.spell.Possession.active(caster)) {
            return SpellCastResult.CANCELED;
        }
        if (stack == null || PlayerHandCompat.getItem(caster, hand) != stack
            || !(stack.getItem() instanceof WandItem wand)) {
            return SpellCastResult.INVALID_CASTING_ITEM;
        }

        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        if (capacity <= 0 || slotCount <= 0) {
            throw new IllegalStateException("Wand capacity and spell slot count must be positive");
        }
        WandData.sanitize(stack, capacity, slotCount);
        int selectedSlot = WandData.getSelectedSlot(stack, slotCount);
        ResourceLocation spellId = WandData.getSelectedSpell(stack, slotCount);
        if (WandData.EMPTY_SPELL.equals(spellId)) {
            return SpellCastResult.NO_SPELL;
        }

        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        if (ChanneledSpells.isChanneled(spellId)) {
            // Players charge these on the client and send the shape; anything else casting one taps it
            WandCastSession existing = ACTIVE_WAND_CASTS.get(caster.getUniqueID());
            if (existing != null) {
                finishWandCast(caster, existing);
            }
            ChannelProfile channel = ChanneledSpells.get(spellId);
            if (channel.continuous()) return beginChannelledHold(caster, stack, hand, wand, definition, channel);
            return ChanneledCasting.request(
                caster,
                hand,
                spellId,
                industries.angelic.uraltezauber.common.magic.WandShapes.of(stack, spellId),
                ChanneledCasting.Action.TAP);
        }
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            definition,
            caster,
            WandProgression.calculateCastModifiers(caster, stack, wand, definition));
        if (MinecraftForge.EVENT_BUS.post(pre)) {
            return SpellCastResult.CANCELED;
        }
        if (!SpellCastSource.WAND.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }
        if (definition.getTier()
            .ordinal()
            > wand.getTier(stack)
                .ordinal()) {
            return SpellCastResult.TIER_TOO_LOW;
        }

        if (!caster.capabilities.isCreativeMode && WandData.getCooldown(stack, slotCount, selectedSlot) > 0) {
            return SpellCastResult.ON_COOLDOWN;
        }
        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        if (behavior == null) {
            return SpellCastResult.UNREGISTERED_BEHAVIOR;
        }
        if (!behavior.supportsCast(entityOrigin(caster), SpellCastSource.WAND)) {
            return SpellCastResult.UNSUPPORTED_ORIGIN;
        }

        ResolvedSpellProfile profile = pre.getProfile();
        // A Demonic Seal can pay with hunger instead; that is checked again, and paid, when the spell goes off
        if (WandData.getMana(stack, capacity) < profile.getManaCost()
            && !HungerCasting.canPay(caster, profile.getManaCost(), behavior instanceof ContinuousSpellBehavior)) {
            return SpellCastResult.INSUFFICIENT_MANA;
        }
        if (SpellForfeits.shouldForfeit(caster, definition, SpellCastSource.WAND)) {
            if (!consumeWandMana(caster, stack, capacity, slotCount, profile.getManaCost())) {
                if (!HungerCasting.canPay(caster, profile.getManaCost(), behavior instanceof ContinuousSpellBehavior)) {
                    return SpellCastResult.INSUFFICIENT_MANA;
                }
                HungerCasting.pay(caster, profile.getManaCost());
            }
            SpellForfeits.apply(caster, definition, SpellCastSource.WAND);
            caster.clearItemInUse();
            caster.inventory.markDirty();
            caster.inventoryContainer.detectAndSendChanges();
            return SpellCastResult.FORFEIT;
        }

        UUID playerId = caster.getUniqueID();
        WandCastSession existing = ACTIVE_WAND_CASTS.get(playerId);
        if (existing != null) {
            if (existing.stack == stack && existing.hand == hand
                && existing.selectedSlot == selectedSlot
                && existing.spellId.equals(spellId)) {
                return SpellCastResult.SUCCESS;
            }
            finishWandCast(caster, existing);
        }
        ContinuousScrollSession scrollSession = ACTIVE_CONTINUOUS_SCROLL_CASTS.get(playerId);
        if (scrollSession != null) {
            finishContinuousScrollCast(caster, scrollSession);
        }

        boolean continuous = behavior instanceof ContinuousSpellBehavior;
        int chargeTicks = profile.getChargeUpTicks();
        if (!continuous && chargeTicks <= 0) {
            SpellCastResult result = castPreparedWand(
                caster,
                stack,
                hand,
                wand,
                capacity,
                slotCount,
                selectedSlot,
                spellId,
                profile,
                behavior);
            if (result.isSuccess() && !hasOpenCastingContainer(caster)
                && !industries.angelic.uraltezauber.common.spell.Possession.active(caster)) {
                // Mirrors ItemWand#cast in 1.12: even an instant spell leaves
                // the wand active until the use button is released, allowing
                // its action pose to render for the full gesture.
                caster.setItemInUse(stack, 72_000);
            }
            UralteZauberNetwork.sendWandUseState(caster, spellId, 0, false);
            return result;
        }

        WandCastSession session = new WandCastSession(
            stack,
            hand,
            wand,
            capacity,
            slotCount,
            selectedSlot,
            spellId,
            profile,
            behavior,
            chargeTicks);
        ACTIVE_WAND_CASTS.put(playerId, session);
        caster.setItemInUse(stack, 72_000);
        UralteZauberNetwork.sendWandUseState(caster, spellId, chargeTicks, true);
        return SpellCastResult.SUCCESS;
    }

    /**
     * A held channelled spell, at the notch the wand keeps for it: it begins as a channelled cast would, then each
     * tick of the held wand draws its share of a second's mana from the reserve until the wand is let go, the reserve
     * runs dry, or the spell itself stops.
     */
    private static SpellCastResult beginChannelledHold(EntityPlayerMP caster, ItemStack stack, CastingHand hand,
        WandItem wand, SpellDefinition definition, ChannelProfile channel) {
        int notch = industries.angelic.uraltezauber.common.magic.WandShapes.of(stack, definition.getId());
        int told = UralteZauberNetwork.told();
        SpellCastResult result = ChanneledCasting.beginHold(caster, hand, stack, definition, channel, notch);
        if (!result.isSuccess()) {
            if (result != SpellCastResult.FAILED || told == UralteZauberNetwork.told())
                ChanneledCasting.reportHold(caster, result);
            return result;
        }
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            definition,
            caster,
            channel.modifiers(notch));
        if (MinecraftForge.EVENT_BUS.post(pre)) {
            return SpellCastResult.CANCELED;
        }
        int capacity = wand.getManaCapacity(stack), slotCount = wand.getSpellSlotCount(stack);
        WandCastSession session = new WandCastSession(
            stack,
            hand,
            wand,
            capacity,
            slotCount,
            WandData.getSelectedSlot(stack, slotCount),
            definition.getId(),
            pre.getProfile(),
            BEHAVIORS.get(definition.getBehaviorId()),
            0);
        session.channel = channel;
        session.notch = notch;
        ACTIVE_WAND_CASTS.put(caster.getUniqueID(), session);
        caster.setItemInUse(stack, 72_000);
        UralteZauberNetwork.sendWandUseState(caster, definition.getId(), 0, true);
        return SpellCastResult.SUCCESS;
    }

    /**
     * Performs one server-authoritative tick for the player's active held-wand
     * cast.
     */
    public static void tickHeldWandCast(EntityPlayerMP caster, ItemStack stack) {
        WandCastSession session = ACTIVE_WAND_CASTS.get(caster.getUniqueID());
        if (session == null) {
            // Instant spells deliberately retain the official item-use pose
            // until the player releases use. Vanilla clears that state from
            // the release-use-item packet.
            return;
        }
        if (!isSessionValid(caster, session, stack)) {
            finishWandCast(caster, session);
            caster.clearItemInUse();
            return;
        }
        if (session.completed) {
            return;
        }

        session.useTick++;
        if (session.useTick < session.chargeTicks) {
            return;
        }
        if (!session.isContinuous()) {
            SpellCastResult result = castPreparedWand(
                caster,
                session.stack,
                session.hand,
                session.wand,
                session.capacity,
                session.slotCount,
                session.selectedSlot,
                session.spellId,
                session.profile,
                session.behavior);
            // A charged one-shot remains latched until the physical use key is
            // released. Clearing item use here makes vanilla immediately invoke
            // right click again while the key is still held, starting an
            // unintended second cast.
            session.completed = true;
            if (hasOpenCastingContainer(caster)
                || industries.angelic.uraltezauber.common.spell.Possession.active(caster)) {
                // Opening a GUI consumes the use gesture. The client can clear
                // item use without sending vanilla's release packet, so do not
                // leave a completed session swallowing the next cast request.
                finishWandCast(caster, session);
                caster.clearItemInUse();
            } else {
                UralteZauberNetwork.sendWandUseState(caster, session.spellId, session.chargeTicks, false);
            }
            if (result.shouldNotifyPlayer()) {
                sendFailure(caster, result);
            }
            return;
        }

        ResolvedSpellProfile tickProfile = session.profile;
        if (session.castingTick > 0) {
            SpellCastEvent.Tick event = new SpellCastEvent.Tick(
                SpellCastSource.WAND,
                session.profile.getDefinition(),
                caster,
                session.profile.getModifiers(),
                session.castingTick);
            if (MinecraftForge.EVENT_BUS.post(event)) {
                finishWandCast(caster, session);
                caster.clearItemInUse();
                return;
            }
            tickProfile = event.getProfile();
        }

        int payment = 0, originalMana = WandData.getMana(session.stack, session.capacity);
        if (session.channel != null) {
            // A held channelled spell is paid from the reserve, a share of its second each tick
            industries.angelic.uraltezauber.common.network.PacketCastCue.Cue stop = ChanneledCasting
                .holdTick(caster, session.profile.getDefinition(), session.channel, session.notch);
            if (stop != null) {
                finishWandCast(caster, session);
                caster.clearItemInUse();
                UralteZauberNetwork.sendCastCue(caster, stop);
                return;
            }
        } else {
            payment = distributedManaCost(tickProfile.getManaCost(), session.castingTick);
            if (!consumeWandMana(caster, session.stack, session.capacity, session.slotCount, payment)) {
                finishWandCast(caster, session);
                caster.clearItemInUse();
                sendFailure(caster, SpellCastResult.INSUFFICIENT_MANA);
                return;
            }
        }

        boolean succeeded = false;
        try {
            ResolvedSpellProfile resolvedTickProfile = tickProfile;
            succeeded = PlayerHandCompat.withHand(
                caster,
                session.hand,
                () -> session.continuousBehavior.castTick(session.context(caster, resolvedTickProfile)));
        } finally {
            if (!succeeded && session.channel == null) {
                WandData.setMana(session.stack, session.capacity, session.slotCount, originalMana);
            }
        }
        if (!succeeded) {
            finishWandCast(caster, session);
            caster.clearItemInUse();
            return;
        }

        int progressionAward = session.castingTick % WandProgression.CONTINUOUS_TRACKING_INTERVAL == 0
            ? WandProgression.awardSuccessfulCast(caster, session.stack, session.wand, tickProfile)
            : 0;
        if (!session.started) {
            session.started = true;
            MinecraftForge.EVENT_BUS.post(
                new SpellCastEvent.Post(
                    SpellCastSource.WAND,
                    session.profile.getDefinition(),
                    caster,
                    session.profile.getModifiers()));
            PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
            SpellDiscovery.discover(caster, session.spellId, SpellDiscoverEvent.Source.CASTING);
            data.startContinuousCast(session.spellId);
            UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, true);
        } else if (session.castingTick % CONTINUOUS_STATE_REFRESH_INTERVAL == 0) {
            UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, true);
        }
        session.castingTick++;
        if (payment > 0 || progressionAward > 0) {
            caster.inventory.markDirty();
            caster.inventoryContainer.detectAndSendChanges();
        }
    }

    public static void stopHeldWandCast(EntityPlayerMP caster) {
        Objects.requireNonNull(caster, "caster");
        WandCastSession session = ACTIVE_WAND_CASTS.get(caster.getUniqueID());
        if (session != null) {
            finishWandCast(caster, session);
        }
    }

    /**
     * Validates and snapshots a continuous scroll before vanilla begins its
     * bounded 120-tick item-use lifecycle.
     */
    public static SpellCastResult beginContinuousHeldScroll(EntityPlayerMP caster, ItemStack stack) {
        Objects.requireNonNull(caster, "caster");
        CastingHand hand = PlayerHandCompat.findHand(caster, stack);
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            return SpellCastResult.WRONG_SIDE;
        }
        if (FrozenEntityState.isFrozen(caster)
            || industries.angelic.uraltezauber.common.spell.Possession.active(caster)) {
            return SpellCastResult.CANCELED;
        }
        if (stack == null || PlayerHandCompat.getItem(caster, hand) != stack
            || !(stack.getItem() instanceof SpellScrollItem scroll)) {
            return SpellCastResult.INVALID_CASTING_ITEM;
        }
        ResourceLocation spellId = scroll.getSpellId(stack);
        if (spellId == null || WandData.EMPTY_SPELL.equals(spellId)) {
            return SpellCastResult.NO_SPELL;
        }
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(
            SpellCastSource.SCROLL,
            definition,
            caster,
            SpellModifiers.empty());
        if (MinecraftForge.EVENT_BUS.post(pre)) {
            return SpellCastResult.CANCELED;
        }
        if (!SpellCastSource.SCROLL.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }
        PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
        if (data.getScrollCooldown() > 0) {
            return SpellCastResult.ON_COOLDOWN;
        }
        SpellBehavior registered = BEHAVIORS.get(definition.getBehaviorId());
        if (!(registered instanceof ContinuousSpellBehavior behavior)) {
            return registered == null ? SpellCastResult.UNREGISTERED_BEHAVIOR : SpellCastResult.FAILED;
        }
        if (!behavior.supportsCast(entityOrigin(caster), SpellCastSource.SCROLL)) {
            return SpellCastResult.UNSUPPORTED_ORIGIN;
        }
        ResolvedSpellProfile profile = pre.getProfile();
        if (SpellForfeits.shouldForfeit(caster, definition, SpellCastSource.SCROLL)) {
            consumeHeldScroll(caster, stack, hand);
            SpellForfeits.apply(caster, definition, SpellCastSource.SCROLL);
            caster.clearItemInUse();
            syncInventory(caster);
            return SpellCastResult.FORFEIT;
        }

        UUID playerId = caster.getUniqueID();
        ContinuousScrollSession existing = ACTIVE_CONTINUOUS_SCROLL_CASTS.get(playerId);
        if (existing != null) {
            if (existing.stack == stack && existing.hand == hand && existing.spellId.equals(spellId)) {
                return SpellCastResult.SUCCESS;
            }
            finishContinuousScrollCast(caster, existing);
        }
        WandCastSession wandSession = ACTIVE_WAND_CASTS.get(playerId);
        if (wandSession != null) {
            finishWandCast(caster, wandSession);
        }
        ACTIVE_CONTINUOUS_SCROLL_CASTS
            .put(playerId, new ContinuousScrollSession(stack, hand, scroll, spellId, profile, behavior));
        return SpellCastResult.SUCCESS;
    }

    public static void tickContinuousHeldScroll(EntityPlayerMP caster, ItemStack stack) {
        ContinuousScrollSession session = ACTIVE_CONTINUOUS_SCROLL_CASTS.get(caster.getUniqueID());
        if (session == null) {
            caster.clearItemInUse();
            return;
        }
        if (!isScrollSessionValid(caster, session, stack)) {
            finishContinuousScrollCast(caster, session);
            caster.clearItemInUse();
            return;
        }
        ResolvedSpellProfile tickProfile = session.profile;
        if (session.castingTick > 0) {
            SpellCastEvent.Tick event = new SpellCastEvent.Tick(
                SpellCastSource.SCROLL,
                session.profile.getDefinition(),
                caster,
                session.profile.getModifiers(),
                session.castingTick);
            if (MinecraftForge.EVENT_BUS.post(event)) {
                finishContinuousScrollCast(caster, session);
                caster.clearItemInUse();
                return;
            }
            tickProfile = event.getProfile();
        }

        ResolvedSpellProfile resolvedTickProfile = tickProfile;
        boolean succeeded = PlayerHandCompat.withHand(
            caster,
            session.hand,
            () -> session.behavior.castTick(session.context(caster, resolvedTickProfile)));
        if (!succeeded) {
            finishContinuousScrollCast(caster, session);
            caster.clearItemInUse();
            return;
        }
        if (!session.started) {
            session.started = true;
            MinecraftForge.EVENT_BUS.post(
                new SpellCastEvent.Post(
                    SpellCastSource.SCROLL,
                    session.profile.getDefinition(),
                    caster,
                    session.profile.getModifiers()));
            PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
            SpellDiscovery.discover(caster, session.spellId, SpellDiscoverEvent.Source.CASTING);
            data.startContinuousCast(session.spellId);
            UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, true);
        } else if (session.castingTick % CONTINUOUS_STATE_REFRESH_INTERVAL == 0) {
            UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, true);
        }
        session.castingTick++;
        if (session.castingTick >= MAX_CONTINUOUS_SCROLL_TICKS) {
            finishContinuousScrollCast(caster, session);
            caster.clearItemInUse();
        }
    }

    public static void stopContinuousHeldScroll(EntityPlayerMP caster) {
        Objects.requireNonNull(caster, "caster");
        ContinuousScrollSession session = ACTIVE_CONTINUOUS_SCROLL_CASTS.get(caster.getUniqueID());
        if (session != null) {
            finishContinuousScrollCast(caster, session);
        }
    }

    public static void stopContinuousHeldItem(EntityPlayerMP caster) {
        stopHeldWandCast(caster);
        stopContinuousHeldScroll(caster);
    }

    /**
     * Cleans up item-use interruptions which do not invoke
     * Item#onPlayerStoppedUsing in 1.7.10, notably changing the selected hotbar
     * slot.
     */
    public static void validateHeldItemCast(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP caster) || caster.worldObj == null || caster.worldObj.isRemote) {
            return;
        }
        if ((hasOpenCastingContainer(caster) || industries.angelic.uraltezauber.common.spell.Possession.active(caster))
            && (ACTIVE_WAND_CASTS.containsKey(caster.getUniqueID())
                || ACTIVE_CONTINUOUS_SCROLL_CASTS.containsKey(caster.getUniqueID()))) {
            stopContinuousHeldItem(caster);
            caster.clearItemInUse();
            return;
        }
        WandCastSession session = ACTIVE_WAND_CASTS.get(caster.getUniqueID());
        if (session != null && (!caster.isUsingItem() || ItemsInUse.of(caster) != session.stack
            || !isSessionValid(caster, session, ItemsInUse.of(caster)))) {
            finishWandCast(caster, session);
        }
        ContinuousScrollSession scrollSession = ACTIVE_CONTINUOUS_SCROLL_CASTS.get(caster.getUniqueID());
        if (scrollSession != null && (!caster.isUsingItem() || ItemsInUse.of(caster) != scrollSession.stack
            || !isScrollSessionValid(caster, scrollSession, ItemsInUse.of(caster)))) {
            finishContinuousScrollCast(caster, scrollSession);
        }
    }

    /** A held ray follows the cast's original dial, even if the player changes slots before it arrives. */
    public static float rayScale(EntityLivingBase caster, ResourceLocation spell) {
        if (caster == null) return 1;
        WandCastSession session = ACTIVE_WAND_CASTS.get(caster.getUniqueID());
        if (session == null || session.channel == null
            || !spell.equals(
                session.profile.getDefinition()
                    .getId()))
            return 1;
        return rayScale(session.notch);
    }

    public static float rayScale(int notch) {
        return (float) Math.min(3, 1 + 0.7 * ChannelProfile.doublings(notch));
    }

    static boolean hasOpenCastingContainer(EntityPlayer player) {
        return hasOpenCastingContainer(player.openContainer, player.inventoryContainer);
    }

    static boolean hasOpenCastingContainer(net.minecraft.inventory.Container open,
        net.minecraft.inventory.Container inventory) {
        return open != inventory;
    }

    public static int distributedManaCost(int costPerSecond, int castingTick) {
        if (costPerSecond < 0 || castingTick < 0) {
            throw new IllegalArgumentException("Continuous spell cost and tick must be non-negative");
        }
        if (castingTick % 20 == 0) {
            return costPerSecond / 2 + costPerSecond % 2;
        }
        return castingTick % 10 == 0 ? costPerSecond / 2 : 0;
    }

    public static float chargeProgress(int elapsedTicks, int chargeTicks, float partialTicks) {
        if (elapsedTicks < 0 || chargeTicks <= 0) {
            return 0;
        }
        return Math.min(1, Math.max(0, (elapsedTicks + partialTicks) / chargeTicks));
    }

    private static SpellCastResult castPreparedWand(EntityPlayerMP caster, ItemStack stack, CastingHand hand,
        WandItem wand, int capacity, int slotCount, int selectedSlot, ResourceLocation spellId,
        ResolvedSpellProfile profile, SpellBehavior behavior) {
        if (!caster.isEntityAlive() || PlayerHandCompat.getItem(caster, hand) != stack
            || stack.getItem() != wand
            || WandData.getSelectedSlot(stack, slotCount) != selectedSlot
            || !spellId.equals(WandData.getSelectedSpell(stack, slotCount))) {
            return SpellCastResult.INVALID_CASTING_ITEM;
        }

        int originalMana = WandData.getMana(stack, capacity);
        // Paid with hunger only once the spell has gone off
        boolean hunger = originalMana < profile.getManaCost();
        if (hunger ? !HungerCasting.canPay(caster, profile.getManaCost(), false)
            : !consumeWandMana(caster, stack, capacity, slotCount, profile.getManaCost())) {
            return SpellCastResult.INSUFFICIENT_MANA;
        }
        boolean succeeded = false;
        try {
            succeeded = PlayerHandCompat.withHand(
                caster,
                hand,
                () -> behavior.cast(new SpellCastContext(entityOrigin(caster), profile, SpellCastSource.WAND)));
        } finally {
            if (!succeeded) {
                WandData.setMana(stack, capacity, slotCount, originalMana);
            }
        }
        if (!succeeded) {
            return SpellCastResult.FAILED;
        }
        if (hunger) HungerCasting.pay(caster, profile.getManaCost());

        MinecraftForge.EVENT_BUS.post(
            new SpellCastEvent.Post(SpellCastSource.WAND, profile.getDefinition(), caster, profile.getModifiers()));
        if (!caster.capabilities.isCreativeMode) {
            WandData.setCooldown(stack, capacity, slotCount, selectedSlot, profile.getCooldownTicks());
        }
        WandProgression.awardSuccessfulCast(caster, stack, wand, profile);
        SpellDiscovery.discover(caster, spellId, SpellDiscoverEvent.Source.CASTING);
        UralteZauberNetwork.syncPlayerData(caster);
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
        return SpellCastResult.SUCCESS;
    }

    private static SpellCastResult castInternal(SpellCastOrigin origin, ResourceLocation spellId,
        SpellCastSource source, SpellModifiers modifiers, CastPayment payment, CastRequirement requirement) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(spellId, "spellId");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(modifiers, "modifiers");
        EntityLivingBase caster = origin.getCaster();
        if (caster != null && (FrozenEntityState.isFrozen(caster)
            || industries.angelic.uraltezauber.common.spell.Possession.active(caster))) {
            return SpellCastResult.CANCELED;
        }

        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            return SpellCastResult.UNKNOWN_SPELL;
        }
        SpellCastEvent.Pre pre = preEvent(source, definition, origin, modifiers);
        if (MinecraftForge.EVENT_BUS.post(pre)) {
            return SpellCastResult.CANCELED;
        }
        modifiers = pre.getModifiers();
        if (!source.isEnabledFor(definition)) {
            return SpellCastResult.SOURCE_DISABLED;
        }

        SpellBehavior behavior = BEHAVIORS.get(definition.getBehaviorId());
        if (behavior == null) {
            return SpellCastResult.UNREGISTERED_BEHAVIOR;
        }
        if (!behavior.supportsCast(origin, source)) {
            return SpellCastResult.UNSUPPORTED_ORIGIN;
        }
        if (requirement != null) {
            SpellCastResult rejection = requirement.validate(definition, behavior);
            if (rejection != null) {
                return rejection;
            }
        }

        PlayerSpellData playerData = caster instanceof EntityPlayer ? PlayerSpellData.getOrCreate((EntityPlayer) caster)
            : null;
        if (playerData != null && source == SpellCastSource.SCROLL && playerData.getScrollCooldown() > 0) {
            return SpellCastResult.ON_COOLDOWN;
        }

        ResolvedSpellProfile profile = ResolvedSpellProfile.resolve(definition, modifiers);
        if (payment != null && !payment.reserve(profile.getManaCost())) {
            return SpellCastResult.INSUFFICIENT_MANA;
        }
        if (caster instanceof EntityPlayerMP player && SpellForfeits.shouldForfeit(player, definition, source)) {
            if (payment != null) {
                payment.commit();
            }
            SpellForfeits.apply(player, definition, source);
            return SpellCastResult.FORFEIT;
        }

        boolean succeeded = false;
        try {
            succeeded = behavior.cast(new SpellCastContext(origin, profile, source));
        } finally {
            if (!succeeded && payment != null) {
                payment.refund();
            }
        }
        if (!succeeded) {
            return SpellCastResult.FAILED;
        }
        MinecraftForge.EVENT_BUS.post(postEvent(source, definition, origin, profile.getModifiers()));
        if (payment != null) {
            payment.commit();
        }

        if (playerData != null) {
            if (source == SpellCastSource.SCROLL) {
                if (!((EntityPlayer) caster).capabilities.isCreativeMode) {
                    playerData.setScrollCooldown(profile.getCooldownTicks());
                }
            }
            SpellDiscovery.discover(
                (EntityPlayer) caster,
                spellId,
                source == SpellCastSource.COMMAND ? SpellDiscoverEvent.Source.COMMAND
                    : SpellDiscoverEvent.Source.CASTING);
            UralteZauberNetwork.syncPlayerData((EntityPlayer) caster);
        }
        return SpellCastResult.SUCCESS;
    }

    private static SpellCastOrigin entityOrigin(EntityLivingBase caster) {
        Objects.requireNonNull(caster, "caster");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            throw new IllegalArgumentException("Spell caster must be in a server world");
        }
        return SpellCastOrigin.entity(caster, SpellOwnership.resolve(caster));
    }

    private static SpellCastEvent.Pre preEvent(SpellCastSource source, SpellDefinition definition,
        SpellCastOrigin origin, SpellModifiers modifiers) {
        return new SpellCastEvent.Pre(source, definition, origin, modifiers);
    }

    private static SpellCastEvent.Post postEvent(SpellCastSource source, SpellDefinition definition,
        SpellCastOrigin origin, SpellModifiers modifiers) {
        return new SpellCastEvent.Post(source, definition, origin, modifiers);
    }

    private interface CastPayment {

        boolean reserve(int amount);

        void refund();

        void commit();
    }

    @FunctionalInterface
    private interface CastRequirement {

        /**
         * Returns a failure result, or {@code null} when casting may continue.
         */
        SpellCastResult validate(SpellDefinition definition, SpellBehavior behavior);
    }

    private static boolean isSessionValid(EntityPlayerMP caster, WandCastSession session, ItemStack stack) {
        if (!caster.isEntityAlive() || FrozenEntityState.isFrozen(caster)
            || hasOpenCastingContainer(caster)
            || stack == null
            || stack != session.stack
            || PlayerHandCompat.getItem(caster, session.hand) != session.stack
            || session.stack.getItem() != session.wand) {
            return false;
        }
        return session.selectedSlot == WandData.getSelectedSlot(session.stack, session.slotCount)
            && session.spellId.equals(WandData.getSelectedSpell(session.stack, session.slotCount));
    }

    private static boolean isScrollSessionValid(EntityPlayerMP caster, ContinuousScrollSession session,
        ItemStack stack) {
        return caster.isEntityAlive() && !FrozenEntityState.isFrozen(caster)
            && stack != null
            && stack == session.stack
            && PlayerHandCompat.getItem(caster, session.hand) == session.stack
            && session.stack.stackSize > 0
            && session.stack.getItem() == session.scroll
            && session.spellId.equals(session.scroll.getSpellId(session.stack));
    }

    private static void finishWandCast(EntityPlayerMP caster, WandCastSession session) {
        if (!ACTIVE_WAND_CASTS.remove(caster.getUniqueID(), session)) {
            return;
        }
        UralteZauberNetwork.sendWandUseState(caster, session.spellId, session.chargeTicks, false);
        if (!session.started) {
            return;
        }
        MinecraftForge.EVENT_BUS.post(
            new SpellCastEvent.Finish(
                SpellCastSource.WAND,
                session.profile.getDefinition(),
                caster,
                session.profile.getModifiers(),
                session.castingTick));
        PlayerHandCompat.withHand(caster, session.hand, () -> {
            session.continuousBehavior.finishCasting(session.context(caster));
            return null;
        });
        PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
        // Channelled spells have no cooldown: stamina is what limits them
        if (!caster.capabilities.isCreativeMode && session.channel == null) {
            WandData.setCooldown(
                session.stack,
                session.capacity,
                session.slotCount,
                session.selectedSlot,
                session.profile.getCooldownTicks());
        }
        data.clearContinuousCast();
        UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, false);
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    private static void finishContinuousScrollCast(EntityPlayerMP caster, ContinuousScrollSession session) {
        if (!ACTIVE_CONTINUOUS_SCROLL_CASTS.remove(caster.getUniqueID(), session)) {
            return;
        }
        if (!session.started) {
            return;
        }
        MinecraftForge.EVENT_BUS.post(
            new SpellCastEvent.Finish(
                SpellCastSource.SCROLL,
                session.profile.getDefinition(),
                caster,
                session.profile.getModifiers(),
                session.castingTick));
        PlayerHandCompat.withHand(caster, session.hand, () -> {
            session.behavior.finishCasting(session.context(caster));
            return null;
        });
        consumeHeldScroll(caster, session.stack, session.hand);
        PlayerSpellData data = PlayerSpellData.getOrCreate(caster);
        if (!caster.capabilities.isCreativeMode) {
            data.setScrollCooldown(session.profile.getCooldownTicks());
        }
        data.clearContinuousCast();
        UralteZauberNetwork.sendContinuousCastState(caster, session.spellId, false);
        syncInventory(caster);
    }

    private static void consumeHeldScroll(EntityPlayerMP caster, ItemStack stack, CastingHand hand) {
        if (caster.capabilities.isCreativeMode || stack == null || stack.stackSize <= 0) {
            return;
        }
        stack.stackSize--;
        if (stack.stackSize <= 0 && PlayerHandCompat.getItem(caster, hand) == stack) {
            PlayerHandCompat.setItem(caster, hand, null);
        }
    }

    private static void syncInventory(EntityPlayerMP caster) {
        caster.inventory.markDirty();
        caster.inventoryContainer.detectAndSendChanges();
    }

    private static boolean consumeWandMana(EntityPlayerMP caster, ItemStack stack, int capacity, int slotCount,
        int amount) {
        if (WandData.getMana(stack, capacity) < amount) {
            return false;
        }
        return caster.capabilities.isCreativeMode || WandData.consumeMana(stack, capacity, slotCount, amount);
    }

    private static void sendFailure(EntityPlayer player, SpellCastResult result) {
        player.addChatMessage(
            new net.minecraft.util.ChatComponentTranslation("message.uraltezauber.cast." + result.getSerializedName()));
    }

    private static final class WandCastSession {

        private final ItemStack stack;
        private final CastingHand hand;
        private final WandItem wand;
        private final int capacity;
        private final int slotCount;
        private final int selectedSlot;
        private final ResourceLocation spellId;
        private final ResolvedSpellProfile profile;
        private final SpellBehavior behavior;
        private final ContinuousSpellBehavior continuousBehavior;
        private final int chargeTicks;
        private int useTick;
        private int castingTick;
        private boolean started;
        private boolean completed;
        /** For a held channelled spell, its profile and notch; null for a spell of wand mana. */
        private ChannelProfile channel;
        private int notch;

        private WandCastSession(ItemStack stack, CastingHand hand, WandItem wand, int capacity, int slotCount,
            int selectedSlot, ResourceLocation spellId, ResolvedSpellProfile profile, SpellBehavior behavior,
            int chargeTicks) {
            this.stack = stack;
            this.hand = hand;
            this.wand = wand;
            this.capacity = capacity;
            this.slotCount = slotCount;
            this.selectedSlot = selectedSlot;
            this.spellId = spellId;
            this.profile = profile;
            this.behavior = behavior;
            continuousBehavior = behavior instanceof ContinuousSpellBehavior ? (ContinuousSpellBehavior) behavior
                : null;
            this.chargeTicks = chargeTicks;
        }

        private boolean isContinuous() {
            return continuousBehavior != null;
        }

        private ContinuousSpellCastContext context(EntityLivingBase caster) {
            return new ContinuousSpellCastContext(entityOrigin(caster), profile, SpellCastSource.WAND, castingTick);
        }

        private ContinuousSpellCastContext context(EntityLivingBase caster, ResolvedSpellProfile tickProfile) {
            return new ContinuousSpellCastContext(entityOrigin(caster), tickProfile, SpellCastSource.WAND, castingTick);
        }
    }

    private static final class ContinuousScrollSession {

        private final ItemStack stack;
        private final CastingHand hand;
        private final SpellScrollItem scroll;
        private final ResourceLocation spellId;
        private final ResolvedSpellProfile profile;
        private final ContinuousSpellBehavior behavior;
        private int castingTick;
        private boolean started;

        private ContinuousScrollSession(ItemStack stack, CastingHand hand, SpellScrollItem scroll,
            ResourceLocation spellId, ResolvedSpellProfile profile, ContinuousSpellBehavior behavior) {
            this.stack = stack;
            this.hand = hand;
            this.scroll = scroll;
            this.spellId = spellId;
            this.profile = profile;
            this.behavior = behavior;
        }

        private ContinuousSpellCastContext context(EntityLivingBase caster) {
            return new ContinuousSpellCastContext(entityOrigin(caster), profile, SpellCastSource.SCROLL, castingTick);
        }

        private ContinuousSpellCastContext context(EntityLivingBase caster, ResolvedSpellProfile tickProfile) {
            return new ContinuousSpellCastContext(
                entityOrigin(caster),
                tickProfile,
                SpellCastSource.SCROLL,
                castingTick);
        }
    }

    private SpellCasting() {}
}
