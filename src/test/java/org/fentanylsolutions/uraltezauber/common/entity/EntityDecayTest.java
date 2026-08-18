package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityDecayTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeEffectDurationAndTexture() {
        EntityZombie owner = new EntityZombie(null);
        EntityDecay original = new EntityDecay(null, OwnerIdentity.of(owner), 900, 320, 7);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityDecay decoded = new EntityDecay(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(900, decoded.getLifetime());
        assertEquals(320, decoded.getEffectDuration());
        assertEquals(7, decoded.getTextureIndex());
        assertEquals(2, decoded.width, 0);
        assertEquals(0.2, decoded.height, 0.0001);
    }

    @Test
    public void persistentDataRetainsResolvedState() {
        EntityZombie owner = new EntityZombie(null);
        EntityDecay original = new EntityDecay(null, OwnerIdentity.of(owner), 240, 480, 3);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityDecay decoded = new EntityDecay(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getLifetime());
        assertEquals(480, decoded.getEffectDuration());
        assertEquals(3, decoded.getTextureIndex());
    }

    @Test
    public void infectionAreaUsesOneBlockHorizontalRadius() {
        EntityZombie owner = new EntityZombie(null);
        EntityDecay decay = new EntityDecay(null, OwnerIdentity.of(owner), 400, 400, 0);
        decay.setPosition(0, 64, 0);
        EntityZombie target = new EntityZombie(null);

        target.setPosition(1, 100, 0);
        assertTrue(decay.isWithinPatch(target));
        target.setPosition(1.01, 64, 0);
        assertFalse(decay.isWithinPatch(target));
    }

    @Test
    public void patchFadesBeforeDisappearingAfterItsSupportingBlockIsBroken() {
        SupportWorld world = new SupportWorld();
        EntityZombie owner = new EntityZombie(world);
        EntityDecay decay = new EntityDecay(world, OwnerIdentity.of(owner), 0.5, 64, 0.5, 100, 400);

        tick(decay);
        assertFalse(decay.isDead);

        world.supportPresent = false;
        tick(decay);
        assertTrue(decay.isSupportFadeActive());
        assertEquals(1, decay.getSupportFadeFactor(0), 0);
        assertFalse(decay.isDead);

        for (int elapsed = 1; elapsed < EntityDecay.DISAPPEAR_TICKS; elapsed++) {
            tick(decay);
        }
        assertEquals(1D / EntityDecay.DISAPPEAR_TICKS, decay.getSupportFadeFactor(0), 0.0001);
        assertFalse(decay.isDead);

        tick(decay);
        assertEquals(0, decay.getSupportFadeFactor(0), 0);
        assertTrue(decay.isDead);
    }

    private static void tick(EntityDecay decay) {
        decay.ticksExisted++;
        decay.onUpdate();
    }

    private static final class SupportWorld extends World {

        private static final Block SUPPORT = new Block(Material.rock) {};
        private static final Block AIR = new Block(Material.air) {};

        private boolean supportPresent = true;

        private SupportWorld() {
            super(
                null,
                "decay-support-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return supportPresent && x == 0 && y == 63 && z == 0 ? SUPPORT : AIR;
        }

        @Override
        public <T> List<T> getEntitiesWithinAABB(Class<T> entityClass, net.minecraft.util.AxisAlignedBB bounds) {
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
