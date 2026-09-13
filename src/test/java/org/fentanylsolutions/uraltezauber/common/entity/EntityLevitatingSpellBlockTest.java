package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityLevitatingSpellBlockTest {

    private static final Block TEST_BLOCK = new Block(Material.rock) {};
    static {
        // Plain JUnit has no FML LaunchClassLoader. Populate only the isolated registry, not GameData/Loader.
        try {
            var add = Block.blockRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            add.setAccessible(true);
            add.invoke(Block.blockRegistry, 4094, "uraltezauber:test_carrier", TEST_BLOCK);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Test
    public void blockStateOwnerAndExpiryRoundTripWithoutEarlyPlacement() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = OwnerIdentity.of(new EntityPig(world));
        var block = new EntityLevitatingSpellBlock(world);
        block.initialize(owner, 2.5, 64, 3.5, 600, .49, 4, 0);
        block.configure(TEST_BLOCK, 3);
        assertFalse(block.noClip);
        assertTrue(block.canBeCollidedWith());
        assertEquals(64, block.boundingBox.minY, 0);
        var tag = new NBTTagCompound();
        block.writeEntityToNBT(tag);
        world.setTotalWorldTime(200);
        var loaded = new EntityLevitatingSpellBlock(world);
        loaded.readEntityFromNBT(tag);
        assertSame(TEST_BLOCK, loaded.getBlock());
        assertEquals(3, loaded.getMetadata());
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(500, loaded.remaining(0), 0);
        loaded.suspend(owner);
        var saved = new NBTTagCompound();
        loaded.writeEntityToNBT(saved);
        assertEquals(205, saved.getLong("suspendedUntil"));
        // Actively holding the block refreshes its lifetime instead of expiring mid-grab.
        assertEquals(800, saved.getLong("expiresAt"));
        var buffer = Unpooled.buffer();
        loaded.writeSpawnData(buffer);
        var client = new EntityLevitatingSpellBlock(world);
        client.readSpawnData(buffer);
        assertSame(TEST_BLOCK, client.getBlock());
        assertEquals(3, client.getMetadata());
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void inventoryBlocksCannotEnterTheDetachmentPath() {
        var block = new EntityLevitatingSpellBlock(new SpellTestWorld());
        Block machine = new Block(Material.rock) {

            @Override
            public boolean hasTileEntity(int metadata) {
                return true;
            }
        };
        assertThrows(IllegalArgumentException.class, () -> block.configure(machine, 0));
        assertThrows(IllegalArgumentException.class, () -> block.configure(null, 0));
    }

    @Test
    public void fastBlocksScaleDamageButStationaryBlocksNeverHurt() {
        assertEquals(0, EntityLevitatingSpellBlock.collisionDamage(4, .19), 0);
        assertEquals(2, EntityLevitatingSpellBlock.collisionDamage(4, .2), 0);
        assertEquals(4, EntityLevitatingSpellBlock.collisionDamage(4, .4), 0);
        assertEquals(4, EntityLevitatingSpellBlock.collisionDamage(4, 10), 0);
    }
}
