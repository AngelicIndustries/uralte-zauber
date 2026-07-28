package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.item.Item;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModItems {

    public static final Item NOVICE_WAND = new ItemNoviceWand();

    private static boolean registered;

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber items are already registered");
        }
        registered = true;
        GameRegistry.registerItem(NOVICE_WAND, "novice_wand");
    }

    private ModItems() {}
}
