package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class SpellBehaviorTargetsTest {

    @Test
    public void findsNearestLivingEntityInsideFlooredOriginBlock() {
        TestWorld world = new TestWorld();
        EntityZombie farther = new EntityZombie(world);
        farther.setPosition(1.8, 2.5, 3.5);
        EntityZombie nearer = new EntityZombie(world);
        nearer.setPosition(1.25, 2.5, 3.5);
        world.candidates.add(farther);
        world.candidates.add(nearer);

        assertSame(nearer, SpellBehaviorTargets.nearestInOriginBlock(world, 1.2, 2.5, 3.5));
        assertEquals(1, world.lastArea.minX, 0);
        assertEquals(2, world.lastArea.minY, 0);
        assertEquals(3, world.lastArea.minZ, 0);
        assertEquals(2, world.lastArea.maxX, 0);
        assertEquals(3, world.lastArea.maxY, 0);
        assertEquals(4, world.lastArea.maxZ, 0);
    }

    @Test
    public void returnsNullWhenOriginBlockContainsNoLivingEntity() {
        assertNull(SpellBehaviorTargets.nearestInOriginBlock(new TestWorld(), -0.2, 4.9, -3.1));
    }

    private static final class TestWorld extends World {

        private final List<EntityLivingBase> candidates = new ArrayList<>();
        private AxisAlignedBB lastArea;

        private TestWorld() {
            super(
                null,
                "spell-behavior-targets-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> List<T> getEntitiesWithinAABB(Class<T> entityClass, AxisAlignedBB area) {
            lastArea = area;
            if (entityClass != EntityLivingBase.class) {
                return Collections.emptyList();
            }
            return (List<T>) (List<?>) candidates;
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
