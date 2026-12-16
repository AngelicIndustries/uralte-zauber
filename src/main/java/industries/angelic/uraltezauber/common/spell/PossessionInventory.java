package industries.angelic.uraltezauber.common.spell;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.ContainerHorseInventory;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import cpw.mods.fml.common.network.IGuiHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import industries.angelic.uraltezauber.client.gui.PossessionInventoryScreen;
import industries.angelic.uraltezauber.common.gui.JournalContainer;
import industries.angelic.uraltezauber.common.gui.LecternContainer;
import industries.angelic.uraltezauber.mixininterfaces.IPossessionHorse;

/** Uses existing horse/chest screens only for mobs which really own an inventory. Never exposes caster items. */
public final class PossessionInventory {

    public static IInventory storage(EntityLiving body) {
        if (body instanceof IPossessionHorse horse) return horse.uraltezauber$inventory();
        if (body instanceof IInventory inventory && inventory.getSizeInventory() >= 9
            && inventory.getSizeInventory() <= 54
            && inventory.getSizeInventory() % 9 == 0) return inventory;
        return null;
    }

    public static boolean isOpen(EntityPlayer player) {
        return player.openContainer instanceof NativeInventory;
    }

    private static IInventory emptyPlayerSlots() {
        // Vanilla layouts have a lower player-inventory area. Keep it empty and locked instead of leaking the
        // distant caster's items or manufacturing storage the mob does not have.
        return new InventoryBasic("", true, 36) {

            @Override
            public boolean isItemValidForSlot(int slot, ItemStack stack) {
                return false;
            }
        };
    }

    private static Container container(EntityLiving body, IInventory storage, IInventory empty) {
        return body instanceof EntityHorse horse ? new HorseContainer(horse, storage, empty)
            : new ChestContainer(body, storage, empty);
    }

    public static void init() {
        NetworkRegistry.INSTANCE.registerGuiHandler(Possession.mod(), new IGuiHandler() {

            public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
                if (id == JournalContainer.GUI_ID) return JournalContainer.at(player, world, x, y, z);
                if (id == LecternContainer.GUI_ID) return LecternContainer.at(world, x, y, z);
                var body = Possession.body(player);
                var storage = body == null ? null : storage(body);
                return id == 1 && storage != null && body.getEntityId() == x
                    ? container(body, storage, emptyPlayerSlots())
                    : null;
            }

            public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
                if (id == JournalContainer.GUI_ID) {
                    JournalContainer reading = JournalContainer.at(player, world, x, y, z);
                    return reading == null ? null
                        : new industries.angelic.uraltezauber.client.gui.GuiArcaneJournal(reading);
                }
                if (id == LecternContainer.GUI_ID) {
                    LecternContainer reading = LecternContainer.at(world, x, y, z);
                    return reading == null ? null : new industries.angelic.uraltezauber.client.gui.GuiLectern(reading);
                }
                var body = Possession.body(player);
                var storage = body == null ? null : storage(body);
                if (id != 1 || storage == null || body.getEntityId() != x || y < 2 || y > 54) return null;
                // Like vanilla's open-window packet, use the server's slot count and a client-side mirror.
                // A tracked horse's local horseChest can still have two slots even when it is chested.
                storage = new InventoryBasic(storage.getInventoryName(), storage.hasCustomInventoryName(), y);
                var empty = emptyPlayerSlots();
                return PossessionInventoryScreen.create(body, storage, empty, container(body, storage, empty));
            }
        });
    }

    private interface NativeInventory {
    }

    private static boolean allowed(EntityPlayer player, EntityLiving body) {
        return body.isEntityAlive() && Possession.body(player) == body;
    }

    private static boolean clickAllowed(int slot, int mode, IInventory storage) {
        // Native hotbar-swap/drop shortcuts act on the real player. Only allow ordinary clicks in mob slots.
        return mode == 0 && slot >= 0 && slot < storage.getSizeInventory();
    }

    private static void returnCursor(EntityPlayer player, EntityLiving body, IInventory storage, Container container) {
        var cursor = player.inventory.getItemStack();
        player.inventory.setItemStack(null);
        if (player.worldObj.isRemote || cursor == null) return;
        for (int i = 0; i < storage.getSizeInventory() && cursor.stackSize > 0; i++) {
            var slot = container.getSlot(i);
            if (!slot.getHasStack() && slot.isItemValid(cursor))
                slot.putStack(cursor.splitStack(Math.min(cursor.stackSize, slot.getSlotStackLimit())));
        }
        if (cursor.stackSize > 0) body.entityDropItem(cursor, 0);
    }

    private static final class HorseContainer extends ContainerHorseInventory implements NativeInventory {

        private final EntityHorse body;
        private final IInventory storage;

        HorseContainer(EntityHorse body, IInventory storage, IInventory empty) {
            super(empty, storage, body);
            this.body = body;
            this.storage = storage;
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return allowed(player, body);
        }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
            return null;
        }

        @Override
        public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
            return clickAllowed(slot, mode, storage) && canInteractWith(player)
                ? super.slotClick(slot, button, mode, player)
                : null;
        }

        @Override
        public void onContainerClosed(EntityPlayer player) {
            returnCursor(player, body, storage, this);
            super.onContainerClosed(player);
        }
    }

    private static final class ChestContainer extends ContainerChest implements NativeInventory {

        private final EntityLiving body;
        private final IInventory storage;

        ChestContainer(EntityLiving body, IInventory storage, IInventory empty) {
            super(empty, storage);
            this.body = body;
            this.storage = storage;
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return allowed(player, body);
        }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
            return null;
        }

        @Override
        public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
            return clickAllowed(slot, mode, storage) && canInteractWith(player)
                ? super.slotClick(slot, button, mode, player)
                : null;
        }

        @Override
        public void onContainerClosed(EntityPlayer player) {
            returnCursor(player, body, storage, this);
            super.onContainerClosed(player);
        }
    }

    private PossessionInventory() {}
}
