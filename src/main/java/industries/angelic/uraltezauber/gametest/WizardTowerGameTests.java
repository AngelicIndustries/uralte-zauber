package industries.angelic.uraltezauber.gametest;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellBookPool;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.common.world.WizardTowerGenerator;

public final class WizardTowerGameTests {

    private WizardTowerGameTests() {}

    @GameTest(description = "A tower only builds on a clear site and offers a novice spell on its lectern")
    public static void study(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        openSky(t, x, y, z);
        t.setBlock(1, 13, 1, Blocks.chest);
        t.cleanup(() -> t.setBlock(1, 13, 1, Blocks.air));
        t.check(!WizardTowerGenerator.placeFromCommand(t.world(), x, y, z, 0, 4), "blocked by the upper chest");
        t.check(
            t.world()
                .isAirBlock(x, y, z)
                && t.world()
                    .getBlock(x + 1, y + 13, z + 1) == Blocks.chest,
            "site left intact");
        t.setBlock(1, 13, 1, Blocks.air);
        t.setBlock(-1, -1, 1, Blocks.air);
        t.cleanup(() -> t.fill(-6, 10, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air));
        TestPlayer mage = t.player("Visitor", 0, -10)
            .lookAt(t.x(0), t.y(0), t.z(0));
        new CommandMagic().processCommand(mage.entity(), new String[] { "tower", "chest_1" });
        t.check(
            t.world()
                .getBlock(x - 1, y - 1, z + 1) == Blocks.cobblestone,
            "foundation reached ground");
        t.check(
            t.world()
                .getBlock(x, y + 1, z - 2) == Blocks.wooden_door,
            "door faces visitor");
        t.check(
            t.world()
                .getTileEntity(x + 2, y + 14, z - 1) instanceof TileEntityChest,
            "chest in the bookcase");
        TileEntityLectern desk = (TileEntityLectern) t.world()
            .getTileEntity(x, y + 12, z - 1);
        ItemStack book = desk.getStack();
        t.check(book != null && book.getItem() == ModItems.SPELL_BOOK, "book on the lectern");
        ResourceLocation id = ModItems.SPELL_BOOK.getSpellId(book);
        var spell = SpellDataManager.current()
            .get(id);
        t.check(
            !id.equals(WandData.DEFAULT_SPELL) && SpellBookPool.isTreasure(spell)
                && spell.getTier() == SpellTier.NOVICE,
            "a new spell for a novice wand");
        t.check(
            !WizardTowerGenerator.placeFromCommand(t.world(), x, y, z, 2, 4) && t.world()
                .getBlock(x, y + 12, z - 1) == ModBlocks.LECTERN,
            "cannot build over an existing tower");
        t.sequence()
            .succeed();
    }

    private static void openSky(TestContext t, int x, int y, int z) {
        // A debug arena may have a roof of its own beyond the ten blocks cleared by the harness.
        for (int u = -6; u <= 6; u++)
            for (int v = -6; v <= 6; v++) for (int h = 10; h <= WizardTowerGenerator.HEIGHT; h++) t.check(
                t.world()
                    .isAirBlock(x + u, y + h, z + v),
                "needs open sky");
    }

    @GameTest(description = "A hillside tower adapts to the high side, rotates the entrance and refuses a built site")
    public static void hillside(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        openSky(t, x, y, z);
        t.setBlock(1, -1, 1, Blocks.planks);
        t.check(!WizardTowerGenerator.placeNaturally(t.world(), x, z, 1), "kept off the artificial floor");
        t.setBlock(1, -1, 1, Blocks.grass);
        t.fill(-4, 0, -4, -1, 0, 4, Blocks.grass);
        t.cleanup(() -> t.fill(-6, 10, -6, 6, WizardTowerGenerator.HEIGHT, 6, Blocks.air));
        t.check(WizardTowerGenerator.placeNaturally(t.world(), x, z, 1), "found the hillside");
        t.check(
            t.world()
                .getBlock(x + 2, y + 2, z) == Blocks.wooden_door,
            "east-facing door");
        t.check(
            t.world()
                .getBlock(x + 4, y, z) == Blocks.stone_brick_stairs,
            "extra step down to the path");
        boolean found = false;
        for (int h : new int[] { 8, 12, 16 }) {
            if (t.world()
                .getBlock(x + 1, y + 1 + h, z) == ModBlocks.LECTERN)
                found = t.world()
                    .getBlockMetadata(x + 1, y + 1 + h, z) == 3;
        }
        t.check(found, "lectern faces into the room");
        t.sequence()
            .succeed();
    }

    @GameTest(
        description = "All seven Redux layouts rotate their doors, light the entrance and keep the correct chest count")
    public static void variants(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        openSky(t, x, y, z);
        t.cleanup(() -> t.fill(-6, 10, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air));
        int[] dx = { 0, 1, 0, -1 }, dz = { -1, 0, 1, 0 };
        Block sprouts = GameRegistry.findBlock("biomic", "ru_tinted_plants");
        if (sprouts == null) sprouts = Blocks.tallgrass;
        t.fill(-4, -1, -4, 4, -1, 4, Blocks.grass);
        for (int trial = 0; trial < 4 * WizardTowerGenerator.VARIANTS.size(); trial++) {
            int i = trial / 4, facing = trial % 4, a = dx[facing], b = dz[facing];
            String name = WizardTowerGenerator.VARIANTS.get(i);
            t.setBlock(3 * a, 0, 3 * b, sprouts);
            t.setBlock(2 * a + b, 0, 2 * b - a, sprouts);
            t.setBlock(-2 * a - b, 0, -2 * b + a, sprouts);
            t.setBlock(-2 * a - 2 * b, 0, -2 * b + 2 * a, sprouts);
            t.setBlock(4 * a, 0, 4 * b, Blocks.tallgrass);
            t.check(WizardTowerGenerator.placeFromCommand(t.world(), x, y, z, facing, i), "placed " + name);
            t.check(
                t.world()
                    .getBlock(x + 2 * a, y + 1, z + 2 * b) == Blocks.wooden_door,
                "rotated door " + name);
            t.check(
                t.world()
                    .getBlock(x + 3 * a - b, y + 2, z + 3 * b + a) == Blocks.torch,
                "attached torch " + name);
            int chests = 0, desks = 0;
            for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) for (int h = 8; h <= 18; h++) {
                if (t.world()
                    .getTileEntity(x + u, y + h, z + v) instanceof TileEntityChest chest) {
                    chests++;
                    t.check(
                        t.world()
                            .isAirBlock(x + u, y + h + 1, z + v),
                        "chest can open " + name);
                    for (int slot = 0; slot < chest.getSizeInventory(); slot++)
                        chest.setInventorySlotContents(slot, null);
                }
                if (t.world()
                    .getTileEntity(x + u, y + h, z + v) instanceof TileEntityLectern lectern) {
                    desks++;
                    t.check(lectern.hasBook(), "book present " + name);
                    lectern.setStack(null);
                }
            }
            t.check(chests == (name.startsWith("chest") ? 1 : 0) && desks == 1, "furniture " + name);
            t.fill(-6, 0, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air);
        }
        t.sequence()
            .succeed();
    }
}
