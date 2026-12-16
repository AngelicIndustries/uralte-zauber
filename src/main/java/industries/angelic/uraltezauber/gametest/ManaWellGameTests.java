package industries.angelic.uraltezauber.gametest;

import net.minecraft.command.CommandException;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.ExplosionEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.tile.TileEntityManaWell;
import industries.angelic.uraltezauber.config.MagicConfig;

public final class ManaWellGameTests {

    private ManaWellGameTests() {}

    private static TileEntityManaWell place(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        t.setBlock(0, 0, 0, ModBlocks.MANA_WELL);
        TileEntityManaWell well = (TileEntityManaWell) t.world()
            .getTileEntity(x, y, z);
        t.cleanup(() -> { if (!well.isInvalid()) well.draw(well.capacity()); });
        return well;
    }

    private static MagicStats draw(TestContext t, TileEntityManaWell well, TestPlayer mage) {
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.setReserve(0);
        stats.setInflux(3);
        mage.hold(0, new ItemStack(ModItems.NOVICE_WAND))
            .lookAt(t.x(0), t.y(.5), t.z(0));
        t.check(
            ModBlocks.MANA_WELL
                .onBlockActivated(t.world(), well.xCoord, well.yCoord, well.zCoord, mage.entity(), 1, .5F, 1, .5F),
            "well handled the wand");
        return stats;
    }

    @GameTest(description = "Two mages share one finite pool and the empty core recovers")
    public static void share(TestContext t) {
        TileEntityManaWell well = place(t);
        well.draw(well.capacity() - 10);
        TestPlayer a = t.player("Spring", 0, -2), b = t.player("Autumn", 0, 2);
        MagicStats one = draw(t, well, a), two = draw(t, well, b);
        t.sequence()
            .waitUntil(
                "both stopped",
                () -> !a.entity()
                    .isUsingItem()
                    && !b.entity()
                        .isUsingItem(),
                7)
            .then(() -> {
                // A recovery tick can coincide with the last draw.
                t.check(well.remaining() <= well.recoveryPerSecond(), "supply exhausted");
                t.check(one.getReserve() > 0 && two.getReserve() > 0, "both received mana");
                t.checkBetween(10, 11, one.getReserve() + two.getReserve(), "one supply plus ambient pressure");
                t.check(!well.isInvalid(), "core survived depletion");
            })
            .waitUntil("recovered from the land", () -> well.remaining() > 0, 24)
            .then(() -> {
                NBTTagCompound tag = new NBTTagCompound();
                well.writeToNBT(tag);
                TileEntityManaWell loaded = new TileEntityManaWell();
                loaded.readFromNBT(tag);
                t.checkNear(well.remaining(), loaded.remaining(), "stored balance");
                t.checkNear(well.capacity(), loaded.capacity(), "stored capacity");
            })
            .succeed();
    }

