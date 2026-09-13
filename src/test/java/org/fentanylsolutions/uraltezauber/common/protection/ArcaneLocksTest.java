package org.fentanylsolutions.uraltezauber.common.protection;

import static org.junit.Assert.*;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;

import org.junit.Test;

public class ArcaneLocksTest {

    @Test
    public void newlyAttachedChestHalfCannotBypassOwnerOrExplosionProtection() {
        var world = new LockWorld();
        var left = new TileEntityChest();
        var right = new TileEntityChest();
        world.tiles.put(0, left);
        world.tiles.put(1, right);
        var owner = UUID.randomUUID();
        ArcaneLocks.setOwner(left, owner);
        assertEquals(
            2,
            ArcaneLocks.connected(world, 1, 64, 0)
                .size());
        assertTrue(
            ArcaneLocks
                .canBreak(org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity.of(owner), world, 1, 64, 0));
        assertFalse(
            ArcaneLocks.canBreak(
                org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity.of(UUID.randomUUID()),
                world,
                1,
                64,
                0));
        var explosion = new net.minecraft.world.Explosion(world, null, 0, 64, 0, 4);
        explosion.affectedBlockPositions.add(new net.minecraft.world.ChunkPosition(0, 64, 0));
        explosion.affectedBlockPositions.add(new net.minecraft.world.ChunkPosition(1, 64, 0));
        explosion.affectedBlockPositions.add(new net.minecraft.world.ChunkPosition(2, 64, 0));
        ArcaneLocks.INSTANCE.explosion(
            new net.minecraftforge.event.world.ExplosionEvent.Detonate(world, explosion, new java.util.ArrayList<>()));
        assertEquals(1, explosion.affectedBlockPositions.size());
        assertEquals(2, ((net.minecraft.world.ChunkPosition) explosion.affectedBlockPositions.get(0)).chunkPosX);
    }

    private static final class LockWorld extends net.minecraft.world.World {

        private final java.util.Map<Integer, net.minecraft.tileentity.TileEntity> tiles = new java.util.HashMap<>();
        private final net.minecraft.block.Block block = new net.minecraft.block.Block(
            net.minecraft.block.material.Material.wood) {};

        LockWorld() {
            super(
                null,
                "lock-test",
                net.minecraft.world.WorldProvider.getProviderForDimension(0),
                new net.minecraft.world.WorldSettings(
                    0,
                    net.minecraft.world.WorldSettings.GameType.SURVIVAL,
                    false,
                    false,
                    net.minecraft.world.WorldType.DEFAULT),
                new net.minecraft.profiler.Profiler());
        }

        @Override
        public boolean blockExists(int x, int y, int z) {
            return true;
        }

        @Override
        public net.minecraft.tileentity.TileEntity getTileEntity(int x, int y, int z) {
            return y == 64 && z == 0 ? tiles.get(x) : null;
        }

        @Override
        public net.minecraft.block.Block getBlock(int x, int y, int z) {
            return block;
        }

        @Override
        protected net.minecraft.world.chunk.IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public net.minecraft.entity.Entity getEntityByID(int id) {
            return null;
        }
    }

    @Test
    public void persistentOwnerUsesUuidValueAndDoesNotRequireAnOnlinePlayer() {
        var chest = new TileEntityChest();
        var id = UUID.randomUUID();
        ArcaneLocks.setOwner(chest, id);
        var tag = new NBTTagCompound();
        ArcaneLocks.write(chest, tag);
        var loaded = new TileEntityChest();
        ArcaneLocks.read(loaded, tag);
        assertEquals(id, ArcaneLocks.owner(loaded));
        ArcaneLocks.setOwner(loaded, null);
        ArcaneLocks.write(loaded, tag);
        assertNull(ArcaneLocks.owner(loaded));
        assertTrue(tag.hasNoTags());
    }

    @Test
    public void malformedSaveFailsClosedAndUnrelatedNbtIsPreserved() {
        var tile = new TileEntityChest();
        var tag = new NBTTagCompound();
        tag.setString("uraltezauberArcaneLockOwner", "invalid");
        tag.setInteger("customInventoryVersion", 42);
        ArcaneLocks.read(tile, tag);
        assertNotNull(ArcaneLocks.owner(tile));
        ArcaneLocks.write(tile, tag);
        assertEquals(42, tag.getInteger("customInventoryVersion"));
        ArcaneLocks.read(tile, new NBTTagCompound());
        assertNull(ArcaneLocks.owner(tile));
    }
}
