package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntitySpellTotemTest {

    @Test
    public void placementSnapshotAndSavedDrainDoNotRestartOnReload() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = OwnerIdentity.of(new EntityPig(world));
        var totem = new EntitySpellTotem(world);
        totem.initialize(owner, 1, 65.2, 3, 600, 6, 1, 1);
        totem.configure(true, 2, 10, 120, 0);
        NBTTagCompound tag = new NBTTagCompound();
        totem.writeEntityToNBT(tag);
        tag.setFloat("drained", 30);
        var loaded = new EntitySpellTotem(world);
        loaded.readEntityFromNBT(tag);
        assertEquals(30, loaded.getDrained(), 0);
        assertEquals(600, loaded.remaining(0), 0);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        var buffer = Unpooled.buffer();
        totem.writeSpawnData(buffer);
        var client = new EntitySpellTotem(world);
        client.setPosition(1, 65.2, 3);
        client.readSpawnData(buffer);
        assertTrue(client.isRadiant());
        assertEquals(65.2, client.boundingBox.minY, 1e-8);
        assertEquals(1, client.width, 0);
        assertEquals(6, client.getRadius(), 0);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
    }

    @Test
    public void injuredOwnerTakesPriorityOverCloserEnemyAndUsesTargetBudget() {
        var world = new SpellTestWorld();
        var owner = new EntityPig(world);
        var enemy = new EntityPig(world);
        var totem = new EntitySpellTotem(world);
        totem.initialize(OwnerIdentity.of(owner), 0, 0, 0, 600, 6, 1, 1);
        totem.configure(true, 1, 0, 0, 0);
        owner.setHealth(5);
        assertEquals(Arrays.asList(owner), totem.selectTargets(Arrays.asList(enemy, owner)));
        owner.setHealth(owner.getMaxHealth());
        assertEquals(Arrays.asList(enemy), totem.selectTargets(Arrays.asList(enemy, owner)));
        totem.configure(false, 1, 10, 120, 0);
        owner.setHealth(5);
        assertEquals(Arrays.asList(enemy), totem.selectTargets(Arrays.asList(owner, enemy)));
    }

    @Test
    public void accumulatedBurstIsProportionalAndCapped() {
        assertEquals(0, EntitySpellTotem.burstDamage(0, 10), 0);
        assertEquals(5, EntitySpellTotem.burstDamage(25, 10), 0);
        assertEquals(10, EntitySpellTotem.burstDamage(200, 10), 0);
    }
}
