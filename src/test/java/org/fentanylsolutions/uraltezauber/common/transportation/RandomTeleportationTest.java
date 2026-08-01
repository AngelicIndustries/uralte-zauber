package org.fentanylsolutions.uraltezauber.common.transportation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class RandomTeleportationTest {

    @Test
    public void choosesTheIntendedDistanceBetweenBothEndpoints() {
        assertEquals(8, RandomTeleportation.selectDistance(8, 16, 1, 0), 0);
        assertEquals(12, RandomTeleportation.selectDistance(8, 16, 1, 0.5), 0);
        assertEquals(16, RandomTeleportation.selectDistance(8, 16, 1, 1), 0);
    }

    @Test
    public void blastModifierScalesTheEntireSelectedDistance() {
        assertEquals(16, RandomTeleportation.selectDistance(8, 16, 2, 0), 0);
        assertEquals(32, RandomTeleportation.selectDistance(8, 16, 2, 1), 0);
    }

    @Test
    public void rejectsInvertedAndUnboundedRanges() {
        assertTrue(RandomTeleportation.isSupported(8, 16, 1));
        assertFalse(RandomTeleportation.isSupported(16, 8, 1));
        assertFalse(RandomTeleportation.isSupported(8, 16, 65));
        assertFalse(RandomTeleportation.isSupported(8, Double.POSITIVE_INFINITY, 1));
    }

    @Test
    public void placesTheWholeEntityOnTheNearestClearFloor() {
        TestWorld world = new TestWorld(false);
        EntityZombie target = new EntityZombie(world);
        target.setPosition(0, 64, 0);

        assertTrue(RandomTeleportation.teleport(target, 8, 16, 1));

        assertEquals(64, target.posY, 0);
        double horizontalDistance = Math.sqrt(target.posX * target.posX + target.posZ * target.posZ);
        assertTrue(horizontalDistance >= 7);
        assertTrue(horizontalDistance <= 17);
    }

    @Test
    public void refusesADestinationThatCollidesWithTheTargetSizedBounds() {
        TestWorld world = new TestWorld(true);
        EntityZombie target = new EntityZombie(world);
        target.setPosition(0, 64, 0);

        assertFalse(RandomTeleportation.teleport(target, 8, 16, 1));
        assertEquals(0, target.posX, 0);
        assertEquals(64, target.posY, 0);
        assertEquals(0, target.posZ, 0);
    }

    private static final class TestWorld extends World {

        private static final Block FLOOR = new Block(Material.rock) {};
        private static final Block AIR = new Block(Material.air) {

            @Override
            public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
                return null;
            }
        };

        private final boolean obstructed;

        private TestWorld(boolean obstructed) {
            super(
                null,
                "random-teleportation-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
            this.obstructed = obstructed;
            rand.setSeed(1);
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return y == 63 ? FLOOR : AIR;
        }

        @Override
        public boolean blockExists(int x, int y, int z) {
            return true;
        }

        @Override
        public List<AxisAlignedBB> getCollidingBoundingBoxes(Entity entity, AxisAlignedBB bounds) {
            return obstructed ? Collections.singletonList(bounds.copy()) : Collections.emptyList();
        }

        @Override
        public boolean checkNoEntityCollision(AxisAlignedBB bounds, Entity excluded) {
            return true;
        }

        @Override
        public boolean isAnyLiquid(AxisAlignedBB bounds) {
            return false;
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
