package org.fentanylsolutions.uraltezauber.gametest;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemDoor;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.api.DimDoorsLinks;
import org.dimdev.dimdoors.core.DDTeleporter;
import org.dimdev.dimdoors.core.DimLink;
import org.dimdev.dimdoors.core.LinkType;
import org.dimdev.dimdoors.core.PocketManager;
import org.dimdev.dimdoors.util.Point4D;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityExpiringSpellBlock;
import org.fentanylsolutions.uraltezauber.compat.dimdoors.DimDoorsContent;

/**
 * In-world tests of Spectral Warp Door, run with {@code /uztest spectralwarpdoor}. Registered only when Dimensional
 * Doors is loaded.
 */
public final class SpectralWarpDoorGameTests {

    private SpectralWarpDoorGameTests() {}

    @GameTest(description = "Outside a pocket and away from rifts, the spell conjures nothing")
    public static void doesNothingOutsidePockets(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, 0)
            .list();
        int bx = floor(t.x(0)), by = floor(t.y(-1)), bz = floor(t.z(2));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                SpellCastResult result = cast(caster.lookAt(bx + .5, by + 1, bz + .5));
                t.check(!result.isSuccess(), "the cast should fail in the overworld, got " + result);
                t.check(
                    t.world()
                        .getBlock(bx, by + 1, bz) != DimDoorsContent.SPECTRAL_WARP_DOOR,
                    "no door should be placed");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "In a pocket the door leads out, and at its time both ends vanish")
    public static void leadsOutOfPocketAndLeavesNothing(TestContext t) {
        TestPlayer caster = t.player("Caster", -1, 0)
            .list();
        TestPlayer traveller = t.player("Traveller", 1, 0)
            .list();
        DimLink[] entrance = new DimLink[1];
        int[] near = new int[4];
        Point4D[] far = new Point4D[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // A Dimensional Door, walked through as Dimensional Doors does, leads into a fresh pocket
                int lx = floor(t.x(0)), ly = floor(t.y(1)), lz = floor(t.z(3));
                ItemDoor.placeDoorBlock(t.world(), lx, ly - 1, lz, 0, DimDoors.dimensionalDoor);
                entrance[0] = PocketManager.getLink(lx, ly, lz, t.world());
                t.check(entrance[0] != null, "the Dimensional Door should have a link");
                t.cleanup(() -> {
                    DimDoorsLinks.close(t.world(), lx, ly, lz);
                    t.world()
                        .setBlockToAir(lx, ly, lz);
                    t.world()
                        .setBlockToAir(lx, ly - 1, lz);
                });
                DDTeleporter.traverseDimDoor(t.world(), entrance[0], caster.entity(), DimDoors.dimensionalDoor);
                DDTeleporter.traverseDimDoor(t.world(), entrance[0], traveller.entity(), DimDoors.dimensionalDoor);
                t.check(DimDoorsLinks.isPocket(caster.entity().worldObj), "the caster should be in a pocket");
            })
            .waitTicks(5)
            .then(() -> {
                EntityPlayerMP p = caster.entity();
                World pocket = p.worldObj;
                // The floor two blocks ahead of the pocket's entrance
                double yaw = Math.toRadians(p.rotationYaw);
                int bx = floor(p.posX - Math.sin(yaw) * 2), bz = floor(p.posZ + Math.cos(yaw) * 2);
                int by = floor(p.boundingBox.minY) - 1;
                SpellCastResult result = cast(caster.lookAt(bx + .5, by + 1, bz + .5));
                t.check(result.isSuccess(), "the cast should succeed in a pocket, got " + result);
                near[0] = pocket.provider.dimensionId;
                near[1] = bx;
                near[2] = by + 2;
                near[3] = bz;
                t.check(
                    pocket.getBlock(bx, by + 2, bz) == DimDoorsContent.SPECTRAL_WARP_DOOR,
                    "a spectral warp door should stand on the floor");
                DimLink exit = PocketManager.getLink(bx, by + 2, bz, pocket);
                t.check(
                    exit != null && exit.linkType() == LinkType.SAFE_EXIT,
                    "like a Warp Door's, it should be a safe exit");
                t.check(
                    DimDoors.blockRift.isModBlockImmune(pocket, bx, by + 2, bz),
                    "the door should be spared by rift regeneration");
                DDTeleporter.traverseDimDoor(pocket, exit, traveller.entity(), DimDoorsContent.SPECTRAL_WARP_DOOR);
                far[0] = exit.destination();
                t.check(far[0] != null, "the safe exit should be built");
                World farWorld = DimensionManager.getWorld(far[0].getDimension());
                t.check(
                    farWorld.getBlock(far[0].getX(), far[0].getY(), far[0].getZ())
                        == DimDoorsContent.SPECTRAL_WARP_DOOR,
                    "the far end should be a spectral warp door too");
                t.check(
                    DimDoorsLinks.hasLink(farWorld, far[0].getX(), far[0].getY(), far[0].getZ()),
                    "the far end should link back");
                // Where the exit stands over open air, its platform is spectral and fades with the doors
                int px = far[0].getX(), py = far[0].getY() + 6, pz = far[0].getZ();
                t.cleanup(() -> farWorld.setBlockToAir(px, py, pz));
                DimDoorsContent.SPECTRAL_WARP_DOOR.placeExitPlatformBlock(farWorld, px, py, pz, exit.source());
                t.check(farWorld.getBlock(px, py, pz) == ModBlocks.SPECTRAL_BLOCK, "the platform should be spectral");
                t.check(
                    farWorld.getTileEntity(px, py, pz) instanceof TileEntityExpiringSpellBlock block
                        && block.getLifetimeTicks() > 1100
                        && block.getLifetimeTicks() <= 1200,
                    "the platform should last as long as the doors");
            })
            .then(() -> {
                // The spell's lifespan runs on world time; move it past the doors' end
                t.world()
                    .getWorldInfo()
                    .incrementTotalWorldTime(
                        t.world()
                            .getTotalWorldTime() + 1300);
            })
            .waitTicks(3)
            .then(() -> {
                World pocket = DimensionManager.getWorld(near[0]);
                World farWorld = DimensionManager.getWorld(far[0].getDimension());
                t.check(pocket.isAirBlock(near[1], near[2], near[3]), "the conjured door should be gone");
                t.check(pocket.isAirBlock(near[1], near[2] - 1, near[3]), "its lower half should be gone");
                t.check(!DimDoorsLinks.hasLink(pocket, near[1], near[2], near[3]), "its link should be gone");
                t.check(
                    farWorld.isAirBlock(far[0].getX(), far[0].getY(), far[0].getZ()),
                    "the far door should be gone");
                t.check(
                    !DimDoorsLinks.hasLink(farWorld, far[0].getX(), far[0].getY(), far[0].getZ()),
                    "the far door's link should be gone");
                t.check(
                    farWorld.isAirBlock(far[0].getX(), far[0].getY() + 6, far[0].getZ()),
                    "the spectral platform should be gone");
            })
            .succeed();
    }

    @GameTest(description = "Set on a rift, the door uses its link; dispelling it gives the rift back")
    public static void onRiftBorrowsAndRestoresTheRift(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int rx = floor(t.x(0)), ry = floor(t.y(1)), rz = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                PocketManager.createDimensionData(t.world())
                    .createLink(rx, ry, rz, LinkType.POCKET, 0);
                t.cleanup(() -> DimDoorsLinks.close(t.world(), rx, ry, rz));
                t.world()
                    .setBlock(rx, ry, rz, DimDoors.blockRift);
                SpellCastResult result = cast(caster.lookAt(rx + .5, ry + .5, rz + .5));
                t.check(result.isSuccess(), "the cast at a rift should succeed, got " + result);
                t.check(
                    t.world()
                        .getBlock(rx, ry, rz) == DimDoorsContent.SPECTRAL_WARP_DOOR
                        && t.world()
                            .getBlock(rx, ry - 1, rz) == DimDoorsContent.SPECTRAL_WARP_DOOR,
                    "the door's upper half should take the rift's place");
                t.check(DimDoorsLinks.hasLink(t.world(), rx, ry, rz), "the rift's link should stay");
                caster.entity()
                    .setSneaking(true);
                result = cast(caster.lookAt(rx + .5, ry + .5, rz + .5));
                t.check(result.isSuccess(), "sneak-casting at the door should dispel it, got " + result);
                t.check(DimDoorsLinks.isRift(t.world(), rx, ry, rz), "the rift should be back");
                t.check(
                    t.world()
                        .isAirBlock(rx, ry - 1, rz),
                    "the door's lower half should be gone");
                t.check(DimDoorsLinks.hasLink(t.world(), rx, ry, rz), "the rift should keep its link");
            })
            .succeed();
    }

    @GameTest(description = "A stabilized rift a door was set on is still stable once the door is gone")
    public static void onRiftKeepsTheRiftStable(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int rx = floor(t.x(0)), ry = floor(t.y(1)), rz = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                PocketManager.createDimensionData(t.world())
                    .createLink(rx, ry, rz, LinkType.POCKET, 0);
                t.cleanup(() -> DimDoorsLinks.close(t.world(), rx, ry, rz));
                t.world()
                    .setBlock(rx, ry, rz, DimDoors.blockRift);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(DimDoorsLinks.stabilizeRift(t.world(), rx, ry, rz), "the rift should stabilize");
                t.check(cast(caster.lookAt(rx + .5, ry + .5, rz + .5)).isSuccess(), "the door should be conjured");
                caster.entity()
                    .setSneaking(true);
                t.check(cast(caster.lookAt(rx + .5, ry + .5, rz + .5)).isSuccess(), "the door should be dispelled");
                t.check(DimDoorsLinks.isRift(t.world(), rx, ry, rz), "the rift should be back");
            })
            .waitTicks(3)
            .then(() -> t.check(DimDoorsLinks.isStabilized(t.world(), rx, ry, rz), "the rift should still be stable"))
            .succeed();
    }

    @GameTest(description = "A rift that is closing takes no door, as with a door placed by hand")
    public static void closingRiftTakesNoDoor(TestContext t) {
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int rx = floor(t.x(0)), ry = floor(t.y(1)), rz = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                PocketManager.createDimensionData(t.world())
                    .createLink(rx, ry, rz, LinkType.POCKET, 0);
                t.cleanup(() -> DimDoorsLinks.close(t.world(), rx, ry, rz));
                t.world()
                    .setBlock(rx, ry, rz, DimDoors.blockRift);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(DimDoorsLinks.closeRift(t.world(), rx, ry, rz, false), "the rift should start closing");
                SpellCastResult result = cast(caster.lookAt(rx + .5, ry + .5, rz + .5));
                t.check(!result.isSuccess(), "the cast at a closing rift should fail, got " + result);
                t.check(
                    DimDoorsLinks.isRift(t.world(), rx, ry, rz) && DimDoorsLinks.isClosing(t.world(), rx, ry, rz),
                    "the rift should still be closing");
            })
            .succeed();
    }

    @GameTest(description = "The door faces and hinges like a door placed by hand, here against a wall")
    public static void facesAndHingesLikeAHandPlacedDoor(TestContext t) {
        // South of the door, facing north toward it: vanilla's orientation 1 puts its right side to the west
        TestPlayer caster = t.player("Caster", 0, -3)
            .list();
        int rx = floor(t.x(0)), ry = floor(t.y(1)), rz = floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                PocketManager.createDimensionData(t.world())
                    .createLink(rx, ry, rz, LinkType.POCKET, 0);
                t.cleanup(() -> DimDoorsLinks.close(t.world(), rx, ry, rz));
                t.world()
                    .setBlock(rx, ry, rz, DimDoors.blockRift);
                t.setBlock(-1, 0, 0, Blocks.stone);
                t.setBlock(-1, 1, 0, Blocks.stone);
                SpellCastResult result = cast(caster.lookAt(rx + .5, ry + .5, rz + .5));
                t.check(result.isSuccess(), "the cast should succeed, got " + result);
                int expected = MathHelper.floor_double((caster.entity().rotationYaw + 180F) * 4F / 360F - 0.5D) & 3;
                t.check(
                    (t.world()
                        .getBlockMetadata(rx, ry - 1, rz) & 3) == expected,
                    "the door should face the caster as a hand-placed door does");
                t.check(
                    (t.world()
                        .getBlockMetadata(rx, ry, rz) & 1) == 1,
                    "with a wall on its right, the door should hinge on the right");
            })
            .succeed();
    }

    private static SpellCastResult cast(TestPlayer caster) {
        return SpellCasting.castCommand(caster.entity(), SpellIds.SPECTRAL_WARP_DOOR);
    }

    private static int floor(double value) {
        return MathHelper.floor_double(value);
    }
}
