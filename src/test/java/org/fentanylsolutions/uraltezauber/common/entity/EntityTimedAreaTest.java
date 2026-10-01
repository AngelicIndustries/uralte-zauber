package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityTimedAreaTest {

    @Test
    public void areasPreserveAbsoluteExpiryAndBoundsAcrossSaveAndSpawn() {
        SpellTestWorld world = new SpellTestWorld();
        world.setTotalWorldTime(1000);
        var owner = OwnerIdentity.of(new EntityZombie(world));
        for (EntityTimedArea area : Arrays
            .asList(new EntityHealingAura(world), new EntityForcefield(world), new EntityHailstorm(world))) {
            area.initialize(owner, 4, 70, 5, 600, 3, 2, 4);
            area.ticksExisted = 20;
            assertEquals(1, area.appearance(0), 0);
            NBTTagCompound nbt = new NBTTagCompound();
            area.writeEntityToNBT(nbt);
            var buffer = Unpooled.buffer();
            area.writeSpawnData(buffer);
            EntityTimedArea copy = create(area, world);
            copy.readSpawnData(buffer);
            assertEquals(owner.getId(), copy.getSpellOwnerId());
            assertEquals(3, copy.getRadius(), 0);
            assertEquals(600, copy.remaining(0), 0);
            assertEquals(2, copy.power, 0);
            assertEquals(4, copy.healing, 0);
            buffer.release();
            world.setTotalWorldTime(1595);
            copy.readEntityFromNBT(nbt);
            assertEquals(5, copy.remaining(0), 0);
            copy.ticksExisted = 20;
            assertEquals(0.5, copy.appearance(0), 0);
            assertEquals(area.width, copy.width, 0);
            assertEquals(area.height, copy.height, 0);
            world.setTotalWorldTime(1600);
            assertEquals(0, copy.remaining(0), 0);
            world.setTotalWorldTime(1000);
        }
    }

    @Test
    public void fieldBoundingBoxIsCenteredOnSphereIncludingAfterReload() {
        SpellTestWorld world = new SpellTestWorld();
        EntityForcefield field = new EntityForcefield(world);
        field.initialize(OwnerIdentity.of(new EntityZombie(world)), 4, 70, 5, 600, 3, 0, 0);
        assertEquals(67, field.boundingBox.minY, 0);
        assertEquals(73, field.boundingBox.maxY, 0);
        NBTTagCompound nbt = new NBTTagCompound();
        field.writeEntityToNBT(nbt);
        EntityForcefield copy = new EntityForcefield(world);
        copy.readEntityFromNBT(nbt);
        copy.setPosition(4, 70, 5);
        assertEquals(67, copy.boundingBox.minY, 0);
    }

    @Test
    public void hailstormPersistsFrostPayload() {
        SpellTestWorld world = new SpellTestWorld();
        EntityHailstorm storm = new EntityHailstorm(world);
        storm.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 70, 0, 120, 2, 3, 0);
        storm.setFrost(300, 2);
        NBTTagCompound nbt = new NBTTagCompound();
        storm.writeEntityToNBT(nbt);
        EntityHailstorm copy = new EntityHailstorm(world);
        copy.readEntityFromNBT(nbt);
        NBTTagCompound saved = new NBTTagCompound();
        copy.writeEntityToNBT(saved);
        assertEquals(300, saved.getInteger("frostDuration"));
        assertEquals(2, saved.getInteger("frostStrength"));
    }

    @Test
    public void forgeInitialSpawnAndSubsequentTrackingAgreeOnForcefieldCentre() {
        SpellTestWorld world = new SpellTestWorld();
        EntityForcefield server = new EntityForcefield(world);
        server.initialize(OwnerIdentity.of(new EntityZombie(world)), 4, 70, 5, 600, 4.5, 0, 0);
        var buffer = Unpooled.buffer();
        server.writeSpawnData(buffer);
        EntityForcefield client = new EntityForcefield(world);
        // Forge invokes this BEFORE reading our custom radius/expiry payload.
        client.setLocationAndAngles(server.posX, server.posY, server.posZ, 0, 0);
        client.readSpawnData(buffer);
        buffer.release();
        assertEquals(70, client.posY, 0);
        assertEquals(70, client.prevPosY, 0);
        assertEquals(70, client.lastTickPosY, 0);
        assertEquals(65.5, client.boundingBox.minY, 0);
        assertEquals(74.5, client.boundingBox.maxY, 0);
        client.setPositionAndRotation2(4, 70, 5, 0, 0, 10);
        assertEquals(70, client.posY, 0);
        assertEquals(65.5, client.boundingBox.minY, 0);
    }

    @Test
    public void timeBubbleInitialSpawnAndFirstTrackingUpdateKeepExactlyTheSameCentre() {
        SpellTestWorld world = new SpellTestWorld();
        for (float rate : new float[] { 1F / 6, 2 }) {
            EntityTimeBubble server = new EntityTimeBubble(world);
            server.initialize(OwnerIdentity.of(new EntityZombie(world)), 4, 70, 5, 300, 8, rate, 0);
            var buffer = Unpooled.buffer();
            server.writeSpawnData(buffer);
            EntityTimeBubble client = new EntityTimeBubble(world);
            try {
                // Actual Forge ordering: position with the constructor's radius, then read the real radius.
                client.setLocationAndAngles(server.posX, server.posY, server.posZ, 0, 0);
                client.readSpawnData(buffer);
                assertEquals(70, client.posY, 0);
                assertEquals(70, client.prevPosY, 0);
                assertEquals(70, client.lastTickPosY, 0);
                assertEquals(62, client.boundingBox.minY, 0);
                assertEquals(78, client.boundingBox.maxY, 0);

                double initialY = client.posY;
                client.setPositionAndRotation2(server.posX, server.posY, server.posZ, 0, 0, 3);
                assertEquals(initialY, client.posY, 0);
                assertEquals(server.accelerated(), client.accelerated());
            } finally {
                buffer.release();
            }
        }
    }

    @Test
    public void forcefieldImpactFlashFadesWithoutExtendingItsLifetime() {
        SpellTestWorld world = new SpellTestWorld();
        EntityForcefield field = new EntityForcefield(world);
        field.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 70, 0, 600, 3, 0, 0);
        assertEquals(0, field.impactFlash(0), 0);
        field.ticksExisted = 30;
        field.handleHealthUpdate((byte) 21);
        assertEquals(1, field.impactFlash(0), 0);
        assertTrue(field.remaining(0) < 600);
        field.ticksExisted += 6;
        assertEquals(0.5F, field.impactFlash(0), 0);
        field.ticksExisted += 10;
        assertEquals(0, field.impactFlash(0), 0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidRadius() {
        SpellTestWorld world = new SpellTestWorld();
        new EntityHealingAura(world)
            .initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 0, 0, 600, Double.NaN, 1, 1);
    }

    @Test
    public void formationKeepsLocalTimeAndDoesNotRestartOnTrackingOrReloadOrJumpAfterWear() {
        SpellTestWorld world = new SpellTestWorld();
        for (EntityTimedArea area : Arrays.asList(new EntityTimeBubble(world), new EntityForcefield(world))) {
            world.setTotalWorldTime(1000);
            area.initialize(OwnerIdentity.of(new EntityZombie(world)), 0, 70, 0, 300, 8, 1, 0);
            if (area instanceof EntityForcefield field) field.handleHealthUpdate((byte) 21);
            assertEquals(0, area.formationAge(0), 0);
            area.ticksExisted = 8;
            world.setTotalWorldTime(1008);
            assertEquals(8.5F, area.formationAge(.5F), 0);
            world.setTotalWorldTime(1003); // Client clock correction cannot rewind an ongoing deployment.
            assertEquals(8.5F, area.formationAge(.5F), 0);
            world.setTotalWorldTime(1040);
            var buffer = Unpooled.buffer();
            area.writeSpawnData(buffer);
            EntityTimedArea copy = area instanceof EntityTimeBubble ? new EntityTimeBubble(world)
                : new EntityForcefield(world);
            try {
                copy.readSpawnData(buffer);
                assertEquals(40, copy.formationAge(0), 0);
            } finally {
                buffer.release();
            }
            NBTTagCompound nbt = new NBTTagCompound();
            area.writeEntityToNBT(nbt);
            copy.readEntityFromNBT(nbt);
            assertEquals(40, copy.formationAge(0), 0);
        }
    }

    private static EntityTimedArea create(EntityTimedArea original, SpellTestWorld world) {
        return original instanceof EntityForcefield ? new EntityForcefield(world)
            : original instanceof EntityHealingAura ? new EntityHealingAura(world) : new EntityHailstorm(world);
    }
}
