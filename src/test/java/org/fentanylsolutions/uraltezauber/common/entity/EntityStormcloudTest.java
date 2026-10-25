package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityStormcloudTest {

    @Test
    public void cloudHeightAndSavedExpiryDoNotDependOnSpawnCorrectionTicks() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = OwnerIdentity.of(new EntityPig(world));
        var cloud = new EntityStormcloud(world);
        cloud.initialize(owner, 2, 69, 3, 600, 3, 8, 0);
        assertEquals(6, cloud.width, 0);
        assertEquals(2, cloud.height, 0);
        assertEquals(69, cloud.boundingBox.minY, 0);
        cloud.setLocationAndAngles(2, 69, 3, 0, 0);
        assertEquals(69, cloud.boundingBox.minY, 0);
        var data = new NBTTagCompound();
        cloud.writeEntityToNBT(data);
        var loaded = new EntityStormcloud(world);
        loaded.readEntityFromNBT(data);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(700, data.getLong("expiresAt"));
        var buffer = Unpooled.buffer();
        cloud.writeSpawnData(buffer);
        var client = new EntityStormcloud(world);
        client.setPosition(2, 69, 3);
        client.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        assertEquals(69, client.boundingBox.minY, 0);
        assertEquals(6, client.width, 0);
        assertEquals(600, client.remaining(0), 0);
        cloud.prolongLifetime(40);
        world.setTotalWorldTime(710);
        cloud.writeEntityToNBT(data);
        assertEquals(30, cloud.remaining(0), 0);
        assertEquals(640, cloud.getLifetime()); // Both expiry clocks must extend, not just the visual clock.
        assertEquals(740, data.getLong("expiresAt"));
        loaded.readEntityFromNBT(data);
        assertEquals(30, loaded.remaining(0), 0);
        assertEquals(640, loaded.getLifetime());
    }

    @Test
    public void strikesFollowTargetsIndependentAges() {
        assertTrue(EntityStormcloud.strikeDue(150));
        assertTrue(EntityStormcloud.strikeDue(300));
        assertFalse(EntityStormcloud.strikeDue(149));
        assertFalse(EntityStormcloud.strikeDue(151));
    }
}
