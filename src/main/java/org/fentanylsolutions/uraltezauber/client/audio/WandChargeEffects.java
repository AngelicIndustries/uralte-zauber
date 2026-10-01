package org.fentanylsolutions.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Exact client presentation for the server-resolved charge duration. The state
 * is intentionally transient and never written to player NBT.
 */
@SideOnly(Side.CLIENT)
public final class WandChargeEffects {

    public static final WandChargeEffects INSTANCE = new WandChargeEffects();
    private static final ResourceLocation CHARGE_SOUND = new ResourceLocation(UralteZauber.MODID, "item.wand.chargeup");

    private ResourceLocation spellId;
    private int chargeTicks;
    private ChargeSound sound;
    private boolean awaitingRelease;
    private ResourceLocation awaitingReleaseSpellId;
    private boolean launchBobTriggered;
    private boolean launchBobPending;
    private CastingHand launchBobHand;
    private int launchBobTick;

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public void setActive(ResourceLocation spellId, int chargeTicks, boolean active) {
        stopSound();
        if (!active) {
            Minecraft minecraft = Minecraft.getMinecraft();
            EntityPlayer player = minecraft.thePlayer;
            ItemStack held = activeWand(player);
            int elapsed = player == null ? 0 : player.getItemInUseDuration();
            if (minecraft.currentScreen == null && !SpellIds.NONE.equals(spellId)
                && !launchBobTriggered
                && shouldQueueLaunchBob(elapsed, chargeTicks, true)) {
                queueLaunchBob(player, held);
            }
            this.spellId = null;
            this.chargeTicks = 0;
            if (SpellIds.NONE.equals(spellId)) {
                // NONE is the server's explicit rejection state. In
                // particular, a client that was one cooldown tick ahead must
                // leave the use pose immediately instead of latching it until
                // the mouse button is released.
                awaitingRelease = false;
                awaitingReleaseSpellId = null;
                clearLaunchBob();
                clearLocalWandUse();
                return;
            }
            awaitingRelease = minecraft.currentScreen == null && player != null
                && held != null
                && held.getItem() instanceof WandItem
                && player.isUsingItem()
                && sameItem(player.getItemInUse(), held)
                && minecraft.gameSettings.keyBindUseItem.getIsKeyPressed();
            awaitingReleaseSpellId = awaitingRelease && chargeTicks > 0 ? spellId : null;
            if (!awaitingRelease) {
                clearLocalWandUse();
            }
            return;
        }

        awaitingRelease = false;
        awaitingReleaseSpellId = null;
        launchBobTriggered = false;
        clearLaunchBob();
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        ItemStack held = activeWand(player);
        if (minecraft.currentScreen != null || player == null
            || held == null
            || !(held.getItem() instanceof WandItem)) {
            this.spellId = null;
            this.chargeTicks = 0;
            return;
        }
        this.spellId = spellId;
        this.chargeTicks = chargeTicks;
        // Restart the local use counter at the server acknowledgement so the
        // displayed meter does not run ahead by the network round-trip.
        player.setItemInUse(held, held.getMaxItemUseDuration());
        if (chargeTicks > 0 && player.getItemInUseDuration() < chargeTicks) {
            sound = new ChargeSound(player);
            minecraft.getSoundHandler()
                .playSound(sound);
        }
    }

    public float progress(EntityPlayer player, float partialTicks) {
        if (spellId == null || chargeTicks <= 0
            || player == null
            || !player.isUsingItem()
            || !sameItem(player.getItemInUse(), activeWand(player))) {
            return 0;
        }
        return chargeProgress(player.getItemInUseDuration(), chargeTicks, partialTicks, launchBobTriggered);
    }

    static float chargeProgress(int elapsed, int chargeTicks, float partialTicks, boolean completed) {
        // Mana synchronization can restart vanilla's item-use counter mid-channel.
        // Completion belongs to this cast, not to the current ItemStack/use counter.
        if (completed || chargeTicks <= 0 || elapsed <= 0 || elapsed > chargeTicks) {
            return 0;
        }
        return SpellCasting.chargeProgress(elapsed, chargeTicks, partialTicks);
    }

    public boolean isAwaitingRelease(EntityPlayer player, ResourceLocation spellId) {
        return player != null && player == Minecraft.getMinecraft().thePlayer
            && awaitingRelease
            && spellId != null
            && spellId.equals(awaitingReleaseSpellId);
    }

