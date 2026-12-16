package industries.angelic.uraltezauber.gametest;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ContainerPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class CrystalGameTests {

    private CrystalGameTests() {}

    @Desugar
    private record Site(World world, int x, int y, int z) {

        Site(TestContext t) {
            this(t.world(), MathHelper.floor_double(t.x(0)), (int) t.y(0), MathHelper.floor_double(t.z(0)));
        }

        void tap(TestContext t, TestPlayer mage) {
            mage.lookAt(x + .5, y + .35, z + .5);
            t.check(
                world.getBlock(x, y, z)
                    .onBlockActivated(world, x, y, z, mage.entity(), 1, .5F, 1, .5F),
                "wand click consumed");
        }

        TileEntityRawCrystal crystal() {
            return (TileEntityRawCrystal) world.getTileEntity(x, y, z);
        }

        int shards() {
            int total = 0;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 1, y - 1, z - 1, x + 2, y + 2, z + 2);
            for (Object o : world.getEntitiesWithinAABB(EntityItem.class, box)) {
                ItemStack stack = ((EntityItem) o).getEntityItem();
                if (stack.getItem() == ModItems.CRYSTAL_SHARD) total += stack.stackSize;
            }
            return total;
        }
    }

    private static MagicStats prepare(TestPlayer mage, double rate) {
        mage.hold(0, new ItemStack(ModItems.NOVICE_WAND));
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.setCapacity(200);
        stats.setReserve(0);
        stats.setInflux(rate);
        return stats;
    }

    @GameTest(description = "A placed crystal shares the influx limit, survives release and stops at a full reserve")
    public static void placed(TestContext t) {
        Site site = new Site(t);
        ItemStack stack = ModItems.MAGIC_CRYSTAL.createStack(SpellElement.FIRE);
        TestPlayer mage = t.player("Draw", 0, 2)
            .hold(0, stack);
        t.check(
            ModItems.MAGIC_CRYSTAL
                .onItemUse(stack, mage.entity(), site.world, site.x, site.y - 1, site.z, 1, .5F, 1, .5F),
            "placed on solid ground");
        t.check(stack.stackSize == 0, "one crystal placed");
        int meta = site.world.getBlockMetadata(site.x, site.y, site.z);
        t.check(meta == stack.getItemDamage() && ModBlocks.RAW_CRYSTAL.damageDropped(meta) == meta, "element kept");
        MagicStats stats = prepare(mage, 1);
        site.tap(t, mage);
        double[] left = new double[1];
        t.sequence()
            .waitUntil(
                "drawing",
                () -> site.crystal()
                    .remaining() < GameplayConfig.manaPerMagicCrystal,
                8)
            .then(() -> { stats.setReserve(0); })
            .waitTicks(3)
            .then(() -> {
                t.checkNear(3, stats.getReserve(), "all sources share one influx");
                mage.entity()
                    .stopUsingItem();
                left[0] = site.crystal()
                    .remaining();
            })
            .waitTicks(3)
            .then(() -> {
                t.checkNear(
                    left[0],
                    site.crystal()
                        .remaining(),
                    "release stopped the transfer");
                NBTTagCompound tag = new NBTTagCompound();
                site.crystal()
                    .writeToNBT(tag);
                TileEntityRawCrystal loaded = new TileEntityRawCrystal();
                loaded.readFromNBT(tag);
                t.checkNear(left[0], loaded.remaining(), "remaining mana survives reload");
                stats.setReserve(stats.getCapacity() - .25);
                site.tap(t, mage);
            })
            .waitTicks(2)
            .then(() -> {
                t.checkNear(stats.getCapacity(), stats.getReserve(), "reserve filled");
                t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "wand lowered");
                t.checkBetween(
                    left[0] - .251,
                    left[0],
                    site.crystal()
                        .remaining(),
                    "no overflow lost");
                site.world.func_147480_a(site.x, site.y, site.z, true);
                t.check(site.shards() == 1, "a partial crystal cannot be mined back into a fresh one");
            })
            .succeed();
    }

    @GameTest(description = "An elemental block retains its colour and crack stage, and yields a single shard")
    public static void block(TestContext t) {
        Site site = new Site(t);
        int fire = ItemMagicCrystal.metadataFor(SpellElement.FIRE);
        Block block = ModBlocks.CRYSTAL_BLOCK;
        site.world.setBlock(site.x, site.y, site.z, block, fire, 3);
        t.check(
            block.getItemDropped(fire, site.world.rand, 0) == Item.getItemFromBlock(block)
                && block.damageDropped(fire) == fire,
            "intact block drops normally");
        TestPlayer mage = t.player("Gem", 0, 2);
        double capacity = GameplayConfig.manaPerMagicCrystal * 9D;
        MagicStats stats = prepare(mage, capacity / 10);
        stats.setCapacity(capacity);
        site.tap(t, mage);
        t.sequence()
            .waitUntil(
                "visible cracks",
                () -> site.crystal() != null && site.crystal()
                    .stage() >= 4,
                9)
            .then(() -> {
                mage.entity()
                    .stopUsingItem();
                t.checkBetween(
                    capacity,
                    capacity + .5,
                    stats.getReserve() + site.crystal()
                        .remaining(),
                    "nine crystals and ambient recovery");
                t.check(block.getDamageValue(site.world, site.x, site.y, site.z) == fire, "element preserved");
            })
            .waitTicks(4)
            .then(() -> {
                TileEntityRawCrystal tile = site.crystal();
                NBTTagCompound tag = new NBTTagCompound();
                tile.writeToNBT(tag);
                TileEntityRawCrystal loaded = new TileEntityRawCrystal();
                loaded.readFromNBT(tag);
                t.check(tile.stage() >= 4 && tile.stage() == loaded.stage(), "cracks survive release and reload");
                site.world.func_147480_a(site.x, site.y, site.z, true);
                t.check(site.shards() == 1, "one shard from the entire block");
            })
            .succeed();
    }

    @GameTest(description = "A flower yields one crystal in the crafting grid")
    public static void flowerRecipe(TestContext t) {
        ContainerPlayer inventory = (ContainerPlayer) t.player("Florist", 0, 2)
            .entity().inventoryContainer;
        inventory.craftMatrix.setInventorySlotContents(0, new ItemStack(ModBlocks.CRYSTAL_FLOWER));
        t.check(
            ItemStack.areItemStacksEqual(
                ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC),
                inventory.craftResult.getStackInSlot(0)),
            "one neutral crystal");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "A tapped flower holds one crystal and loses its intact drop if uprooted")
    public static void flower(TestContext t) {
        Site site = new Site(t);
        t.setBlock(0, -1, 0, Blocks.grass);
        t.setBlock(0, 0, 0, ModBlocks.CRYSTAL_FLOWER);
        TestPlayer mage = t.player("Petal", 0, 2);
        MagicStats stats = prepare(mage, 3);
        site.tap(t, mage);
        t.sequence()
            .waitUntil("flower opened", () -> site.crystal() != null, 4)
            .then(() -> {
                t.checkBetween(
                    0,
                    .2,
                    stats.getReserve() + site.crystal()
                        .remaining() - GameplayConfig.manaPerMagicCrystal,
                    "one crystal and ambient recovery");
                site.world.setBlockToAir(site.x, site.y - 1, site.z);
                t.check(site.world.isAirBlock(site.x, site.y, site.z) && site.shards() == 1, "uprooted once");
                t.setBlock(0, -1, 0, Blocks.grass);
            })
            .waitTicks(2)
            .then(
                () -> t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "source lost"))
            .succeed();
    }

    @GameTest(description = "The flower wilts as it drains and disappears without a shard at the last draw")
    public static void wither(TestContext t) {
        Site site = new Site(t);
        t.setBlock(0, -1, 0, Blocks.grass);
        t.setBlock(0, 0, 0, ModBlocks.CRYSTAL_FLOWER);
        TestPlayer mage = t.player("Bloom", 0, 2);
        MagicStats stats = prepare(mage, 20);
        site.tap(t, mage);
        t.sequence()
            .waitUntil(
                "flower wilting",
                () -> site.crystal() != null && site.crystal()
                    .stage() >= 4,
                9)
            .then(
                () -> t.check(
                    site.crystal()
                        .fraction() <= .6,
                    "partly drained"))
            .waitUntil("flower gone", () -> site.world.isAirBlock(site.x, site.y, site.z), 10)
            .then(() -> {
                t.check(site.shards() == 0, "no shard from tapping");
                t.checkBetween(
                    GameplayConfig.manaPerMagicCrystal,
                    GameplayConfig.manaPerMagicCrystal + .5,
                    stats.getReserve(),
                    "one crystal and ambient recovery");
            })
            .succeed();
    }

    @GameTest(description = "Two players share one ore deposit, which crumbles without dropping a shard")
    public static void ore(TestContext t) {
        Site site = new Site(t);
        t.setBlock(0, 0, 0, ModBlocks.CRYSTAL_ORE);
        TestPlayer first = t.player("First", 0, 2), second = t.player("Second", 0, -2);
        MagicStats a = prepare(first, 30), b = prepare(second, 30);
        t.check(site.crystal() == null, "natural ore has no tile");
        site.tap(t, first);
        site.tap(t, second);
        t.sequence()
            .waitUntil("ore consumed", () -> site.world.isAirBlock(site.x, site.y, site.z), 8)
            .then(() -> {
                t.check(a.getReserve() > 0 && b.getReserve() > 0, "both drew");
                t.checkBetween(
                    GameplayConfig.manaPerMagicCrystal,
                    GameplayConfig.manaPerMagicCrystal + .5,
                    a.getReserve() + b.getReserve(),
                    "one shared supply plus ambient recovery");
                t.check(site.shards() == 0, "tapping to depletion leaves no shard");
            })
            .waitTicks(1)
            .then(
                () -> t.check(
                    !first.entity()
                        .isUsingItem()
                        && !second.entity()
                            .isUsingItem(),
                    "both stopped"))
            .succeed();
    }

    @GameTest(description = "A full reserve or a denied edit leaves ore untouched, looking away interrupts a draw")
    public static void interrupted(TestContext t) {
        Site site = new Site(t);
        t.setBlock(0, 0, 0, ModBlocks.CRYSTAL_ORE);
        TestPlayer mage = t.player("Aim", 0, 2);
        MagicStats stats = prepare(mage, 1);
        stats.setReserve(stats.getCapacity());
        site.tap(t, mage);
        t.check(
            !mage.entity()
                .isUsingItem(),
            "full");
        stats.setReserve(0);
        mage.entity().capabilities.allowEdit = false;
        site.tap(t, mage);
        t.check(
            !mage.entity()
                .isUsingItem() && site.crystal() == null,
            "protected");
        mage.entity().capabilities.allowEdit = true;
        site.tap(t, mage);
        t.sequence()
            .waitUntil("ore opened", () -> site.crystal() != null, 4)
            .then(() -> {
                Block ore = ModBlocks.CRYSTAL_ORE;
                int meta = site.world.getBlockMetadata(site.x, site.y, site.z);
                t.check(!ore.canSilkHarvest(site.world, mage.entity(), site.x, site.y, site.z, meta), "no silk reset");
                t.check(ore.quantityDropped(meta, 3, site.world.rand) == 1, "fortune cannot multiply shards");
                mage.lookAt(t.x(4), t.y(1), t.z(2));
            })
            .waitTicks(2)
            .then(
                () -> t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "looking away ended the draw"))
            .succeed();
    }
}
