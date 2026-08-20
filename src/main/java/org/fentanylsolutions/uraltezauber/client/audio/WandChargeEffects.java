package org.fentanylsolutions.uraltezauber.client.audio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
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

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public void setActive(ResourceLocation spellId, int chargeTicks, boolean active) {
        stopSound();
        if (!active) {
            this.spellId = null;
            this.chargeTicks = 0;
            if (SpellIds.NONE.equals(spellId)) {
                // NONE is the server's explicit rejection state. In
                // particular, a client that was one cooldown tick ahead must
                // leave the use pose immediately instead of latching it until
                // the mouse button is released.
                awaitingRelease = false;
                awaitingReleaseSpellId = null;
                clearLocalWandUse();
                return;
            }
            Minecraft minecraft = Minecraft.getMinecraft();
            EntityPlayer player = minecraft.thePlayer;
            ItemStack held = activeWand(player);
            awaitingRelease = player != null && held != null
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
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        ItemStack held = activeWand(player);
        if (player == null || held == null || !(held.getItem() instanceof WandItem)) {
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
        int elapsed = player.getItemInUseDuration();
        if (elapsed <= 0 || elapsed > chargeTicks) {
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

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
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
        if (player.getItemInUseDuration() >= chargeTicks) {
            stopSound();
        }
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