    /**
     * Backhand normally lowers an item as soon as it enters use state. Charged
     * wands keep their equipped progress until the actual launch instead.
     */
    public boolean shouldSuppressEquipReset(ItemStack renderedStack) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        ItemStack active = player == null ? null : player.getItemInUse();
        return player != null && player.isUsingItem()
            && sameItem(active, renderedStack)
            && SpellCasting.getHeldWandChargeUpTicks(active) > 0;
    }

    /** Applies a queued launch bob to the ItemRenderer responsible for the casting hand. */
    public boolean consumeLaunchBob(ItemStack renderedStack) {
        if (!launchBobPending) {
            return false;
        }
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player == null || player.ticksExisted - launchBobTick > 3) {
            clearLaunchBob();
            return false;
        }
        ItemStack held = PlayerHandCompat.getItem(player, launchBobHand);
        CastingHand otherHand = launchBobHand == CastingHand.MAIN_HAND ? CastingHand.OFF_HAND : CastingHand.MAIN_HAND;
        ItemStack other = PlayerHandCompat.getItem(player, otherHand);
        if (renderedStack == other || !sameItem(renderedStack, held)) {
            return false;
        }
        clearLaunchBob();
        return true;
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (minecraft.currentScreen != null) {
            spellId = null;
            chargeTicks = 0;
            awaitingRelease = false;
            awaitingReleaseSpellId = null;
            clearLaunchBob();
            stopSound();
            if (player != null && player.isUsingItem()
                && player.getItemInUse()
                    .getItem() instanceof WandItem) {
                // Inventory/chat screens do not necessarily open a server-side
                // container. Explicitly release before clearing local use.
                minecraft.playerController.onStoppedUsingItem(player);
            }
            return;
        }
        if (launchBobPending && (player == null || player.ticksExisted - launchBobTick > 3)) {
            clearLaunchBob();
        }
        ItemStack held = activeWand(player);
        if (awaitingRelease) {
            boolean stillHeld = player != null && held != null
                && held.getItem() instanceof WandItem
                && PlayerHandCompat.isHeld(player, held)
                && minecraft.gameSettings.keyBindUseItem.getIsKeyPressed();
            if (!stillHeld) {
                awaitingRelease = false;
                awaitingReleaseSpellId = null;
                clearLocalWandUse();
            } else if (!player.isUsingItem() || !sameItem(player.getItemInUse(), held)) {
                player.setItemInUse(held, held.getMaxItemUseDuration());
            }
            return;
        }
        if (spellId == null) {
            return;
        }
        boolean confirmedContinuousUse = player != null && held != null
            && SpellCasting.isContinuousSpell(spellId)
            && ContinuousSpellSounds.INSTANCE.isCasting(player.getEntityId(), spellId)
            && PlayerHandCompat.isHeld(player, held)
            && minecraft.gameSettings.keyBindUseItem.getIsKeyPressed();
        if (confirmedContinuousUse && (!player.isUsingItem() || !sameItem(player.getItemInUse(), held))) {
            // A mana update replaces the client-side ItemStack even though the
            // server is still casting. 1.7 then clears EnumAction.block on the
            // stale reference, which periodically snaps Shield back to idle.
            player.setItemInUse(held, held.getMaxItemUseDuration());
        }
        if (player == null || held == null
            || !(held.getItem() instanceof WandItem)
            || !player.isUsingItem()
            || !sameItem(player.getItemInUse(), held)) {
            spellId = null;
            chargeTicks = 0;
            stopSound();
            return;
        }
        if (confirmedContinuousUse || player.getItemInUseDuration() >= chargeTicks) {
            if (!launchBobTriggered && chargeTicks > 0
                && (confirmedContinuousUse
                    || shouldQueueLaunchBob(player.getItemInUseDuration(), chargeTicks, false))) {
                queueLaunchBob(player, held);
            }
            stopSound();
        }
    }

    static boolean shouldQueueLaunchBob(int elapsedTicks, int chargeTicks, boolean serverCompleted) {
        int tolerance = serverCompleted ? 1 : 0;
        return chargeTicks > 0 && elapsedTicks >= Math.max(0, chargeTicks - tolerance);
    }

    private void queueLaunchBob(EntityPlayer player, ItemStack held) {
        launchBobTriggered = true;
        if (player == null || held == null) {
            return;
        }
        launchBobHand = PlayerHandCompat.findHand(player, held);
        launchBobTick = player.ticksExisted;
        launchBobPending = true;
    }

    private void clearLaunchBob() {
        launchBobPending = false;
        launchBobHand = null;
        launchBobTick = 0;
    }

    private void clearLocalWandUse() {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        if (player != null && player.isUsingItem()
            && player.getItemInUse() != null
            && player.getItemInUse()
                .getItem() instanceof WandItem) {
            player.clearItemInUse();
        }
    }

    private static ItemStack activeWand(EntityPlayer player) {
        if (player == null) {
            return null;
        }
        ItemStack inUse = player.getItemInUse();
        ItemStack held = PlayerHandCompat.getItem(player, PlayerHandCompat.getActiveHand(player));
        if (inUse != null && inUse.getItem() instanceof WandItem && sameItem(inUse, held)) {
            return held;
        }
        return PlayerHandCompat.getPreferredWand(player);
    }

    private static boolean sameItem(ItemStack first, ItemStack second) {
        return first == second || first != null && second != null
            && first.getItem() == second.getItem()
            && first.getItemDamage() == second.getItemDamage();
    }

    private void stopSound() {
        if (sound != null) {
            Minecraft.getMinecraft()
                .getSoundHandler()
                .stopSound(sound);
            sound.stop();
            sound = null;
        }
    }

    private static final class ChargeSound extends MovingSound {

        private final EntityPlayer source;

        private ChargeSound(EntityPlayer source) {
            super(CHARGE_SOUND);
            this.source = source;
            volume = 2.5F;
            field_147663_c = 1.4F;
            repeat = false;
            update();
        }

        @Override
        public void update() {
            xPosF = (float) source.posX;
            yPosF = (float) source.posY;
            zPosF = (float) source.posZ;
            if (source.isDead) {
                donePlaying = true;
            }
        }

        private void stop() {
            donePlaying = true;
        }
    }

    private WandChargeEffects() {}
}
