package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntitySpellShulkerBulletTest {

    @Test
    public void savedBulletPreservesOwnerExpiryAndTargetCourse() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var bullet = new EntitySpellShulkerBullet(world);
        var owner = OwnerIdentity.of(new EntityPig(world));
        bullet.initialize(owner, 2, 65.5, 3, 600, .15625, 4, 0);
        NBTTagCompound tag = new NBTTagCompound();
        bullet.writeEntityToNBT(tag);
        tag.setString(
            "target",
            java.util.UUID.randomUUID()
                .toString());
        tag.setInteger("course", 5);
        tag.setInteger("steps", 30);
        tag.setDouble("desiredX", .2);
        var loaded = new EntitySpellShulkerBullet(world);
        loaded.readEntityFromNBT(tag);
        NBTTagCompound saved = new NBTTagCompound();
        loaded.writeEntityToNBT(saved);
        assertEquals(tag.getString("target"), saved.getString("target"));
        assertEquals(30, saved.getInteger("steps"));
        assertEquals(.2, saved.getDouble("desiredX"), 0);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(600, loaded.remaining(0), 0);
        var buffer = Unpooled.buffer();
        loaded.writeSpawnData(buffer);
        var client = new EntitySpellShulkerBullet(world);
        client.readSpawnData(buffer);
        assertEquals(.3125, client.width, 0);
        assertTrue(client.canBeCollidedWith());
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void acceleratedCourseIsBounded() {
        assertEquals(.15375, EntitySpellShulkerBullet.accelerated(.15), 1e-8);
        assertEquals(1, EntitySpellShulkerBullet.accelerated(2), 0);
        assertEquals(-1, EntitySpellShulkerBullet.accelerated(-2), 0);
    }
}
