package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class RingOfFireBehaviorTest {

    private static final Block SOLID = new TestBlock(Material.rock);
    private static final Block AIR = new TestBlock(Material.air);

    @Test
    public void positionalCastUsesOfficialLowerFirstOneBlockFloorSearch() {
        TestWorld world = new TestWorld(4, 6);

        assertEquals(Integer.valueOf(5), RingOfFireBehavior.nearestFloor(world, 0, 5, 0));
        assertNull(RingOfFireBehavior.nearestFloor(new TestWorld(), 0, 5, 0));
    }

    private static final class TestWorld extends World {

        private final int[] solidY;

        private TestWorld(int... solidY) {
            super(
                null,
                "ring-of-fire-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
            this.solidY = solidY;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            for (int solid : solidY) {
                if (y == solid) {
                    return SOLID;
                }
            }
            return AIR;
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

    private static final class TestBlock extends Block {

        private TestBlock(Material material) {
            super(material);
        }
    }
}
