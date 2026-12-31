package industries.angelic.uraltezauber.gametest;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.core.DDTeleporter;
import org.dimdev.dimdoors.core.DimLink;
import org.dimdev.dimdoors.core.LinkType;
import org.dimdev.dimdoors.core.PocketManager;
import org.dimdev.dimdoors.tileentities.TileEntityRift;
import org.dimdev.dimdoors.util.Point4D;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.WormholeMark;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.compat.dimdoors.DimDoorsContent;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/**
 * In-world tests of Cleanse Rift, Stabilize Rift, Rift Wormhole and Spectral Pocket Door, run with
 * {@code /uztest riftspell}. Registered only when Dimensional Doors is loaded.
 */
public final class RiftSpellGameTests {

    private RiftSpellGameTests() {}

    @GameTest(description = "Cleanse Rift closes only the rift it is cast at")
    public static void cleanseClosesOnlyTheRift(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(1)), z = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                rift(t, x, y, z);
                rift(t, x + 3, y, z);
                SpellCastResult result = cast(caster.lookAt(x + .5, y + .5, z + .5), SpellIds.CLEANSE_RIFT);
                t.check(result.isSuccess(), "the cast at a rift should succeed, got " + result);
                t.check(DimDoorsLinks.isClosing(t.world(), x, y, z), "the rift should be closing");
                result = cast(caster, SpellIds.CLEANSE_RIFT);
                t.check(!result.isSuccess(), "a rift already closing should refuse the spell, got " + result);
            })
            // A close lasts until just after its sound's snap, which would also start the neighbours closing
            .waitUntil(
                "the rift to close",
                () -> t.world()
                    .isAirBlock(x, y, z),
                200)
            .then(() -> {
                World world = t.world();
                t.check(world.isAirBlock(x, y, z) && !DimDoorsLinks.hasLink(world, x, y, z), "the rift should be gone");
                t.check(
                    DimDoorsLinks.isRift(world, x + 3, y, z) && DimDoorsLinks.hasLink(world, x + 3, y, z)
                        && !DimDoorsLinks.isClosing(world, x + 3, y, z),
                    "the rift 3 blocks away should stay");
            })
            .succeed();
    }

    @GameTest(description = "With cleanseRiftClosesNearby, Cleanse Rift closes the rift's neighbours too")
    public static void cleanseClosesTheNeighboursWhenSet(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(1)), z = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                GameplayConfig.cleanseRiftClosesNearby = true;
                t.cleanup(() -> GameplayConfig.cleanseRiftClosesNearby = false);
                rift(t, x, y, z);
                rift(t, x + 3, y, z);
                rift(t, x + 10, y, z);
                SpellCastResult result = cast(caster.lookAt(x + .5, y + .5, z + .5), SpellIds.CLEANSE_RIFT);
                t.check(result.isSuccess(), "the cast at a rift should succeed, got " + result);
            })
            // The neighbour starts closing at the first one's snap, then takes as long again
            .waitUntil(
                "the rift 3 blocks away to close",
                () -> t.world()
                    .isAirBlock(x + 3, y, z),
                300)
            .then(() -> {
                World world = t.world();
                t.check(world.isAirBlock(x, y, z) && !DimDoorsLinks.hasLink(world, x, y, z), "the rift should be gone");
                t.check(
                    world.isAirBlock(x + 3, y, z) && !DimDoorsLinks.hasLink(world, x + 3, y, z),
                    "the rift 3 blocks away should close with it");
                t.check(
                    DimDoorsLinks.isRift(world, x + 10, y, z) && DimDoorsLinks.hasLink(world, x + 10, y, z),
                    "the rift 10 blocks away should stay");
            })
            .succeed();
    }

    @GameTest(description = "Cast at a block that is no rift, the rift spells light up the rift cores nearby instead")
    public static void riftSpellsWithoutARiftRevealCores(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                caster.lookAt(x + .5, y + 1, z + .5);
                // Revealing the cores is something done, and counts as a cast
                t.check(cast(caster, SpellIds.CLEANSE_RIFT).isSuccess(), "Cleanse Rift reveals cores on the floor");
                t.check(cast(caster, SpellIds.STABILIZE_RIFT).isSuccess(), "Stabilize Rift reveals cores on the floor");
            })
            .succeed();
    }

    @GameTest(description = "Stabilize Rift stops a rift growing for good, as the Rift Stabilizer does")
    public static void stabilizeStopsGrowth(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(1)), z = floor(t.z(0));
        float[] size = new float[2];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                rift(t, x, y, z);
                rift(t, x + 8, y, z);
            })
            .waitTicks(5)
            .then(() -> {
                SpellCastResult result = cast(caster.lookAt(x + .5, y + .5, z + .5), SpellIds.STABILIZE_RIFT);
                t.check(result.isSuccess(), "the cast at a rift should succeed, got " + result);
                t.check(DimDoorsLinks.isStabilized(t.world(), x, y, z), "the rift should be stable");
                result = cast(caster, SpellIds.STABILIZE_RIFT);
                t.check(!result.isSuccess(), "a stable rift should refuse the spell, got " + result);
                size[0] = riftSize(t.world(), x, y, z);
                size[1] = riftSize(t.world(), x + 8, y, z);
            })
            .waitTicks(40)
            .then(() -> {
                t.check(riftSize(t.world(), x, y, z) == size[0], "the stable rift should stop growing");
                t.check(riftSize(t.world(), x + 8, y, z) > size[1], "an unstable rift should keep growing");
            })
            .succeed();
    }

    @GameTest(description = "Wand casts can mark a rift site and forget it for free, even while looking away")
    public static void wormholeThroughAWand(TestContext t) {
        TestPlayer caster = t.player("RiftMage", 0, -3)
            .list();
        ItemStack stack = new ItemStack(ModItems.MASTER_WAND);
        WandItem wand = (WandItem) stack.getItem();
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 0, SpellIds.RIFT_WORMHOLE);
        caster.hold(0, stack);
        data(caster).discover(SpellIds.RIFT_WORMHOLE);
        MagicStats stats = MagicStats.getOrCreate(caster.entity());
        double misfires = MagicKnobsConfig.misfires;
        t.cleanup(() -> MagicKnobsConfig.misfires = misfires);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                MagicKnobsConfig.misfires = 0;
                stats.setCapacity(500);
                stats.setReserve(500);
                stats.setOutflux(500);
                caster.lookAt(t.x(0), t.y(0), t.z(0));
                SpellCastResult result = wandCast(caster);
                t.check(result.isSuccess() && data(caster).getWormholeMark() != null, "marking with a wand: " + result);
                t.check(stats.getReserve() < 500, "the marking cast must spend mana");
                stats.setReserve(0);
                caster.entity()
                    .setSneaking(true);
                caster.lookAt(t.x(0), t.y(10), t.z(0));
                double stamina = stats.getStamina();
                t.check(wandCast(caster).isSuccess(), "forgetting a mark with an empty reserve");
                t.check(data(caster).getWormholeMark() == null, "the mark should be gone");
                t.checkNear(stamina, stats.getStamina(), "forgetting costs no stamina");
            })
            .succeed();
    }

    private static SpellCastResult wandCast(TestPlayer caster) {
        return ChanneledCasting
            .request(caster.entity(), CastingHand.MAIN_HAND, SpellIds.RIFT_WORMHOLE, 0, ChanneledCasting.Action.TAP);
    }

    @GameTest(description = "Rift Wormhole marks a spot, then opens a pair of rifts linked both ways")
    public static void wormholeOpensALinkedPair(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        // Above a solid floor block, a rift opens where a door's upper half would be
        int ry = y + 2;
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.cleanup(() -> unrift(t.world(), x, ry, z));
                t.cleanup(() -> unrift(t.world(), x + 4, ry, z));
                SpellCastResult result = cast(caster.lookAt(x + .5, y + 1, z + .5), SpellIds.RIFT_WORMHOLE);
                t.check(result.isSuccess(), "the marking cast should succeed, got " + result);
                WormholeMark mark = data(caster).getWormholeMark();
                t.check(
                    mark != null && mark.x() == x && mark.y() == ry && mark.z() == z,
                    "the spot above the floor should be marked, got " + mark);
                t.check(!DimDoorsLinks.isRift(t.world(), x, ry, z), "no rift should open before the second cast");
                result = cast(caster.lookAt(x + 4.5, y + 1, z + .5), SpellIds.RIFT_WORMHOLE);
                t.check(result.isSuccess(), "the opening cast should succeed, got " + result);
                t.check(data(caster).getWormholeMark() == null, "the mark should be used up");
                World world = t.world();
                t.check(
                    DimDoorsLinks.isRift(world, x, ry, z) && DimDoorsLinks.isRift(world, x + 4, ry, z),
                    "both ends should be rifts");
                Point4D first = new Point4D(x, ry, z, world.provider.dimensionId);
                Point4D second = new Point4D(x + 4, ry, z, world.provider.dimensionId);
                t.check(
                    second.equals(DimDoorsLinks.destination(world, x, ry, z)),
                    "the first should lead to the second");
                t.check(first.equals(DimDoorsLinks.destination(world, x + 4, ry, z)), "the second should lead back");
                t.check(!DimDoorsLinks.isStabilized(world, x, ry, z), "the rifts should grow like any other");
            })
            .succeed();
    }

    @GameTest(description = "A Rift Wormhole's ends may lie in different dimensions")
    public static void wormholeCrossesDimensions(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        int nx = x / 8, ny = 100, nz = z / 8;
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                World nether = DimensionManager.getWorld(-1);
                Block before = nether.getBlock(nx, ny, nz);
                t.cleanup(() -> {
                    unrift(nether, nx, ny, nz);
                    nether.setBlock(nx, ny, nz, before);
                });
                t.cleanup(() -> unrift(t.world(), x, y + 2, z));
                data(caster).setWormholeMark(new WormholeMark(-1, nx, ny, nz, 0));
                SpellCastResult result = cast(caster.lookAt(x + .5, y + 1, z + .5), SpellIds.RIFT_WORMHOLE);
                t.check(result.isSuccess(), "the opening cast should succeed, got " + result);
                t.check(DimDoorsLinks.isRift(nether, nx, ny, nz), "the Nether end should be a rift");
                t.check(
                    new Point4D(x, y + 2, z, 0).equals(DimDoorsLinks.destination(nether, nx, ny, nz)),
                    "the Nether end should lead to the overworld");
                t.check(
                    new Point4D(nx, ny, nz, -1).equals(DimDoorsLinks.destination(t.world(), x, y + 2, z)),
                    "the overworld end should lead to the Nether");
            })
            .succeed();
    }

    @GameTest(description = "Sneak-casting Rift Wormhole forgets the mark and opens nothing")
    public static void wormholeSneakCastForgetsTheMark(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                data(caster).setWormholeMark(new WormholeMark(0, x + 4, y + 2, z, 0));
                caster.entity()
                    .setSneaking(true);
                SpellCastResult result = cast(caster.lookAt(x + .5, y + 1, z + .5), SpellIds.RIFT_WORMHOLE);
                t.check(!result.isSuccess(), "forgetting the mark should cost nothing, got " + result);
                t.check(data(caster).getWormholeMark() == null, "the mark should be gone");
                t.check(
                    !DimDoorsLinks.isRift(t.world(), x, y + 2, z) && !DimDoorsLinks.isRift(t.world(), x + 4, y + 2, z),
                    "no rift should open");
            })
            .succeed();
    }

    @GameTest(description = "Rift Wormhole can't be cast in Limbo")
    public static void wormholeRefusesLimbo(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, 0)
            .list();
        int limbo = DimDoors.properties.LimboDimensionID;
        int x = floor(t.x(0)), z = floor(t.z(0)), y = 120;
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                World world = PocketManager.loadDimension(limbo);
                Block before = world.getBlock(x, y - 1, z + 2);
                world.setBlock(x, y - 1, z + 2, Blocks.stone);
                t.cleanup(() -> world.setBlock(x, y - 1, z + 2, before));
                DDTeleporter.teleportEntity(caster.entity(), new Point4D(x, y, z, limbo), false);
            })
            .waitTicks(5)
            .then(() -> {
                t.check(caster.entity().dimension == limbo, "the caster should be in Limbo");
                SpellCastResult result = cast(caster.lookAt(x + .5, y, z + 2.5), SpellIds.RIFT_WORMHOLE);
                t.check(!result.isSuccess(), "the cast should fail in Limbo, got " + result);
                t.check(data(caster).getWormholeMark() == null, "nothing should be marked in Limbo");
            })
            .succeed();
    }

    @GameTest(
        timeout = 300,
        description = "Spectral Pocket Door leads each player to their own personal pocket and leaves nothing behind")
    public static void pocketDoorLeadsToPersonalPockets(TestContext t) {
        TestPlayer caster = t.player("Caster", -1, -2)
            .list();
        TestPlayer traveller = t.player("Traveller", 1, -2)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        int upper = y + 2;
        Point4D[] home = new Point4D[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                SpellCastResult result = cast(caster.lookAt(x + .5, y + 1, z + .5), SpellIds.SPECTRAL_POCKET_DOOR);
                t.check(result.isSuccess(), "the cast should succeed in the overworld, got " + result);
                World world = t.world();
                t.check(
                    world.getBlock(x, upper, z) == DimDoorsContent.SPECTRAL_POCKET_DOOR
                        && world.getBlock(x, upper - 1, z) == DimDoorsContent.SPECTRAL_POCKET_DOOR,
                    "a spectral pocket door should stand on the floor");
                DimLink link = PocketManager.getLink(x, upper, z, world);
                t.check(
                    link != null && link.linkType() == LinkType.PERSONAL,
                    "like a Personal Dimensional Door's, it should be a personal link");
                DDTeleporter.traverseDimDoor(world, link, traveller.entity(), DimDoorsContent.SPECTRAL_POCKET_DOOR);
                t.check(
                    DimDoorsLinks.isPersonalPocket(traveller.entity().worldObj),
                    "the traveller should be in a personal pocket");
                home[0] = link.destination();
                World pocket = traveller.entity().worldObj;
                t.check(
                    pocket.getBlock(home[0].getX(), home[0].getY(), home[0].getZ()) == DimDoors.personalDimDoor,
                    "the new pocket should get a lasting Personal Dimensional Door inside");
                DDTeleporter.traverseDimDoor(world, link, caster.entity(), DimDoorsContent.SPECTRAL_POCKET_DOOR);
                t.check(
                    DimDoorsLinks.isPersonalPocket(caster.entity().worldObj),
                    "the caster should be in a personal pocket");
                t.check(
                    caster.entity()
                        .getDistanceToEntity(traveller.entity()) > 32,
                    "each player should reach a pocket of their own");
            })
            .waitTicks(5)
            .then(() -> {
                // Inside a personal pocket neither spell works
                EntityPlayerMP p = traveller.entity();
                double yaw = Math.toRadians(p.rotationYaw);
                int bx = floor(p.posX - Math.sin(yaw) * 2), bz = floor(p.posZ + Math.cos(yaw) * 2);
                int by = floor(p.boundingBox.minY) - 1;
                traveller.lookAt(bx + .5, by + 1, bz + .5);
                SpellCastResult result = cast(traveller, SpellIds.SPECTRAL_POCKET_DOOR);
                t.check(!result.isSuccess(), "Spectral Pocket Door should fail in a personal pocket, got " + result);
                result = cast(traveller, SpellIds.RIFT_WORMHOLE);
                t.check(!result.isSuccess(), "Rift Wormhole should fail in a personal pocket, got " + result);
                t.check(data(traveller).getWormholeMark() == null, "nothing should be marked in a personal pocket");
            })
            .then(() -> {
                // The spell's lifespan runs on world time; move it past the door's end
                t.world()
                    .getWorldInfo()
                    .incrementTotalWorldTime(
                        t.world()
                            .getTotalWorldTime() + 1300);
            })
            .waitTicks(3)
            .then(() -> {
                World world = t.world();
                t.check(
                    world.isAirBlock(x, upper, z) && world.isAirBlock(x, upper - 1, z),
                    "the conjured door should be gone");
                t.check(!DimDoorsLinks.hasLink(world, x, upper, z), "its link should be gone, leaving no rift");
                World pocket = DimensionManager.getWorld(home[0].getDimension());
                t.check(
                    pocket.getBlock(home[0].getX(), home[0].getY(), home[0].getZ()) == DimDoors.personalDimDoor,
                    "the pocket should keep its own door");
            })
            .succeed();
    }

    /** A rift with a link of its own, gone after the test. */
    private static void rift(TestContext t, int x, int y, int z) {
        PocketManager.createDimensionData(t.world())
            .createLink(x, y, z, LinkType.POCKET, 0);
        t.world()
            .setBlock(x, y, z, DimDoors.blockRift);
        t.cleanup(() -> unrift(t.world(), x, y, z));
    }

    private static void unrift(World world, int x, int y, int z) {
        DimDoorsLinks.close(world, x, y, z);
        if (DimDoorsLinks.isRift(world, x, y, z)) world.setBlockToAir(x, y, z);
    }

    private static float riftSize(World world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityRift rift ? rift.size : -1;
    }

    private static PlayerSpellData data(TestPlayer player) {
        return PlayerSpellData.getOrCreate(player.entity());
    }

    @GameTest(description = "A sneaking cast of Spectral Pocket Door at one of its doors dispels it, for no mana")
    public static void sneakCastingDispelsASpectralDoorForNothing(TestContext t) {
        TestPlayer caster = t.player("Dispeller", -1, -2)
            .list();
        int x = floor(t.x(0)), y = floor(t.y(-1)), z = floor(t.z(0));
        int upper = y + 2;
        industries.angelic.uraltezauber.common.magic.MagicStats stats = industries.angelic.uraltezauber.common.magic.MagicStats
            .getOrCreate(caster.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                SpellCastResult placed = cast(caster.lookAt(x + .5, y + 1, z + .5), SpellIds.SPECTRAL_POCKET_DOOR);
                t.check(placed.isSuccess(), "the door should be placed, got " + placed);
                net.minecraft.item.ItemStack stack = new net.minecraft.item.ItemStack(
                    industries.angelic.uraltezauber.common.item.ModItems.ADVANCED_WAND);
                industries.angelic.uraltezauber.api.wand.WandItem wand = (industries.angelic.uraltezauber.api.wand.WandItem) stack
                    .getItem();
                industries.angelic.uraltezauber.api.wand.WandData.setSpell(
                    stack,
                    wand.getManaCapacity(stack),
                    wand.getSpellSlotCount(stack),
                    0,
                    SpellIds.SPECTRAL_POCKET_DOOR);
                caster.hold(0, stack);
                stats.setInflux(0);
                stats.setReserve(50);
                caster.lookAt(x + .5, upper - .5, z + .5);
                caster.entity()
                    .setSneaking(true);
                SpellCastResult dispelled = industries.angelic.uraltezauber.common.magic.ChanneledCasting.request(
                    caster.entity(),
                    industries.angelic.uraltezauber.common.compat.hand.CastingHand.MAIN_HAND,
                    SpellIds.SPECTRAL_POCKET_DOOR,
                    0,
                    industries.angelic.uraltezauber.common.magic.ChanneledCasting.Action.TAP);
                caster.entity()
                    .setSneaking(false);
                t.check(dispelled.isSuccess(), "the sneaking cast should dispel it, got " + dispelled);
                t.check(
                    t.world()
                        .getBlock(x, upper, z) != DimDoorsContent.SPECTRAL_POCKET_DOOR,
                    "the door should be gone");
                t.checkNear(50, stats.getReserve(), "dispelling costs nothing");
            })
            .succeed();
    }

    private static SpellCastResult cast(TestPlayer caster, ResourceLocation spell) {
        return SpellCasting.castCommand(caster.entity(), spell);
    }

    private static int floor(double value) {
        return MathHelper.floor_double(value);
    }
}
