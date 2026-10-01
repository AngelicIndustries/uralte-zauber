package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.DragonBreathStats;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class DragonAndFangsTest {

    @Test
    public void cloudGrowthAndWaitAreIdenticalAcrossSpawnAndReload() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var cloud = new EntityDragonBreathCloud(world);
        var stats = DragonBreathStats.defaults();
        cloud.configure(stats);
        cloud.initialize(OwnerIdentity.of(new EntityPig(world)), 0, 64, 0, 620, 3, 6, 4);
        assertFalse(cloud.active());
        assertEquals(.5, cloud.height, 0);
        var tag = new NBTTagCompound();
        cloud.writeEntityToNBT(tag);
        world.setTotalWorldTime(420);
        var loaded = new EntityDragonBreathCloud(world);
        loaded.readEntityFromNBT(tag);
        assertTrue(loaded.active());
        assertEquals(5, loaded.activeRadius(0), 0);
        assertEquals(300, loaded.remaining(0), 0);
        var buffer = Unpooled.buffer();
        loaded.writeSpawnData(buffer);
        var client = new EntityDragonBreathCloud(world);
        client.readSpawnData(buffer);
        assertEquals(loaded.activeRadius(.5F), client.activeRadius(.5F), 0);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void fireballPersistsAccelerationAndAbsoluteExpiryWithoutDeflection() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = OwnerIdentity.of(new EntityPig(world));
        var fireball = new EntityDragonSpellFireball(
            world,
            owner,
            2,
            65,
            4,
            Vec3.createVectorHelper(0, -1, 0),
            .1,
            DragonBreathStats.defaults());
        var tag = new NBTTagCompound();
        fireball.writeEntityToNBT(tag);
        var loaded = new EntityDragonSpellFireball(world);
        loaded.readEntityFromNBT(tag);
        var saved = new NBTTagCompound();
        loaded.writeEntityToNBT(saved);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(-.1, saved.getDouble("accelY"), 0);
        assertEquals(700, saved.getLong("expiresAt"));
        assertFalse(loaded.canBeCollidedWith());
        var buffer = Unpooled.buffer();
        fireball.writeSpawnData(buffer);
        loaded.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void flightUsesVanillaAccelerationAndDrag() {
        assertEquals(.095, EntityDragonSpellFireball.nextVelocity(0, .1, false), 1e-9);
        assertEquals(.18525, EntityDragonSpellFireball.nextVelocity(.095, .1, false), 1e-9);
        assertEquals(.08, EntityDragonSpellFireball.nextVelocity(0, .1, true), 1e-9);
    }

    @Test
    public void fangsKeepFloorAndWarmupOnSpawnAndDoNotRepeatSavedBite() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var fangs = new EntitySpellFangs(world);
        fangs.initialize(OwnerIdentity.of(new EntityPig(world)), 0, 64, 0, 28, .25, 6, 0);
        fangs.delay(5);
        assertEquals(0, fangs.progress(0), 0);
        var tag = new NBTTagCompound();
        fangs.writeEntityToNBT(tag);
        tag.setBoolean("struck", true);
        world.setTotalWorldTime(115);
        var loaded = new EntitySpellFangs(world);
        loaded.readEntityFromNBT(tag);
        assertEquals(.5, loaded.progress(0), 0);
        var saved = new NBTTagCompound();
        loaded.writeEntityToNBT(saved);
        assertTrue(saved.getBoolean("struck"));
        var buffer = Unpooled.buffer();
        fangs.writeSpawnData(buffer);
        var client = new EntitySpellFangs(world);
        client.setPosition(0, 64, 0);
        client.readSpawnData(buffer);
        assertEquals(.5, client.progress(0), 0);
        assertEquals(64, client.boundingBox.minY, 0);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }
}
