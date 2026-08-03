package org.fentanylsolutions.uraltezauber.common.transportation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class TeleportationSpaceTest {

    @Test
    public void preservesExactDestinationWhenTheBoundingCuboidIsClear() {
        TestWorld world = new TestWorld();
        TestEntity entity = new TestEntity(world, 0.6F, 1.8F);
        entity.setPosition(0, 0, 0);
        Vec3 destination = Vec3.createVectorHelper(4.5, 7, -2.5);

        Vec3 result = TeleportationSpace.find(entity, destination);

        assertEquals(destination.xCoord, result.xCoord, 0);
        assertEquals(destination.yCoord, result.yCoord, 0);
        assertEquals(destination.zCoord, result.zCoord, 0);
    }

    @Test
    public void returnsNullWhenNoCandidateCanContainANormalCaster() {
        TestWorld world = new TestWorld();
        world.addSolid(4, 7, -3);
        TestEntity entity = new TestEntity(world, 0.6F, 1.8F);
        entity.setPosition(0, 0, 0);

        assertNull(TeleportationSpace.find(entity, Vec3.createVectorHelper(4.5, 7, -2.5)));
    }

    @Test
    public void choosesTheNearestRemainingBlockPositionForLargeEntities() {
        TestWorld world = new TestWorld();
        world.addSolid(1, 1, 0);
        TestEntity entity = new TestEntity(world, 2, 1);
        entity.setPosition(0, 0, 0);

        Vec3 result = TeleportationSpace.find(entity, Vec3.createVectorHelper(2.5, 1, 0.5));

        assertEquals(3.5, result.xCoord, 0);
        assertEquals(1, result.yCoord, 0);
        assertEquals(0.5, result.zCoord, 0);
    }

    private static final class TestEntity extends Entity {

        private TestEntity(World world, float width, float height) {
            super(world);
            setSize(width, height);
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound tag) {}
    }

    private static final class TestWorld extends World {

        private final List<AxisAlignedBB> solids = new ArrayList<>();

        private TestWorld() {
            super(
                null,
                "teleportation-space-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        private void addSolid(int x, int y, int z) {
            solids.add(AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1));
        }

        @Override
        public List<AxisAlignedBB> func_147461_a(AxisAlignedBB query) {
            for (AxisAlignedBB solid : solids) {
                if (solid.intersectsWith(query)) {
                    return Collections.singletonList(solid);
                }
            }
            return Collections.emptyList();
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
