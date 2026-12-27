package industries.angelic.uraltezauber.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockSourceImpl;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ContainerMerchant;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraft.world.gen.structure.StructureVillagePieces.PieceWeight;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.common.registry.VillagerRegistry;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.entity.EntityEvilWizard;
import industries.angelic.uraltezauber.common.entity.EntityWizard;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellBookPool;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.world.VillageWizardTower;
import industries.angelic.uraltezauber.common.world.WizardTowerGenerator;
import industries.angelic.uraltezauber.config.WorldgenConfig;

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
        resident(t);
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
        resident(t);
        t.sequence()
            .succeed();
    }

    @GameTest(
        description = "All seven Redux layouts rotate their doors, light the entrance with lanterns or torches and keep the correct chest count")
    public static void variants(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        openSky(t, x, y, z);
        t.cleanup(() -> t.fill(-6, 10, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air));
        int[] dx = { 0, 1, 0, -1 }, dz = { -1, 0, 1, 0 };
        Block lantern = GameRegistry.findBlock("etfuturum", "lantern");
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
            for (int side : new int[] { -1, 1 }) {
                int bx = x + 3 * a - side * b, bz = z + 3 * b + side * a;
                if (lantern != null && lantern != Blocks.air) {
                    t.check(
                        t.world()
                            .getBlock(bx, y + 3, bz) == Blocks.fence,
                        "oak fence " + name);
                    t.check(
                        t.world()
                            .getBlock(bx, y + 2, bz) == lantern
                            && t.world()
                                .getBlockMetadata(bx, y + 2, bz) == 1
                            && lantern.canBlockStay(t.world(), bx, y + 2, bz),
                        "hanging lantern " + name);
                } else t.check(
                    t.world()
                        .getBlock(bx, y + 2, bz) == Blocks.torch
                        && t.world()
                            .getBlockMetadata(bx, y + 2, bz) == new int[] { 4, 1, 3, 2 }[facing]
                        && t.world()
                            .getBlock(bx - a, y + 2, bz - b)
                            .isNormalCube(),
                    "entrance torch on the wall without EFR " + name);
            }
            t.check(
                torches(t, x, y, z) == (name.endsWith("3") ? 6 : name.endsWith("2") ? 10 : 8),
                "interior light count " + name);
            EntityWizard wizard = resident(t);
            t.check((wizard instanceof EntityEvilWizard) == name.endsWith("3"), "resident type " + name);
            t.check(
                wizard.hasCustomNameTag() && wizard.affinity()
                    .playable()
                    && wizard.getHeldItem()
                        .getItem() instanceof WandItem,
                "human specialist");
            t.check(
                t.world()
                    .getCollidingBoundingBoxes(wizard, wizard.boundingBox)
                    .isEmpty(),
                "clear standing space " + name);
            checkBench(t, x, (int) wizard.posY, z, a, b);
            int chests = 0, desks = 0, benches = 0;
            for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) for (int h = 8; h <= 18; h++) {
                if (t.world()
                    .getBlock(x + u, y + h, z + v) == ModBlocks.ARCANE_WORKBENCH) benches++;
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
                    t.checkNear(lectern.yCoord, wizard.posY, "resident on study floor");
                    t.check(lectern.hasBook(), "book present " + name);
                    lectern.setStack(null);
                }
            }
            t.check(chests == (name.startsWith("chest") ? 1 : 0) && desks == 1 && benches == 1, "furniture " + name);
            wizard.setDead();
            t.fill(-6, 0, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air);
        }
        t.sequence()
            .succeed();
    }

    private static TileEntityArcaneWorkbench checkBench(TestContext t, int x, int y, int z, int a, int b) {
        var world = t.world();
        int bx = x - 2 * b, bz = z + 2 * a;
        t.check(world.getTileEntity(bx, y, bz) instanceof TileEntityArcaneWorkbench, "bench in the side bookcase");
        TileEntityArcaneWorkbench bench = (TileEntityArcaneWorkbench) world.getTileEntity(bx, y, bz);
        t.check(
            world.isAirBlock(bx, y + 1, bz) && world.getBlock(bx, y + 2, bz) == Blocks.bookshelf
                && world.getBlock(bx - a, y, bz - b) == Blocks.bookshelf
                && world.getBlock(bx + a, y, bz + b) == Blocks.bookshelf,
            "recess with room for levitation");
        for (int step = 0; step <= 1; step++) {
            int px = x - step * b, pz = z + step * a;
            t.check(
                net.minecraft.world.World.doesBlockHaveSolidTopSurface(world, px, y - 1, pz)
                    && world.isAirBlock(px, y, pz)
                    && world.isAirBlock(px, y + 1, pz),
                "clear approach to the bench");
        }
        t.check(world.isAirBlock(x - a, y - 1, z - b), "stairwell remains open");
        var work = bench.assembly;
        if (!work.empty()) {
            WandMaterial cap = WandMaterial.of(work.item(0)), rod = WandMaterial.of(work.item(1));
            t.check(
                cap != null && cap.slot == 0
                    && (rod == WandMaterial.OAK || rod == WandMaterial.SPRUCE)
                    && work.item(2) == null
                    && work.item(3) == null,
                "unfinished wand awaits a crystal");
            t.check(work.right() == -b - a && work.forward() == a - b, "pommel near left and crystal far right");
        }
        return bench;
    }

    private static EntityWizard resident(TestContext t) {
        AxisAlignedBB study = AxisAlignedBB.getBoundingBox(t.x(-3), t.y(7), t.z(-3), t.x(3), t.y(20), t.z(3));
        EntityWizard found = null;
        for (Object candidate : t.world()
            .getEntitiesWithinAABB(EntityWizard.class, study)) {
            EntityWizard wizard = (EntityWizard) candidate;
            if (wizard.isDead) continue;
            t.check(found == null, "only one mage per tower");
            found = t.track(wizard);
        }
        t.check(found != null, "resident in study");
        return found;
    }

    @GameTest(description = "The resident trades, permits binding and retaliates only for the original book")
    public static void guest(TestContext t) {
        TestPlayer visitor = t.player("Guest", 0, 2);
        EntityWizard mage = t.spawn(EntityWizard::new, 2, 0);
        mage.equip(new Random(24));
        mage.setHomeArea((int) t.x(0), (int) t.y(0), (int) t.z(0), 8);
        t.check(
            mage.interact(visitor.entity()) && visitor.entity().openContainer instanceof ContainerMerchant,
            "trading");
        MerchantRecipeList offers = mage.getRecipes(visitor.entity());
        t.check(offers.size() == 6, "three books, a buyback and two parts");
        MerchantRecipe cap = (MerchantRecipe) offers.get(4), rod = (MerchantRecipe) offers.get(5);
        t.check(
            WandMaterial.of(cap.getItemToSell()).slot == 0 && WandMaterial.of(rod.getItemToSell()).slot == 1,
            "a pommel and a rod");
        t.check(
            cap.getItemToBuy()
                .getItem() == ModItems.MAGIC_CRYSTAL
                && rod.getItemToBuy()
                    .getItem() == ModItems.MAGIC_CRYSTAL
                && cap.getItemToBuy().stackSize + rod.getItemToBuy().stackSize
                    == ((MerchantRecipe) offers.get(0)).getItemToSell().stackSize,
            "one spare spell book buys both parts");
        MerchantRecipe sell = (MerchantRecipe) offers.get(1);
        ItemStack first = sell.getItemToSell();
        t.check(
            sell.getItemToBuy()
                .getItem() == ModItems.MAGIC_CRYSTAL && first.getItem() == ModItems.SPELL_BOOK,
            "crystals for a book");
        t.check(offers.canRecipeBeUsed(first, null, 0) == offers.get(0), "accepts spare spellbooks");
        ContainerMerchant counter = (ContainerMerchant) visitor.entity().openContainer;
        counter.setCurrentRecipeIndex(1);
        counter.getMerchantInventory()
            .setInventorySlotContents(
                0,
                sell.getItemToBuy()
                    .copy());
        t.check(
            ItemStack.areItemStacksEqual(
                first,
                counter.getSlot(2)
                    .getStack()),
            "the selected book is offered");
        counter.slotClick(2, 0, 0, visitor.entity());
        t.check(
            ItemStack.areItemStacksEqual(first, visitor.entity().inventory.getItemStack()) && counter.getSlot(0)
                .getStack() == null,
            "book exchanged for the agreed price");
        visitor.entity().inventory.setItemStack(null);
        visitor.entity()
            .closeScreen();
        NBTTagCompound tag = new NBTTagCompound();
        mage.writeToNBT(tag);
        EntityWizard loaded = new EntityWizard(t.world());
        loaded.readFromNBT(tag);
        t.check(
            loaded.skin()
                .equals(mage.skin())
                && loaded.getCustomNameTag()
                    .equals(mage.getCustomNameTag())
                && loaded.affinity() == mage.affinity()
                && loaded.hasHome(),
            "same named specialist after reload");
        t.check(
            loaded.getRecipes(visitor.entity())
                .getRecipiesAsTags()
                .equals(offers.getRecipiesAsTags()),
            "stock and uses persisted");
        t.setBlock(0, 0, 0, ModBlocks.LECTERN);
        TileEntityLectern desk = (TileEntityLectern) t.world()
            .getTileEntity(MathHelper.floor_double(t.x(0)), (int) t.y(0), MathHelper.floor_double(t.z(0)));
        desk.setStack(ModItems.SPELL_BOOK.createStack(SpellIds.HEAL));
        desk.claimBook(mage);
        NBTTagCompound saved = new NBTTagCompound();
        desk.writeToNBT(saved);
        desk.setStack(null);
        desk.readFromNBT(saved);
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        visitor.hold(0, wand)
            .lookAt(t.x(0), t.y(.8), t.z(0));
        desk.beginBinding(visitor.entity(), wand);
        t.sequence()
            .waitTicks(TileEntityLectern.BIND_TICKS + 2)
            .then(() -> {
                t.check(
                    SpellIds.HEAL
                        .equals(WandData.getSelectedSpell(wand, ((WandItem) wand.getItem()).getSpellSlotCount(wand))),
                    "spell bound");
                t.check(mage.getAttackTarget() == null && desk.hasBook(), "binding is welcome");
                desk.takeBook(visitor.entity());
                t.check(
                    mage.getAttackTarget() == visitor.entity() && !mage.interact(visitor.entity()),
                    "theft ends hospitality");
                TestPlayer other = t.player("Other", -2, 0);
                desk.setStack(ModItems.SPELL_BOOK.createStack(SpellIds.LIGHT));
                desk.takeBook(other.entity());
                t.check(mage.getAttackTarget() == visitor.entity(), "a guest's book is their own");
            })
            .succeed();
    }

    @GameTest(description = "A neutral wizard heals, defends the study and leaves a guest alone")
    public static void defend(TestContext t) {
        TestPlayer visitor = t.player("Visitor", -2, 0);
        EntityWizard mage = t.spawn(EntityWizard::new, 0, 0);
        mage.equip(new Random(92));
        int full = mage.reserve();
        mage.setHealth(15);
        t.sequence()
            .waitUntil("self heal", () -> mage.getHealth() > 15, 40)
            .then(() -> {
                t.check(mage.reserve() < full && mage.getAttackTarget() == null, "heal spent mana, visitor safe");
                t.spawn(EntityEvilWizard::new, 0, 5);
            })
            .waitUntil("guarding the study", () -> mage.getAttackTarget() instanceof EntityEvilWizard, 160)
            .then(() -> t.check(visitor.health() == 20, "visitor unhurt"))
            .succeed();
    }

    @GameTest(
        description = "A hostile resident targets a visitor, casts with mana and keeps its reserve through saving")
    public static void duel(TestContext t) {
        TestPlayer visitor = t.player("Rival", 0, 4);
        EntityEvilWizard mage = t.spawn(EntityEvilWizard::new, 0, 0);
        mage.equip(new Random(31));
        int full = mage.reserve();
        t.check(!mage.interact(visitor.entity()), "hostile wizard refused trade");
        t.sequence()
            .waitUntil("cast at visitor", () -> mage.reserve() < full, 120)
            .then(() -> {
                t.check(mage.getAttackTarget() == visitor.entity(), "acquired visitor");
                t.check(mage.reserve() < full, "fired a spell and spent mana");
                NBTTagCompound saved = new NBTTagCompound();
                mage.writeToNBT(saved);
                EntityWizard loaded = new EntityEvilWizard(t.world());
                loaded.readFromNBT(saved);
                t.check(loaded.reserve() == mage.reserve(), "reserve saved");
            })
            .succeed();
    }

    @GameTest(
        description = "Wizard eggs equip the right mage, of the egg's school if it has one, honour a name, and work in creative and dispensers")
    public static void eggs(TestContext t) {
        TestPlayer player = t.player("Breeder", 0, 3);
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        ItemStack friendly = new ItemStack(ModItems.WIZARD_SPAWN_EGG, 2);
        friendly.setStackDisplayName("Lotte");
        player.hold(0, friendly);
        t.setBlock(-2, 1, 0, Blocks.stone);
        t.check(
            !friendly.getItem()
                .onItemUse(friendly, player.entity(), t.world(), x - 2, y - 1, z, 1, .5F, 1, .5F)
                && friendly.stackSize == 2,
            "won't spawn in a wall");
        t.setBlock(-2, 1, 0, Blocks.air);
        t.check(
            friendly.getItem()
                .onItemUse(friendly, player.entity(), t.world(), x - 2, y - 1, z, 1, .5F, 1, .5F)
                && friendly.stackSize == 1,
            "survival spent one egg");
        ItemStack hostile = new ItemStack(ModItems.EVIL_WIZARD_SPAWN_EGG, 1, SpellElement.ICE.ordinal() + 1);
        player.gameMode(WorldSettings.GameType.CREATIVE)
            .hold(0, hostile);
        t.check(
            hostile.getItem()
                .onItemUse(hostile, player.entity(), t.world(), x + 2, y - 1, z, 1, .5F, 1, .5F)
                && hostile.stackSize == 1,
            "creative kept egg");
        t.world()
            .setBlock(x, y, z - 3, Blocks.dispenser, 3, 2);
        IBehaviorDispenseItem behavior = (IBehaviorDispenseItem) BlockDispenser.dispenseBehaviorRegistry
            .getObject(friendly.getItem());
        behavior.dispense(new BlockSourceImpl(t.world(), x, y, z - 3), friendly);
        t.check(friendly.stackSize == 0, "dispenser consumed an egg");
        int friends = 0, foes = 0;
        for (Object obj : t.world()
            .getEntitiesWithinAABB(
                EntityWizard.class,
                AxisAlignedBB.getBoundingBox(x - 3, y, z - 3, x + 4, y + 3, z + 2))) {
            EntityWizard mage = t.track((EntityWizard) obj);
            t.check(
                mage.hasCustomNameTag() && mage.getHeldItem()
                    .getItem() instanceof WandItem
                    && mage.affinity()
                        .playable(),
                "equipped and named");
            if (mage instanceof EntityEvilWizard) {
                foes++;
                ItemStack picked = mage.getPickedResult(null);
                t.check(
                    mage.affinity() == MagicElement.QUELL && picked.getItem() == ModItems.EVIL_WIZARD_SPAWN_EGG
                        && picked.getItemDamage() == hostile.getItemDamage(),
                    "ice mage from the ice egg, which picks it");
            } else {
                friends++;
                t.check(
                    "Lotte".equals(mage.getCustomNameTag()) && mage.getPickedResult(null)
                        .getItem() == ModItems.WIZARD_SPAWN_EGG,
                    "named and picked wizard");
            }
        }
        t.check(friends == 2 && foes == 1, "correct egg types");
        t.sequence()
            .succeed();
    }

    private static PieceWeight towerWeight(Random random) {
        ArrayList<PieceWeight> pool = new ArrayList<>();
        VillagerRegistry.addExtraVillageComponents(pool, random, 0);
        for (PieceWeight weight : pool) if (weight.villagePieceClass == VillageWizardTower.class) return weight;
        throw new AssertionError("No wizard tower handler");
    }

    /** The torches inside a tower, each of which must hang on a wall. */
    private static int torches(TestContext t, int x, int y, int z) {
        int[] dx = { 0, 1, -1, 0, 0 }, dz = { 0, 0, 0, 1, -1 };
        int torches = 0;
        for (int u = -3; u <= 3; u++) for (int v = -3; v <= 3; v++) for (int h = 3; h <= 17; h++) {
            if (t.world()
                .getBlock(x + u, y + h, z + v) != Blocks.torch) continue;
            int meta = t.world()
                .getBlockMetadata(x + u, y + h, z + v);
            t.check(
                meta >= 1 && meta <= 4
                    && t.world()
                        .getBlock(x + u - dx[meta], y + h, z + v - dz[meta])
                        .isNormalCube(),
                "torch on a wall");
            torches++;
        }
        return torches;
    }

    @GameTest(
        description = "Village tower rolls once per village and reserves one road-facing plot, even over a save boundary")
    public static void village(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        openSky(t, x, y, z);
        int chance = WorldgenConfig.villageTowerChance;
        t.cleanup(() -> WorldgenConfig.villageTowerChance = chance);
        t.cleanup(() -> t.fill(-6, 10, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air));
        Random random = new Random(192);
        WorldgenConfig.villageTowerChance = 0;
        t.check(towerWeight(random).villagePiecesLimit == 0, "disabled");
        WorldgenConfig.villageTowerChance = 35;
        int eligible = 0;
        for (int i = 0; i < 100; i++) eligible += towerWeight(random).villagePiecesLimit;
        t.check(eligible > 0 && eligible < 100, "some villages only");
        WorldgenConfig.villageTowerChance = 100;
        PieceWeight weight = towerWeight(random);
        t.check(weight.villagePiecesLimit == 1, "one per village");
        StructureVillagePieces.Start start = new StructureVillagePieces.Start();
        int[] dx = { 0, 1, 0, -1 }, dz = { -1, 0, 1, 0 };
        for (int facing = 0; facing < 4; facing++) {
            int a = dx[facing], b = dz[facing];
            int startX = x + (a == 1 ? 4 : -4), startZ = z + (b == 1 ? 4 : -4);
            VillageWizardTower tower = (VillageWizardTower) VillagerRegistry
                .getVillageComponent(weight, start, Collections.emptyList(), random, startX, 64, startZ, facing, 1);
            t.check(
                tower != null && VillagerRegistry.getVillageComponent(
                    weight,
                    start,
                    Collections.singletonList(tower),
                    random,
                    startX,
                    64,
                    startZ,
                    facing,
                    1) == null,
                "occupied plot refused");
            List<StructureBoundingBox> clips = new ArrayList<>();
            for (int u : new int[] { -16, 0 }) for (int v : new int[] { -16, 0 })
                clips.add(new StructureBoundingBox(x + u, 0, z + v, x + u + 15, 255, z + v + 15));
            Collections.shuffle(clips, random);
            for (StructureBoundingBox clip : clips) {
                t.check(tower.addComponentParts(t.world(), random, clip), "built slice");
                tower = (VillageWizardTower) MapGenStructureIO.func_143032_b(tower.func_143010_b(), t.world());
            }
            t.check(
                t.world()
                    .getBlock(x + 4 * a, y - 1, z + 4 * b) == Blocks.gravel
                    && t.world()
                        .getBlock(x + 3 * a, y, z + 3 * b) == Blocks.stone_brick_stairs
                    && t.world()
                        .getBlock(x + 2 * a, y + 1, z + 2 * b) == Blocks.wooden_door,
                "entrance meets road " + facing);
            EntityWizard mage = resident(t);
            t.check(!(mage instanceof EntityEvilWizard), "neutral resident");
            int torches = torches(t, x, y, z);
            t.check(torches == 8 || torches == 10, "every torch hangs across the chunk borders, not " + torches);
            TileEntityLectern desk = (TileEntityLectern) t.world()
                .getTileEntity(x + a, (int) mage.posY, z + b);
            t.check(desk != null && desk.hasBook(), "stocked study");
            TileEntityArcaneWorkbench bench = checkBench(t, x, (int) mage.posY, z, a, b);
            desk.setStack(null);
            for (StructureBoundingBox clip : clips) tower.addComponentParts(t.world(), random, clip);
            t.check(!desk.hasBook() && resident(t) == mage, "no refill or duplicate resident");
            t.check(
                t.world()
                    .getTileEntity(bench.xCoord, bench.yCoord, bench.zCoord) == bench,
                "bench retained");
            mage.setDead();
            t.fill(-6, 0, -6, 6, WizardTowerGenerator.HEIGHT - 1, 6, Blocks.air);
        }
        t.sequence()
            .succeed();
    }
}