    @GameTest(description = "/uzmagic well clears plants on mixed ground and the intact brick base improves recovery")
    public static void foundation(TestContext t) {
        int x = MathHelper.floor_double(t.x(0)), y = (int) t.y(0), z = MathHelper.floor_double(t.z(0));
        t.fill(-2, -1, -2, 2, -1, 2, Blocks.planks);
        t.setBlock(-4, -1, 0, Blocks.stone_slab);
        t.setBlock(-1, -1, 0, Blocks.stone_slab);
        t.setBlock(0, -1, 0, Blocks.glass);
        t.fill(-2, -1, -1, -2, -1, 1, Blocks.grass);
        t.setBlock(-2, 0, -1, Blocks.tallgrass);
        t.setBlock(-2, 0, 0, Blocks.yellow_flower);
        Blocks.double_plant.func_149889_c(t.world(), x - 2, y, z + 1, 2, 2);
        t.setBlock(-2, 0, 2, Blocks.snow_layer);
        TestPlayer mage = t.player("Mason", -4, 0)
            .teleport(t.x(-4), t.y(-.5), t.z(0))
            .lookAt(t.x(0), t.y(0), t.z(0));
        CommandMagic command = new CommandMagic();
        t.setBlock(1, 0, 1, Blocks.chest);
        try {
            command.processCommand(mage.entity(), new String[] { "well" });
            t.check(false, "rejected an occupied site");
        } catch (CommandException e) {
            t.check("commands.uraltezauber.magic.well.blocked".equals(e.getMessage()), "reported blocked site");
        }
        t.check(
            t.world()
                .getBlock(x + 1, y, z + 1) == Blocks.chest,
            "left the chest alone");
        t.check(
            t.world()
                .getBlock(x - 2, y, z) == Blocks.yellow_flower,
            "failed attempt left plants alone");
        t.check(
            t.world()
                .isAirBlock(x, y, z),
            "no partial structure");
        t.setBlock(1, 0, 1, Blocks.air);
        command.processCommand(mage.entity(), new String[] { "well" });
        TileEntityManaWell well = (TileEntityManaWell) t.world()
            .getTileEntity(x, y + 1, z);
        t.check(well != null, "placed the core four blocks ahead");
        t.cleanup(() -> well.draw(well.capacity()));
        t.check(
            t.world()
                .getBlock(x, y - 1, z) == Blocks.glass,
            "preserved the floor");
        t.check(
            t.world()
                .isAirBlock(x - 2, y + 1, z + 1),
            "cleared the upper half of the grass");
        t.check(
            t.world()
                .getBlock(x - 2, y, z + 2) == Blocks.snow_layer,
            "left the unused corner alone");
        t.check(
            t.world()
                .getBlock(x - 2, y, z) == Blocks.stone_brick_stairs,
            "built the steps");
        t.check(
            t.world()
                .getBlock(x - 2, y, z + 1) == Blocks.stone_slab,
            "built the trim");
        double rate = well.recoveryPerSecond();
        t.check(rate > 0 && TileEntityManaWell.hasFoundation(t.world(), x, y + 1, z), "foundation complete");
        t.setBlock(1, 0, 1, Blocks.air);
        t.checkNear(rate / 2, well.recoveryPerSecond(), "only the base bonus lost");
        t.checkNear(MagicConfig.manaWellCapacity, well.remaining(), "no explosion from a broken corner");
        t.world()
            .setBlock(x + 1, y, z + 1, Blocks.stonebrick, 3, 3);
        t.checkNear(rate, well.recoveryPerSecond(), "repair restored recovery");
        t.sequence()
            .succeed();
    }

    public static final class Blasts {

        private float strength;
        private int count;

        @SubscribeEvent
        public void explode(ExplosionEvent.Start event) {
            strength = event.explosion.explosionSize;
            count++;
        }
    }

    @GameTest(description = "Well rupture scales with the remaining mana, breaks terrain and jams a nearby mob")
    public static void rupture(TestContext t) {
        Blasts blasts = new Blasts();
        MinecraftForge.EVENT_BUS.register(blasts);
        t.cleanup(() -> MinecraftForge.EVENT_BUS.unregister(blasts));
        TileEntityManaWell well = place(t);
        well.draw(well.capacity());
        t.setBlock(0, 0, 0, Blocks.air);
        t.check(blasts.count == 0, "a drained well is safe to dismantle");
        well = place(t);
        well.draw(well.capacity() / 2);
        t.setBlock(0, 0, 0, Blocks.air);
        t.check(blasts.count == 1, "one explosion");
        t.checkNear(2, blasts.strength, "half power");
        t.fill(-1, -1, -1, 1, -1, 1, Blocks.stonebrick);
        TileEntityManaWell full = place(t);
        EntityIronGolem golem = t.spawn(EntityIronGolem::new, 4, 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                t.world()
                    .func_147480_a(full.xCoord, full.yCoord, full.zCoord, true);
                t.check(blasts.count == 2, "only the central gem exploded");
                t.checkNear(4, blasts.strength, "full power");
                t.check(
                    t.world()
                        .isAirBlock(full.xCoord, full.yCoord - 1, full.zCoord),
                    "blast destroyed the brick base");
                t.check(golem.isPotionActive(ModPotions.arcaneJammer), "already spawned mob jammed");
                NBTTagCompound saved = new NBTTagCompound();
                golem.writeToNBT(saved);
                EntityIronGolem loaded = new EntityIronGolem(t.world());
                loaded.readFromNBT(saved);
                t.check(loaded.isPotionActive(ModPotions.arcaneJammer), "jam survived reload");
            })
            .succeed();
    }
}
