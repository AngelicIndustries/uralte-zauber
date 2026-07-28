package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.Block;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModBlocks {

    public static final Block ARCANE_WORKBENCH = new BlockArcaneWorkbench();

    private static boolean registered;

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber blocks are already registered");
        }
        registered = true;
        GameRegistry.registerBlock(ARCANE_WORKBENCH, "arcane_workbench");
        GameRegistry.registerTileEntity(TileEntityArcaneWorkbench.class, "uraltezauber:arcane_workbench");
    }

    private ModBlocks() {}
}
