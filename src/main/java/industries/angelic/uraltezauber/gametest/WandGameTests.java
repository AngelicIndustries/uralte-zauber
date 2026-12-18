package industries.angelic.uraltezauber.gametest;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.event.SpellDiscoverEvent;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.WandAssembly;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;

public final class WandGameTests {

    private WandGameTests() {}

    @GameTest(description = "Only the first wand uses a crafting grid")
    public static void starter(TestContext t) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        grid.setInventorySlotContents(4, new ItemStack(Items.stick));
        grid.setInventorySlotContents(6, new ItemStack(Items.gold_nugget));
        for (SpellElement colour : SpellElement.values()) {
            grid.setInventorySlotContents(2, ModItems.MAGIC_CRYSTAL.createStack(colour));
            ItemStack result = CraftingManager.getInstance()
                .findMatchingRecipe(grid, t.world());
            t.check(
                WandParts.starter(colour)
                    .equals(WandParts.read(result)),
                "immediately usable starter");
        }
        grid.setInventorySlotContents(4, new ItemStack(Items.iron_ingot));
        t.check(
            CraftingManager.getInstance()
                .findMatchingRecipe(grid, t.world()) == null,
            "no grid shortcut");
        grid.setInventorySlotContents(2, null);
        checkUpgrade(t, grid, WandMaterial.GOLD, Items.nether_star, WandMaterial.STAR);
        checkUpgrade(t, grid, WandMaterial.DIAMOND, Items.nether_star, WandMaterial.STARFIRE);
        if (Loader.isModLoaded("dimdoors")) checkUpgrade(
            t,
            grid,
            WandMaterial.DIAMOND,
            GameRegistry.findItem("dimdoors", "Fabric of Finality"),
            WandMaterial.FINALITY);
        if (Loader.isModLoaded("TwilightForest")) checkUpgrade(
            t,
            grid,
            WandMaterial.DIAMOND,
            GameRegistry.findItem("TwilightForest", "item.fieryIngot"),
            WandMaterial.FIERY);
        if (Loader.isModLoaded("aether_legacy")) checkUpgrade(
            t,
            grid,
            WandMaterial.IRON,
            GameRegistry.findItem("aether_legacy", "valkyrie_ingot"),
            WandMaterial.VALKYRIE);
        t.sequence()
            .succeed();
    }

    private static void checkUpgrade(TestContext t, InventoryCrafting grid, WandMaterial part, Item treasure,
        WandMaterial result) {
        t.check(treasure != null, "missing ingredient for " + result.id);
        grid.setInventorySlotContents(4, new ItemStack(treasure));
        grid.setInventorySlotContents(6, part.stack(SpellElement.MAGIC));
        ItemStack crafted = CraftingManager.getInstance()
            .findMatchingRecipe(grid, t.world());
        t.check(WandMaterial.of(crafted) == result, "upgrade " + part.id + " to " + result.id);
    }

    private static final class Site {

        final TestContext t;
        final TileEntityArcaneWorkbench tile;
        final WandAssembly table;
        final TestPlayer mage;
        final MagicStats stats;

        Site(TestContext t) {
            double pressure = MagicConfig.pressurePerWeight;
            MagicConfig.pressurePerWeight = 0;
            t.cleanup(() -> MagicConfig.pressurePerWeight = pressure);
            this.t = t;
            t.setBlock(0, 0, 0, ModBlocks.ARCANE_WORKBENCH);
            tile = (TileEntityArcaneWorkbench) t.world()
                .getTileEntity(MathHelper.floor_double(t.x(0)), (int) t.y(0), MathHelper.floor_double(t.z(0)));
            table = tile.assembly;
            mage = t.player("Smith", 0, 2)
                .lookAt(t.x(0), t.y(.72), t.z(0));
            stats = MagicStats.getOrCreate(mage.entity());
            stats.reset();
            SpellDiscovery.discover(mage.entity(), SpellIds.MAGIC_MISSILE, SpellDiscoverEvent.Source.CASTING);
        }

        void use(ItemStack held) {
            mage.hold(0, held);
            t.check(
                ModBlocks.ARCANE_WORKBENCH.onBlockActivated(
                    t.world(),
                    tile.xCoord,
                    tile.yCoord,
                    tile.zCoord,
                    mage.entity(),
                    1,
                    .5F,
                    .75F,
                    .5F),
                "bench consumed use");
            t.check(mage.entity().openContainer == mage.entity().inventoryContainer, "no GUI");
        }

        void lay(WandParts plan) {
            use(
                plan.crystal()
                    .stack(plan.element()));
            ItemStack rods = plan.core()
                .stack(plan.element());
            rods.stackSize = 2;
            use(rods);
            t.check(rods.stackSize == 1, "placed a single rod");
            use(rods);
            t.check(rods.stackSize == 1, "cannot overwrite");
            use(
                plan.pommel()
                    .stack(plan.element()));
            t.check(plan.equals(table.parts()), "mapped to fixed positions");
        }
    }

    @GameTest(description = "Picking up the rod by either tip leaves the pommel and crystal on the workbench")
    public static void rodTips(TestContext t) {
        Site site = new Site(t);
        site.lay(new WandParts(SpellElement.ICE, WandMaterial.GRAND, WandMaterial.AMETHYST, WandMaterial.GOLD));
        for (float tip : new float[] { -.22F, .19F }) {
            site.mage.hold(0, null);
            site.table.use(site.mage.entity(), .5F + site.table.right() * tip, .5F + site.table.forward() * tip);
            ItemStack rod = site.mage.entity()
                .getHeldItem();
            t.check(WandMaterial.of(rod) == WandMaterial.AMETHYST, "picked up the rod at " + tip);
            t.check(site.table.item(0) != null && site.table.item(2) != null, "both ends remain");
            site.use(rod);
        }
        t.sequence()
            .succeed();
    }

    @GameTest(description = "An interrupted craft leaves the pieces on the table, with only spent mana gone")
    public static void interrupt(TestContext t) {
        Site site = new Site(t);
        WandParts plan = new WandParts(SpellElement.FIRE, WandMaterial.CRYSTAL, WandMaterial.OAK, WandMaterial.GOLD);
        site.lay(plan);
        ItemStack wand = WandParts.starter(SpellElement.MAGIC)
            .fused();
        t.check(plan.mana() == 90 && plan.flux() == 3, "sum of costs at highest rate");
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                site.stats.setReserve(30);
                site.use(wand);
                t.check(!site.table.working(), "reserve must cover full price");
                site.stats.setReserve(100);
                site.use(wand);
                t.check(site.table.working(), "started");
            })
            .waitTicks(5)
            .then(() -> {
                t.checkNear(85, site.stats.getReserve(), "paid for five ticks");
                NBTTagCompound tag = new NBTTagCompound();
                site.tile.writeToNBT(tag);
                TileEntityArcaneWorkbench loaded = new TileEntityArcaneWorkbench();
                loaded.readFromNBT(tag);
                t.check(!loaded.assembly.working() && plan.equals(loaded.assembly.parts()), "only items persist");
                site.mage.entity()
                    .stopUsingItem();
            })
            .waitTicks(2)
            .then(() -> {
                t.check(!site.table.working() && plan.equals(site.table.parts()), "cancelled safely");
                site.use(null);
                t.check(
                    site.table.item(1) == null && WandMaterial.of(
                        site.mage.entity()
                            .getHeldItem())
                        == WandMaterial.OAK,
                    "took middle piece");
            })
            .succeed();
    }

    @GameTest(description = "Vanilla blaze rod fuses once with a coloured crystal, then the new wand can be picked up")
    public static void fuse(TestContext t) {
        Site site = new Site(t);
        WandParts plan = new WandParts(SpellElement.ICE, WandMaterial.CRYSTAL, WandMaterial.BLAZE, WandMaterial.IRON);
        site.lay(plan);
        t.check(
            site.table.item(1)
                .getItem() == Items.blaze_rod,
            "vanilla rod");
        site.stats.setCapacity(200);
        site.stats.setReserve(200);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                site.use(
                    WandParts.starter(SpellElement.MAGIC)
                        .fused());
                t.check(site.table.working(), "powered by starter wand");
                TestPlayer other = t.player("Visitor", 1, 1);
                site.table.use(other.entity(), .5F, .5F);
                t.check(plan.equals(site.table.parts()), "locked while working");
            })
            .waitUntil("finished", () -> site.table.item(WandAssembly.RESULT) != null, 35)
            .then(() -> {
                t.checkNear(200 - plan.mana(), site.stats.getReserve(), "last tick paid the remainder");
                t.check(
                    !site.mage.entity()
                        .isUsingItem() && site.table.parts() == null,
                    "hold ended, parts consumed");
            })
            .waitTicks(WandAssembly.SETTLE + 1)
            .then(() -> {
                site.use(null);
                ItemStack wand = site.mage.entity()
                    .getHeldItem();
                t.check(site.table.empty() && plan.equals(WandParts.read(wand)), "one finished wand");
                t.check(((WandItem) wand.getItem()).getTier(wand) == SpellTier.APPRENTICE, "tier comes from crystal");
                t.checkNear(
                    plan.conductivity(),
                    MagicChanneling.wandConductivity(wand),
                    "casting uses the composition");
            })
            .succeed();
    }

    @GameTest(description = "The black debug rod bridges diamond and prismatic with a grand crystal")
    public static void debugProgression(TestContext t) {
        Site site = new Site(t);
        WandParts plan = new WandParts(
            SpellElement.MAGIC,
            WandMaterial.GRAND,
            WandMaterial.DEBUG_PROGRESSION,
            WandMaterial.GOLD);
        site.lay(plan);
        t.checkNear(1000, plan.mana(), "fusion mana");
        t.checkNear(70, plan.flux(), "fusion flux");
        site.stats.setCapacity(1000);
        site.stats.setReserve(1000);
        site.stats.setOutflux(70);
        WandParts diamond = new WandParts(
            SpellElement.MAGIC,
            WandMaterial.GRAND,
            WandMaterial.DIAMOND,
            WandMaterial.GOLD);
        t.sequence()
            .waitTicks(2)
            .then(() -> site.use(diamond.fused()))
            .waitUntil("finished", () -> site.table.item(WandAssembly.RESULT) != null, 20)
            .then(() -> {
                ItemStack wand = site.table.item(WandAssembly.RESULT);
                t.check(plan.equals(WandParts.read(wand)), "finished wand keeps the debug rod");
                t.checkNear(150, MagicChanneling.wandConductivity(wand), "intermediate conductivity");
            })
            .succeed();
    }

    @GameTest(description = "A large reserve cannot force a grand crystal through the starter wand")
    public static void progression(TestContext t) {
        Site site = new Site(t);
        WandParts plan = new WandParts(
            SpellElement.MAGIC,
            WandMaterial.GRAND,
            WandMaterial.SPRUCE,
            WandMaterial.COPPER);
        site.lay(plan);
        site.stats.setCapacity(700);
        site.stats.setReserve(700);
        site.stats.setOutflux(60);
        site.use(
            WandParts.starter(SpellElement.MAGIC)
                .fused());
        t.check(!site.table.working(), "starter chokes");
        ItemStack next = new WandParts(SpellElement.MAGIC, WandMaterial.CRYSTAL, WandMaterial.OAK, WandMaterial.GOLD)
            .fused();
        site.stats.setOutflux(10);
        site.use(next);
        t.check(!site.table.working(), "mage needs outflux too");
        site.stats.setOutflux(60);
        site.use(next);
        t.check(site.table.working(), "second wand powers third");
        site.mage.lookAt(t.x(5), t.y(2), t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> t.check(!site.table.working() && plan.equals(site.table.parts()), "look away cancels"))
            .succeed();
    }
}
