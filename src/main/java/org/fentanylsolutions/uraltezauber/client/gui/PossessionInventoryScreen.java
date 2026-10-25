package org.fentanylsolutions.uraltezauber.client.gui;

import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiScreenHorseInventory;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;

/** The screens for possessed mobs' inventories, apart from the gui handler so dedicated servers never load them. */
public final class PossessionInventoryScreen {

    private PossessionInventoryScreen() {}

    public static Object create(EntityLiving body, IInventory storage, IInventory empty, Container container) {
        GuiContainer gui = body instanceof EntityHorse horse ? new GuiScreenHorseInventory(empty, storage, horse)
            : new GuiChest(empty, storage);
        gui.inventorySlots = container;
        return gui;
    }
}
