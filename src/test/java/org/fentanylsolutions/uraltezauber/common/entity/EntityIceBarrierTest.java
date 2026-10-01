package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.world.OrientedBarrierBounds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityIceBarrierTest {

    @Test
    public void animationKeepsNetworkOriginAnchoredAndReloadDoesNotRestartRise() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = new EntityPig(world);
        var barrier = new EntityIceBarrier(world);
        barrier.initializeBarrier(OwnerIdentity.of(owner), 3, 64, 4, 400, 1.5F, 1, 45);
        assertEquals(64, barrier.posY, 0);
        assertEquals(-2.25, barrier.extensionOffset(0), 0);
        assertFalse(barrier.canBeCollidedWith());
        world.setTotalWorldTime(110);
        barrier.setPosition(3, 64, 4);
        assertEquals(0, barrier.extensionOffset(0), 0);
        assertTrue(barrier.canBeCollidedWith());
        assertTrue(barrier.getBoundingBox() instanceof OrientedBarrierBounds);
        var tag = new NBTTagCompound();
        barrier.writeToNBT(tag);
        var saved = new EntityIceBarrier(world);
        saved.readFromNBT(tag);
        assertEquals(64, saved.posY, 0);
        assertEquals(0, saved.extensionOffset(0), 0);
        assertEquals(1.5, saved.getScale(), 0);
        var buffer = Unpooled.buffer();
        barrier.writeSpawnData(buffer);
        var client = new EntityIceBarrier(world);
        client.setLocationAndAngles(3, 64, 4, 45, 0);
        client.readSpawnData(buffer);
        assertEquals(64, client.posY, 0);
        assertEquals(0, client.extensionOffset(0), 0);
        assertEquals(45, client.rotationYaw, 0);
        assertEquals(owner.getUniqueID(), client.getSpellOwnerId());
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void risingAndSinkingAreBoundedAndShapeRejectsInvalidData() {
        assertEquals(-1.5, EntityIceBarrier.extensionOffset(0, 400, 1, 1), 0);
        assertEquals(-1, EntityIceBarrier.extensionOffset(2, 398, 1, 1), 0.000001);
        assertEquals(0, EntityIceBarrier.extensionOffset(4, 396, 1, 1), 0);
        assertEquals(-2.1, EntityIceBarrier.extensionOffset(401, 0, 1, 1), 0.000001);
        assertFalse(EntityIceBarrier.validShape(Float.NaN, 0));
        assertFalse(EntityIceBarrier.validShape(2, 101));
    }
}
