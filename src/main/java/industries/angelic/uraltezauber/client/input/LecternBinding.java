package industries.angelic.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** A binding owns one press, even after the server replaces the wand stack or the player looks away. */
public final class LecternBinding {

    private static TileEntityLectern target, hovered;
    private static boolean acknowledged;
    private static EntityPlayer reader;
    private static int started, hotbar, slot;

    private static TileEntityLectern aimed(Minecraft mc) {
        MovingObjectPosition hit = mc.objectMouseOver;
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || mc.theWorld == null)
            return null;
        return mc.theWorld.getTileEntity(hit.blockX, hit.blockY, hit.blockZ) instanceof TileEntityLectern tile
            && tile.hasBook() ? tile : null;
    }

    public static boolean aimingAtBook() {
        return target != null || hovered != null || aimed(Minecraft.getMinecraft()) != null;
    }

    public static boolean use(Minecraft mc) {
        EntityPlayer player = mc.thePlayer;
        if (player == null) return false;
        if (reader == player) return true;
        ItemStack wand = player.getHeldItem();
        if (wand == null || !(wand.getItem() instanceof WandItem item) || player.isSneaking()) return false;
        TileEntityLectern tile = aimed(mc);
        // A matching wand opens the bookmarked page through normal block activation.
        if (tile == null || !tile.hasSpell() && !tile.canBind(player, wand)) return false;

        // Keep Forge protection checks and the normal block placement packet. Skip the swing, equip reset and
        // fallback air cast. Item use is tracked on the server, so the old spell never poses the client's wand.
        reader = player;
        target = null;
        acknowledged = false;
        MovingObjectPosition hit = mc.objectMouseOver;
        if (ForgeEventFactory
            .onPlayerInteract(
                player,
                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                hit.blockX,
                hit.blockY,
                hit.blockZ,
                hit.sideHit,
                mc.theWorld)
            .isCanceled()) return true;
        if (tile.busy() || !tile.canBind(player, wand)) return true;
        if (mc.playerController.onPlayerRightClick(
            player,
            mc.theWorld,
            wand,
            hit.blockX,
            hit.blockY,
            hit.blockZ,
            hit.sideHit,
            hit.hitVec)) {
            target = tile;
            hotbar = player.inventory.currentItem;
            slot = WandData.getSelectedSlot(wand, item.getSpellSlotCount(wand));
            started = player.ticksExisted;
        }
        return true;
    }

    static void tick(Minecraft mc) {
        ItemStack wand = mc.thePlayer == null ? null : mc.thePlayer.getHeldItem();
        TileEntityLectern next = null;
        if (mc.currentScreen == null && wand != null && wand.getItem() instanceof WandItem) {
            next = aimed(mc);
            // The newly bound spell must not draw marks through the pages as they settle back onto the desk.
            TileEntityLectern raised = target != null ? target : hovered;
            if (raised != null && raised != next
                && !raised.isInvalid()
                && raised.getWorldObj() == mc.theWorld
                && raised.hasBook()
                && (raised == target || raised.lift(1) > 0)
                && raised.lookingAtBook(mc.thePlayer)) next = raised;
        }
        if (hovered != next) {
            if (hovered != null) hovered.aimed(false);
            hovered = next;
            if (hovered != null) hovered.aimed(true);
        }
        if (reader == null) return;
        if (reader != mc.thePlayer || reader.worldObj != mc.theWorld) {
            target = null;
            reader = null;
            return;
        }
        boolean down = mc.currentScreen == null && mc.gameSettings.keyBindUseItem.getIsKeyPressed();
        if (target != null) {

            boolean confirmed = target.isBinding(reader);
            boolean timedOut = reader.ticksExisted - started > TileEntityLectern.BIND_TICKS;
            if (!confirmed && (acknowledged || target.busy() || timedOut)) {
                target = null;
            } else if (!down || target != hovered
                || reader.inventory.currentItem != hotbar
                || !target.canBind(reader, wand)
                || WandData.getSelectedSlot(wand, ((WandItem) wand.getItem()).getSpellSlotCount(wand)) != slot) {
                    mc.playerController.onStoppedUsingItem(reader);
                    target = null;
                } else if (confirmed) {
                    acknowledged = true;
                }
        }
        if (!down) reader = null;
    }

    public static boolean pointing(EntityPlayer player) {
        return player != null && player == reader && target != null;
    }

    public static float progress(EntityPlayer player, float partialTicks) {
        return pointing(player)
            ? SpellCasting.chargeProgress(player.ticksExisted - started, TileEntityLectern.BIND_TICKS, partialTicks)
            : 0;
    }

    private LecternBinding() {}
}
