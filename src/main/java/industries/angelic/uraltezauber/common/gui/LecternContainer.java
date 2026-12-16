package industries.angelic.uraltezauber.common.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** Read-only vanilla books. The page is shared by all readers and drives the comparator. */
public final class LecternContainer extends Container {

    public static final int GUI_ID = 2;
    public static final int PREVIOUS = 1, NEXT = 2, TAKE = 3;
    public final TileEntityLectern lectern;
    public final ItemStack book;

    public static LecternContainer at(World world, int x, int y, int z) {
        if (world.getTileEntity(x, y, z) instanceof TileEntityLectern tile && tile.hasBook()
            && !tile.hasSpell()
            && !tile.hasJournal()) {
            return new LecternContainer(tile);
        }
        return null;
    }

    private LecternContainer(TileEntityLectern lectern) {
        this.lectern = lectern;
        book = lectern.getStack();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !lectern.isInvalid() && player.worldObj == lectern.getWorldObj()
            && player.getDistanceSq(lectern.xCoord + .5, lectern.yCoord + .5, lectern.zCoord + .5) <= 64
            && ItemStack.areItemStacksEqual(book, lectern.getStack());
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int action) {
        if (player.worldObj.isRemote || !canInteractWith(player)) return false;
        if (action == TAKE && player.capabilities.allowEdit) {
            lectern.takeBook(player);
            player.closeScreen();
        } else if (action == PREVIOUS || action == NEXT) {
            lectern.turn(action == NEXT ? 1 : -1);
        } else return false;
        return true;
    }

    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
        return null;
    }
}
