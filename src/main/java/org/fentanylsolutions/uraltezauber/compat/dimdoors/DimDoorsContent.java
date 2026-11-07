package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.GameRegistry;

/** Blocks and spells that exist only alongside Dimensional Doors; registered in preInit. */
public final class DimDoorsContent {

    public static BlockSpectralWarpDoor SPECTRAL_WARP_DOOR;

    public static void register() {
        SPECTRAL_WARP_DOOR = new BlockSpectralWarpDoor();
        GameRegistry.registerBlock(SPECTRAL_WARP_DOOR, null, "spectral_warp_door");
        GameRegistry.registerTileEntity(TileEntitySpectralWarpDoor.class, UralteZauber.MODID + ":spectral_warp_door");
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPECTRAL_WARP_DOOR, new SpectralWarpDoorBehavior());
    }

    private DimDoorsContent() {}
}
