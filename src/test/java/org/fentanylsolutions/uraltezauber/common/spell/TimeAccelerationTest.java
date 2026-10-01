package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.junit.Test;

public class TimeAccelerationTest {

    @Test
    public void officialPotencyCurveAndSafetyCap() {
        assertEquals(1, TimeAcceleration.extraTicks(1, 1));
        assertEquals(2, TimeAcceleration.extraTicks(1.3, 1));
        assertEquals(3, TimeAcceleration.extraTicks(2, 1));
        assertEquals(8, TimeAcceleration.extraTicks(100, 1));
        assertEquals(0, TimeAcceleration.extraTicks(0, 1));
        assertEquals(0, TimeAcceleration.extraTicks(Double.NaN, 1));
    }

    @Test
    public void nativeEntityAndRandomBlockTicksRespectOneSharedBudget() {
        var world = new BlockSpellTestWorld();
        var owner = OwnerIdentity.of(UUID.randomUUID());
        CounterEntity entity = new CounterEntity(world);
        entity.setPosition(0, 64, 0);
        world.loadedEntityList.add(entity);
        var block = new CounterBlock();
        world.setBlock(0, 64, 0, block, 0, 2);
        assertEquals(4, TimeAcceleration.advance(owner, world, 0, 64, 0, 2, 2, 20));
        assertEquals(2, entity.updates);
        assertEquals(2, entity.ticksExisted);
        assertEquals(2, block.updates);
        assertEquals(1, TimeAcceleration.advance(owner, world, 0, 64, 0, 2, 8, 1));
        assertEquals(3, entity.updates);
        assertEquals(2, block.updates);
    }

    @Test
    public void replacementAfterFirstTickIsNotTickedAgainFromStaleCache() {
        var world = new BlockSpellTestWorld();
        var owner = OwnerIdentity.of(UUID.randomUUID());
        var replacement = new CounterBlock();
        var block = new CounterBlock() {

            @Override
            public void updateTick(World world, int x, int y, int z, java.util.Random random) {
                super.updateTick(world, x, y, z, random);
                world.setBlock(x, y, z, replacement, 0, 2);
            }
        };
        world.setBlock(0, 64, 0, block, 0, 2);
        assertEquals(1, TimeAcceleration.advance(owner, world, 0, 64, 0, 2, 8, 20));
        assertEquals(1, block.updates);
        assertEquals(0, replacement.updates);
    }

    private static class CounterBlock extends Block {

        int updates;

        CounterBlock() {
            super(Material.rock);
            setTickRandomly(true);
        }

        @Override
        public void updateTick(World world, int x, int y, int z, java.util.Random random) {
            updates++;
        }
    }

    private static final class CounterEntity extends Entity {

        int updates;

        CounterEntity(World world) {
            super(world);
        }

        @Override
        public void onUpdate() {
            updates++;
        }

        @Override
        protected void entityInit() {}

        @Override
        protected void readEntityFromNBT(NBTTagCompound nbt) {}

        @Override
        protected void writeEntityToNBT(NBTTagCompound nbt) {}
    }
}
