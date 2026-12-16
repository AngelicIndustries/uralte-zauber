package industries.angelic.uraltezauber.common.block;

import net.minecraft.block.Block;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import industries.angelic.uraltezauber.common.tile.TileEntityIceStatue;
import industries.angelic.uraltezauber.common.tile.TileEntityMagicLight;
import industries.angelic.uraltezauber.common.tile.TileEntityPetrifiedStatue;
import industries.angelic.uraltezauber.common.tile.TileEntitySnare;
import industries.angelic.uraltezauber.common.tile.TileEntityVanishingCobweb;

public final class ModBlocks {

    public static final Block ARCANE_WORKBENCH = new BlockArcaneWorkbench();
    public static final Block LECTERN = new BlockLectern();
    public static final Block IMBUEMENT_ALTAR = new BlockRitual(true);
    public static final Block RECEPTACLE = new BlockRitual(false);
    public static final Block CRYSTAL_BLOCK = new BlockCrystal();
    public static final Block CRYSTAL_FLOWER = new BlockCrystalFlower();
    public static final Block CRYSTAL_FLOWER_POT = new BlockCrystalFlowerPot();
    public static final Block MANA_WELL = new BlockManaWell();
    public static final Block RAW_CRYSTAL = new BlockRawCrystal();
    public static final Block CRYSTAL_ORE = new BlockCrystalOre();
    public static final Block LEGACY_ICE_STATUE = new BlockLegacyIceStatue();
    public static final Block MAGIC_LIGHT = new BlockMagicLight();
    public static final Block PETRIFIED_STONE = new BlockPetrifiedStone();
    public static final Block SNARE = new BlockSnare();
    public static final Block TRANSPORTATION_STONE = new BlockTransportationStone();
    public static final Block VANISHING_COBWEB = new BlockVanishingCobweb();
    public static final Block SPECTRAL_BLOCK = new BlockTemporaryMagic(true);
    public static final Block DRY_FROSTED_ICE = new BlockTemporaryMagic(false);
    public static final Block FROSTED_PATH = new BlockTransientIce(true);
    public static final Block PERMAFROST = new BlockTransientIce(false);
    public static final Block OBSIDIAN_CRUST = new BlockObsidianCrust();
    public static final Block THORNS = new BlockThorns();

    private static boolean registered;

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber blocks are already registered");
        }
        registered = true;
        GameRegistry.registerBlock(ARCANE_WORKBENCH, "arcane_workbench");
        GameRegistry.registerBlock(LECTERN, "lectern");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityLectern.class,
            "uraltezauber:lectern");
        GameRegistry.registerBlock(IMBUEMENT_ALTAR, "imbuement_altar");
        GameRegistry.registerBlock(RECEPTACLE, "receptacle");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityImbuementAltar.class,
            "uraltezauber:imbuement_altar");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityReceptacle.class,
            "uraltezauber:receptacle");
        GameRegistry.registerBlock(CRYSTAL_BLOCK, ItemBlockCrystal.class, "crystal_block");
        GameRegistry.registerBlock(CRYSTAL_FLOWER, ItemBlockCrystalFlower.class, "crystal_flower");
        GameRegistry.registerBlock(CRYSTAL_FLOWER_POT, null, "crystal_flower_pot");
        GameRegistry.registerBlock(CRYSTAL_ORE, "crystal_ore");
        GameRegistry.registerBlock(MANA_WELL, "mana_well");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityManaWell.class,
            "uraltezauber:mana_well");
        GameRegistry.registerBlock(RAW_CRYSTAL, null, "raw_crystal");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal.class,
            "uraltezauber:raw_crystal");
        GameRegistry.registerBlock(LEGACY_ICE_STATUE, null, "ice_statue");
        GameRegistry.registerBlock(MAGIC_LIGHT, null, "magic_light");
        GameRegistry.registerBlock(PETRIFIED_STONE, null, "petrified_stone");
        GameRegistry.registerBlock(SNARE, "snare");
        GameRegistry.registerBlock(TRANSPORTATION_STONE, ItemBlockTransportationStone.class, "transportation_stone");
        GameRegistry.registerBlock(VANISHING_COBWEB, null, "vanishing_cobweb");
        GameRegistry.registerBlock(SPECTRAL_BLOCK, null, "spectral_block");
        GameRegistry.registerBlock(DRY_FROSTED_ICE, null, "dry_frosted_ice");
        GameRegistry.registerBlock(FROSTED_PATH, null, "frosted_path");
        GameRegistry.registerBlock(PERMAFROST, null, "permafrost");
        GameRegistry.registerBlock(OBSIDIAN_CRUST, null, "obsidian_crust");
        GameRegistry.registerBlock(THORNS, null, "thorns");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityThorns.class,
            "uraltezauber:thorns");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityTransientIce.class,
            "uraltezauber:transient_ice");
        GameRegistry.registerTileEntity(
            industries.angelic.uraltezauber.common.tile.TileEntityObsidianCrust.class,
            "uraltezauber:obsidian_crust");
        GameRegistry.registerTileEntity(TileEntityExpiringSpellBlock.class, "uraltezauber:temporary_magic_block");
        GameRegistry.registerTileEntity(TileEntityArcaneWorkbench.class, "uraltezauber:arcane_workbench");
        GameRegistry.registerTileEntity(TileEntityIceStatue.class, "uraltezauber:ice_statue");
        GameRegistry.registerTileEntity(TileEntityMagicLight.class, "uraltezauber:magic_light");
        GameRegistry.registerTileEntity(TileEntityPetrifiedStatue.class, "uraltezauber:petrified_stone");
        GameRegistry.registerTileEntity(TileEntitySnare.class, "uraltezauber:snare");
        GameRegistry.registerTileEntity(TileEntityVanishingCobweb.class, "uraltezauber:vanishing_cobweb");
    }

    private ModBlocks() {}
}
