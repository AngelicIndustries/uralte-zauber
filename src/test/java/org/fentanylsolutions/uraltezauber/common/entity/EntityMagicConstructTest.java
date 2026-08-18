package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class EntityMagicConstructTest {

    @Test
    public void clientPositionSyncDoesNotLiftAStationaryConstructOutOfNearbyTerrain() {
        CollisionWorld world = new CollisionWorld();
        TestConstruct construct = new TestConstruct(world);

        construct.setPositionAndRotation2(0.5, 64, 0.5, 30, 10, 3);

        assertEquals(0.5, construct.posX, 0);
        assertEquals(64, construct.posY, 0);
        assertEquals(0.5, construct.posZ, 0);
        assertEquals(30, construct.rotationYaw, 0);
        assertEquals(10, construct.rotationPitch, 0);
        assertEquals(0, world.collisionQueries);
    }

    private static final class TestConstruct extends EntityMagicConstruct {

        private TestConstruct(World world) {
            super(world);
        }
    }

    private static final class CollisionWorld extends World {

        private int collisionQueries;

        private CollisionWorld() {
            super(
                null,
                "magic-construct-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public List<AxisAlignedBB> getCollidingBoundingBoxes(Entity entity, AxisAlignedBB bounds) {
            collisionQueries++;
            return Collections.singletonList(AxisAlignedBB.getBoundingBox(0, 64, 0, 1, 65, 1));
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
