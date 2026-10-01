package org.fentanylsolutions.uraltezauber.common.minion;

import static org.junit.Assert.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockAir;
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

public class MinionSpawnFinderTest {

    @Test
    public void coordinateSearchDoesNotCrashBesideAnotherEntity() {
        var world = new CollisionWorld();
        // Outside the candidate body but inside vanilla's extra quarter-block collision search.
        var nearby = world.addMob(1.2, 0.5, false);
        var bounds = AxisAlignedBB.getBoundingBox(0.2, 64, 0.2, 0.8, 65.8, 0.8);
        assertTrue(world.checkNoEntityCollision(bounds));
        // Exercise the actual vanilla method to prove this fixture reproduces the reported crash.
        assertThrows(NullPointerException.class, () -> world.getCollidingBoundingBoxes(null, bounds));
        assertEquals(
            1,
            MinionSpawnFinder.find(world, 0.5, 64, 0.5, 0, 1)
                .size());
        assertEquals(
            1,
            MinionSpawnFinder.find(nearby, 1, 1)
                .size());
    }

    @Test
    public void coordinateSearchStillRejectsOccupiedSpace() {
        var world = new CollisionWorld();
        world.addMob(0.5, 0.5, false);
        assertTrue(
            MinionSpawnFinder.find(world, 0.5, 64, 0.5, 0, 1)
                .isEmpty());
    }

    @Test
    public void coordinateSearchStillRejectsSolidBodiesThatDoNotPreventSpawning() {
        var world = new CollisionWorld();
        var solid = world.addMob(0.5, 0.5, true);
        solid.preventEntitySpawning = false;
        assertTrue(
            MinionSpawnFinder.find(world, 0.5, 64, 0.5, 0, 1)
                .isEmpty());
    }

    @Test
    public void coordinateSearchStillRejectsPartialBlockCollisionAndLiquid() {
        var world = new CollisionWorld();
        world.obstacle = new Block(Material.plants) {};
        assertTrue(
            MinionSpawnFinder.find(world, 0.5, 64, 0.5, 0, 1)
                .isEmpty());
        world.obstacle = new BlockAir() {};
        world.liquid = true;
        assertTrue(
            MinionSpawnFinder.find(world, 0.5, 64, 0.5, 0, 1)
                .isEmpty());
    }

    /** Uses vanilla ray, block and entity collision methods; only chunk-backed storage is replaced. */
    private static final class CollisionWorld extends World {

        private static final Block AIR = new BlockAir() {};
        private static final Block FLOOR = new Block(Material.rock) {};
        private final List<Entity> entities = new ArrayList<>();
        private Block obstacle = AIR;
        private boolean liquid;

        private CollisionWorld() {
            super(
                null,
                "summon-collision-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        private EntityZombie addMob(double x, double z, boolean solid) {
            var mob = new EntityZombie(this) {

                @Override
                public AxisAlignedBB getBoundingBox() {
                    return solid ? boundingBox : super.getBoundingBox();
                }
            };
            mob.setPosition(x, 64, z);
            entities.add(mob);
            return mob;
        }

        @Override
        public List<Entity> getEntitiesWithinAABBExcludingEntity(Entity excluded, AxisAlignedBB bounds) {
            var result = new ArrayList<Entity>();
            for (Entity entity : entities)
                if (entity != excluded && entity.boundingBox.intersectsWith(bounds)) result.add(entity);
            return result;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return y == 63 ? FLOOR : y == 65 ? obstacle : AIR;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return 0;
        }

        @Override
        public boolean blockExists(int x, int y, int z) {
            return y >= 0 && y < 256;
        }

        @Override
        public boolean isAnyLiquid(AxisAlignedBB bounds) {
            return liquid;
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
