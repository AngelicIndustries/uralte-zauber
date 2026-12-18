package industries.angelic.uraltezauber.common.recipe;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

public final class ModRecipes {

    private static boolean registered;

    /** Upgrade a looted part. The wand itself still has to be fused on the workbench. */
    public static void registerRareParts() {
        upgrade(WandMaterial.STAR, WandMaterial.GOLD, Items.nether_star);
        upgrade(WandMaterial.STARFIRE, WandMaterial.DIAMOND, Items.nether_star);
        upgrade(WandMaterial.VALKYRIE, WandMaterial.IRON, GameRegistry.findItem("aether_legacy", "valkyrie_ingot"));
        upgrade(WandMaterial.FIERY, WandMaterial.DIAMOND, GameRegistry.findItem("TwilightForest", "item.fieryIngot"));
        upgrade(WandMaterial.FINALITY, WandMaterial.DIAMOND, GameRegistry.findItem("dimdoors", "Fabric of Finality"));
    }

    private static void upgrade(WandMaterial result, WandMaterial base, Item treasure) {
        if (treasure != null)
            GameRegistry.addShapelessRecipe(result.stack(SpellElement.MAGIC), base.stack(SpellElement.MAGIC), treasure);
    }

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber recipes are already registered");
        }
        registered = true;

        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.LECTERN),
                "SSS",
                " B ",
                " S ",
                'S',
                "slabWood",
                'B',
                Blocks.bookshelf));

        GameRegistry.addShapelessRecipe(new ItemStack(ModItems.BLANK_SCROLL), Items.paper, Items.string);
        GameRegistry.addShapelessRecipe(
            new ItemStack(ModItems.FIREBOMB, 3),
            Items.blaze_powder,
            Items.blaze_powder,
            Items.glass_bottle,
            Items.gunpowder);
        GameRegistry.addShapelessRecipe(
            new ItemStack(ModItems.POISON_BOMB, 3),
            Items.spider_eye,
            Items.spider_eye,
            Items.glass_bottle,
            Items.gunpowder);
        GameRegistry.addShapelessRecipe(
            new ItemStack(ModItems.SPARK_BOMB, 3),
            ModItems.MAGIC_CRYSTAL.createStack(SpellElement.LIGHTNING),
            ModItems.MAGIC_CRYSTAL.createStack(SpellElement.LIGHTNING),
            Items.glass_bottle,
            Items.gunpowder);
        for (SpellElement element : SpellElement.values()) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    WandParts.starter(element)
                        .fused(),
                    "  C",
                    " S ",
                    "G  ",
                    'C',
                    ModItems.MAGIC_CRYSTAL.createStack(element),
                    'S',
                    "stickWood",
                    'G',
                    "nuggetGold"));
        }
        registerCrystalStorage();
        registerTransportationStone();
        registerWizardArmour();
        GameRegistry
            .addRecipe(new ItemStack(ModBlocks.RECEPTACLE), "GPG", " G ", 'G', Items.gold_ingot, 'P', Items.flower_pot);
        GameRegistry.addSmelting(ModBlocks.CRYSTAL_ORE, ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC), 0.5F);
        GameRegistry.addShapelessRecipe(
            new ItemStack(ModItems.CRYSTAL_SHARD, 9),
            ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC));
        GameRegistry.addShapelessRecipe(
            ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC),
            new ItemStack(ModBlocks.CRYSTAL_FLOWER));
    }

    private static void registerWizardArmour() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModItems.MAGIC_SILK, 2),
                " S ",
                "SCS",
                " S ",
                'S',
                Items.string,
                'C',
                new ItemStack(ModItems.MAGIC_CRYSTAL, 1, OreDictionary.WILDCARD_VALUE)));
        GameRegistry.addRecipe(new WizardArmourRecipe(ModItems.WIZARD_HAT, "SSS", "S S", 'S', ModItems.MAGIC_SILK));
        GameRegistry
            .addRecipe(new WizardArmourRecipe(ModItems.WIZARD_ROBE, "S S", "SSS", "SSS", 'S', ModItems.MAGIC_SILK));
        GameRegistry
            .addRecipe(new WizardArmourRecipe(ModItems.WIZARD_LEGGINGS, "SSS", "S S", "S S", 'S', ModItems.MAGIC_SILK));
        GameRegistry.addRecipe(new WizardArmourRecipe(ModItems.WIZARD_BOOTS, "S S", "S S", 'S', ModItems.MAGIC_SILK));
    }

    private static void registerCrystalStorage() {
        for (SpellElement element : SpellElement.values()) {
            int metadata = ItemMagicCrystal.metadataFor(element);
            ItemStack crystal = ModItems.MAGIC_CRYSTAL.createStack(element);
            GameRegistry
                .addRecipe(new ItemStack(ModBlocks.CRYSTAL_BLOCK, 1, metadata), "CCC", "CCC", "CCC", 'C', crystal);
            GameRegistry.addShapelessRecipe(
                new ItemStack(ModItems.MAGIC_CRYSTAL, 9, metadata),
                new ItemStack(ModBlocks.CRYSTAL_BLOCK, 1, metadata));
        }
    }

    private static void registerTransportationStone() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(ModBlocks.TRANSPORTATION_STONE, 2),
                " S ",
                "SCS",
                " S ",
                'S',
                "stone",
                'C',
                new ItemStack(ModItems.MAGIC_CRYSTAL, 1, OreDictionary.WILDCARD_VALUE)));
    }

    private ModRecipes() {}
}
