package org.fentanylsolutions.uraltezauber.compat.dimdoors;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.UralteZauberAPI;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.GameRegistry;

/** Blocks and spells that exist only alongside Dimensional Doors; registered in preInit. */
public final class DimDoorsContent {

    public static BlockSpectralWarpDoor SPECTRAL_WARP_DOOR;
    public static BlockSpectralPocketDoor SPECTRAL_POCKET_DOOR;

    public static void register() {
        SPECTRAL_WARP_DOOR = new BlockSpectralWarpDoor();
        GameRegistry.registerBlock(SPECTRAL_WARP_DOOR, null, "spectral_warp_door");
        SPECTRAL_POCKET_DOOR = new BlockSpectralPocketDoor();
        GameRegistry.registerBlock(SPECTRAL_POCKET_DOOR, null, "spectral_pocket_door");
        GameRegistry.registerTileEntityWithAlternatives(
            TileEntitySpectralDoor.class,
            UralteZauber.MODID + ":spectral_door",
            UralteZauber.MODID + ":spectral_warp_door");
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPECTRAL_WARP_DOOR, new SpectralWarpDoorBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.SPECTRAL_POCKET_DOOR, new SpectralPocketDoorBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.CLEANSE_RIFT, new CleanseRiftBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.STABILIZE_RIFT, new StabilizeRiftBehavior());
        UralteZauberAPI.registerSpellBehavior(SpellIds.RIFT_WORMHOLE, new RiftWormholeBehavior());
    }

    private DimDoorsContent() {}
}
