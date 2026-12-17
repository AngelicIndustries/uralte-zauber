package industries.angelic.uraltezauber.client.input;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.BlockCrystalSource;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** A binding or a draw owns one press, even after the server replaces the wand stack or the player looks away. */
public final class WandBlockUse {

    private static TileEntityLectern target, hovered;
    private static TileEntityArcaneWorkbench bench;
    private static MovingObjectPosition crystal;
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

    private static TileEntityArcaneWorkbench table(Minecraft mc) {
        MovingObjectPosition hit = mc.objectMouseOver;
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mc.theWorld != null
            && mc.theWorld.getTileEntity(hit.blockX, hit.blockY, hit.blockZ) instanceof TileEntityArcaneWorkbench tile
                ? tile
                : null;
    }

    private static boolean aimingAtCrystal(Minecraft mc) {
        MovingObjectPosition hit = mc.objectMouseOver;
        return hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mc.theWorld != null
            && mc.thePlayer != null
            && !mc.thePlayer.isSneaking()
            && BlockCrystalSource.isSource(mc.theWorld.getBlock(hit.blockX, hit.blockY, hit.blockZ));
    }

    static boolean hidesCastMarks() {
        Minecraft mc = Minecraft.getMinecraft();
        return bench != null || table(mc) != null
            || target != null
            || hovered != null
            || aimed(mc) != null
            || crystal != null
            || aimingAtCrystal(mc);
    }

    public static boolean use(Minecraft mc) {
        EntityPlayer player = mc.thePlayer;
        if (player == null) return false;
        if (reader == player) return true;
        ItemStack wand = player.getHeldItem();
        if (wand == null || !(wand.getItem() instanceof WandItem item) || player.isSneaking()) return false;
        TileEntityLectern tile = aimed(mc);
        // A matching wand opens the bookmarked page through normal block activation.
        TileEntityArcaneWorkbench table = table(mc);
        if (tile == null ? table == null && !aimingAtCrystal(mc) : !tile.hasSpell() && !tile.canBind(player, wand))
            return false;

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
        if (tile != null && (tile.busy() || !tile.canBind(player, wand))) return true;
        if (mc.playerController.onPlayerRightClick(
            player,
            mc.theWorld,
            wand,
            hit.blockX,
            hit.blockY,
            hit.blockZ,
            hit.sideHit,
            hit.hitVec)) {
            hotbar = player.inventory.currentItem;
            if (table != null) {
                if (table.assembly.parts() != null && !table.assembly.working()) {
                    bench = table;
                    started = player.ticksExisted;
                    slot = WandData.getSelectedSlot(wand, item.getSpellSlotCount(wand));
                }
                return true;
            }
            if (tile == null) {
                crystal = hit;
                return true;
            }
            target = tile;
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
            bench = null;
            target = null;
            crystal = null;
            reader = null;
            return;
        }
        boolean down = mc.currentScreen == null && mc.gameSettings.keyBindUseItem.getIsKeyPressed();
        if (bench != null) {
            boolean confirmed = bench.assembly.caster() == reader.getEntityId();
            if (!confirmed && (acknowledged || bench.assembly.working() || reader.ticksExisted - started > 20)) {
                bench = null;
            } else if (!down || bench.isInvalid()
                || table(mc) != bench
                || reader.isSneaking()
                || reader.inventory.currentItem != hotbar
                || wand == null
                || !(wand.getItem() instanceof WandItem item)
                || WandData.getSelectedSlot(wand, item.getSpellSlotCount(wand)) != slot) {
                    mc.playerController.onStoppedUsingItem(reader);
                    bench = null;
                } else if (confirmed) acknowledged = true;
        }
        if (crystal != null) {
            MovingObjectPosition hit = mc.objectMouseOver;
            MagicStats stats = MagicStats.get(reader);
            if (!down || !aimingAtCrystal(mc)
                || mc.theWorld.getTileEntity(
                    crystal.blockX,
                    crystal.blockY,
                    crystal.blockZ) instanceof industries.angelic.uraltezauber.common.tile.TileEntityManaWell well
                    && well.remaining() <= 0
                || hit.blockX != crystal.blockX
                || hit.blockY != crystal.blockY
                || hit.blockZ != crystal.blockZ
                || reader.inventory.currentItem != hotbar
                || wand == null
                || !(wand.getItem() instanceof WandItem)
                || stats != null && stats.getReserve() >= stats.getCapacity()) {
                mc.playerController.onStoppedUsingItem(reader);
                crystal = null;
            }
        }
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

    public static boolean tapping(EntityPlayer player) {
        return player != null && player == reader && (crystal != null || bench != null);
    }

    public static boolean pointing(EntityPlayer player) {
        return player != null && player == reader && (target != null || crystal != null || bench != null);
    }

    public static float progress(EntityPlayer player, float partialTicks) {
        if (bench != null && player == reader) return bench.assembly.progress(partialTicks);
        return target != null && pointing(player)
            ? SpellCasting.chargeProgress(player.ticksExisted - started, TileEntityLectern.BIND_TICKS, partialTicks)
            : 0;
    }

    private WandBlockUse() {}
}
