package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Test;

public class IceSpikesBehaviorTest {

    private static final Block SOLID = new TestBlock(true);
    private static final Block AIR = new TestBlock(false);

    @Test
    public void nearestSurfaceUsesNormalCubeBoundaryAndLowerFirstTieBreaking() {
        TestWorld vertical = new TestWorld().solid(0, 64, 0)
            .solid(0, 66, 0);
        assertEquals(Integer.valueOf(65), IceSpikesBehavior.nearestSurface(vertical, 0, 65, 0, ForgeDirection.UP, 2));
        assertEquals(Integer.valueOf(64), IceSpikesBehavior.nearestSurface(vertical, 0, 63, 0, ForgeDirection.DOWN, 2));

        TestWorld horizontal = new TestWorld().solid(4, 20, 7);
        assertEquals(
            Integer.valueOf(5),
            IceSpikesBehavior.nearestSurface(horizontal, 5, 20, 7, ForgeDirection.EAST, 2));
        assertNull(IceSpikesBehavior.nearestSurface(new TestWorld(), 5, 20, 7, ForgeDirection.EAST, 2));
    }

    private static final class TestWorld extends World {

        private final Set<String> solids = new HashSet<>();

        private TestWorld() {
            super(
                null,
                "ice-spikes-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        private TestWorld solid(int x, int y, int z) {
            solids.add(x + ":" + y + ":" + z);
            return this;
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return solids.contains(x + ":" + y + ":" + z) ? SOLID : AIR;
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

        private final boolean normalCube;

        private TestBlock(boolean normalCube) {
            super(normalCube ? Material.rock : Material.air);
            this.normalCube = normalCube;
        }

        @Override
        public boolean isNormalCube(IBlockAccess world, int x, int y, int z) {
            return normalCube;
        }
    }
}
