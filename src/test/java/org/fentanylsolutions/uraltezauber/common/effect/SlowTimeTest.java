package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySnowball;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTimeBubble;
import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class SlowTimeTest {

    @Test
    public void freshProjectilesJoinTheFieldBeforeTheirFirstServerAndClientStep() {
        var server = new SpellTestWorld();
        var bubble = new EntityTimeBubble(server);
        bubble.initialize(OwnerIdentity.of(java.util.UUID.randomUUID()), 0, 64, 0, 300, 8, 1F / 6, 0);
        server.loadedEntityList.add(bubble);
        // Spawned during a skeleton's update: neither the target nor its ID was in
        // the world's start-of-tick membership snapshot yet.
        for (Entity target : new Entity[] { new EntityArrow(server), new EntitySnowball(server),
            new EntityBoat(server) }) {
            target.setPosition(0, 64, 0);
            assertEquals(1, TimeDilation.interval(target));
            TimeDilation.enrollSpawn(target);
            assertEquals(6, TimeDilation.interval(target));
            int updates = 0;
            for (int tick = 0; tick < 6; tick++) {
                server.setTotalWorldTime(tick);
                if (!TimeDilation.skip(target)) updates++;
            }
            assertEquals(1, updates);
        }
        var client = new SpellTestWorld();
        client.isRemote = true;
        // Membership is allowed to arrive before the vanilla entity spawn packet.
        TimeDilation.receive(client, 0, java.util.Collections.singletonMap(900, 6));
        var arrow = new EntityArrow(client);
        arrow.setEntityId(900);
        arrow.setPosition(2, 64, 0);
        arrow.lastTickPosX = 0; // a stale pre-membership anchor must never replay
        for (int tick = 0; tick < 6; tick++) {
            TimeDilation.begin(client);
            assertTrue(TimeDilation.skip(arrow));
            assertEquals(2, renderX(arrow, 0), 0);
            assertEquals(2, renderX(arrow, .9F), 0);
        }
        assertTrue(TimeDilation.receiveTrackedPosition(arrow, 3.5, 64, 0, 90, 0));
        assertEquals(2, renderX(arrow, 0), 0);
        assertEquals(2.125, renderX(arrow, .5F), 1.0E-6);
    }

    @Test
    public void slowTrackingIsContinuousAcrossNonLivingTypesWithoutCompetingClientPhysics() {
        var world = new SpellTestWorld();
        world.isRemote = true;
        for (Entity entity : new Entity[] { new EntityArrow(world), new EntitySnowball(world),
            new EntityBoat(world) }) {
            entity.setPosition(0, 64, 0);
            TimeDilation.receive(world, 100, java.util.Collections.singletonMap(entity.getEntityId(), 6));
            double previous = 0;
            for (int tick = 0; tick < 24; tick++) {
                world.setTotalWorldTime(tick);
                TimeDilation.begin(world);
                assertTrue(TimeDilation.skip(entity));
                if (tick % 6 == 0 || tick % 6 == 3) {
                    double before = renderX(entity, 0);
                    // Actual steps and duplicate/look-only packets both use the shared tracker hook.
                    assertTrue(TimeDilation.receiveTrackedPosition(entity, 3 * (tick / 6 + 1), 64, 0, 90, 0));
                    assertEquals(before, renderX(entity, 0), 1.0E-6);
                }
                double position = renderX(entity, .5F);
                assertEquals((tick + .5) / 2, position, 1.0E-6);
                assertTrue(position > previous);
                previous = position;
            }
            assertEquals(12, renderX(entity, 1), 1.0E-6);
            TimeDilation.receive(world, 124, java.util.Collections.emptyMap());
            assertFalse(TimeDilation.skip(entity));
            assertFalse(TimeDilation.receiveTrackedPosition(entity, 15, 64, 0, 90, 0));
        }
        var mob = new EntityPig(world);
        TimeDilation.receive(world, 124, java.util.Collections.singletonMap(mob.getEntityId(), 6));
        assertFalse(TimeDilation.receiveTrackedPosition(mob, 1, 64, 0, 90, 0));
        assertFalse(TimeDilation.skip(mob));
    }

    @Test
    public void onlySlowedNonLivingServerEntitiesRequestTrackingAfterEachStep() {
        var world = new SpellTestWorld();
        var arrow = new EntityArrow(world);
        TimeDilation.afterStep(arrow);
        assertFalse(arrow.isAirBorne);
        assertFalse(arrow.velocityChanged);
        TimeDilation.receive(world, 0, java.util.Collections.singletonMap(arrow.getEntityId(), 6));
        TimeDilation.afterStep(arrow);
        assertTrue(arrow.isAirBorne);
        assertTrue(arrow.velocityChanged);
        arrow.isAirBorne = arrow.velocityChanged = false;
        world.isRemote = true;
        TimeDilation.afterStep(arrow);
        assertFalse(arrow.isAirBorne);
        assertFalse(arrow.velocityChanged);
    }

    private static double renderX(Entity entity, float partial) {
        return entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * TimeDilation.renderPartial(entity, partial);
    }

    @Test
    public void clockResynchronizationCannotRewindTheCurrentVisualStep() {
        var world = new SpellTestWorld();
        world.isRemote = true;
        var mob = new EntityPig(world);
        var membership = java.util.Collections.singletonMap(mob.getEntityId(), 6);
        TimeDilation.receive(world, 100, membership);
        TimeDilation.begin(world);
        assertFalse(TimeDilation.skip(mob));
        float previous = TimeDilation.renderPartial(mob, .5F);
        for (int i = 1; i < 6; i++) {
            world.setTotalWorldTime(i);
            TimeDilation.begin(world);
            if (i == 3) TimeDilation.receive(world, 900, membership);
            assertTrue(TimeDilation.skip(mob));
            float partial = TimeDilation.renderPartial(mob, .5F);
            assertTrue(partial > previous);
            previous = partial;
        }
        world.setTotalWorldTime(6);
        TimeDilation.begin(world);
        assertFalse(TimeDilation.skip(mob));
    }

    @Test
    public void freshSavedRemovedAndDepartedHostsCannotLeaveStuckEntities() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        var old = ModPotions.slowTime;
        try {
            ModPotions.slowTime = new PotionSynchronizedMagic(id, false, 0, "slow_time");
            var world = new SpellTestWorld();
            var host = new EntityPig(world);
            var target = new EntityPig(world);
            host.setPosition(0, 64, 0);
            target.setPosition(3, 64, 0);
            world.loadedEntityList.add(host);
            world.loadedEntityList.add(target);
            host.addPotionEffect(new PotionEffect(id, 300));
            TimeDilation.rebuild(world, 8);
            assertEquals(6, TimeDilation.interval(target));
            assertEquals(1, TimeDilation.interval(host));
            int fullSteps = 0;
            for (int t = 0; t < 6; t++) {
                world.setTotalWorldTime(t);
                if (!TimeDilation.skip(target)) fullSteps++;
            }
            assertEquals(1, fullSteps);
            var save = new NBTTagCompound();
            host.writeToNBT(save);
            var loaded = new EntityPig(world);
            loaded.readFromNBT(save);
            world.loadedEntityList.remove(host);
            world.loadedEntityList.add(loaded);
            TimeDilation.rebuild(world, 8);
            assertEquals(6, TimeDilation.interval(target));
            loaded.removePotionEffect(id);
            TimeDilation.rebuild(world, 8);
            assertEquals(1, TimeDilation.interval(target));
            loaded.addPotionEffect(new PotionEffect(id, 300));
            TimeDilation.rebuild(world, 8);
            world.loadedEntityList.remove(loaded);
            TimeDilation.rebuild(world, 8);
            assertEquals(1, TimeDilation.interval(target));
            assertFalse(
                target.getEntityData()
                    .hasKey("time_slowed"));
            assertFalse(
                target.getEntityData()
                    .hasKey("NoAI"));
        } finally {
            ModPotions.slowTime = old;
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void overlappingFieldsUseStrongestAndOccupiedVehiclesAreExempt() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        var old = ModPotions.slowTime;
        try {
            ModPotions.slowTime = new PotionSynchronizedMagic(id, false, 0, "slow_time");
            var world = new SpellTestWorld();
            var weak = new EntityPig(world);
            var strong = new EntityPig(world);
            var target = new EntityPig(world);
            weak.addPotionEffect(new PotionEffect(id, 300));
            strong.addPotionEffect(new PotionEffect(id, 300, 2));
            world.loadedEntityList.add(weak);
            world.loadedEntityList.add(strong);
            world.loadedEntityList.add(target);
            TimeDilation.rebuild(world, 8);
            assertEquals(14, TimeDilation.interval(target));
            assertEquals(1, TimeDilation.interval(weak));
            target.riddenByEntity = new EntityPig(world);
            TimeDilation.rebuild(world, 8);
            assertEquals(1, TimeDilation.interval(target));
            target.riddenByEntity = null;
            target.setPosition(100, 0, 0);
            TimeDilation.rebuild(world, 8);
            assertEquals(1, TimeDilation.interval(target));
        } finally {
            ModPotions.slowTime = old;
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void clientUsesExplicitServerMembershipAndTimeoutReleasesIt() {
        var world = new SpellTestWorld();
        world.isRemote = true;
        var target = new EntityPig(world);
        var excluded = new EntityPig(world);
        TimeDilation.receive(world, 100, java.util.Collections.singletonMap(target.getEntityId(), 6));
        assertEquals(6, TimeDilation.interval(target));
        assertEquals(1, TimeDilation.interval(excluded));
        float partial = TimeDilation.renderPartial(target, .5F);
        assertTrue(partial >= 0 && partial <= 1);
        world.setTotalWorldTime(41);
        TimeDilation.begin(world);
        assertEquals(1, TimeDilation.interval(target));
        assertEquals(254, TimeDilation.intervalFor(Integer.MAX_VALUE));
    }
}
