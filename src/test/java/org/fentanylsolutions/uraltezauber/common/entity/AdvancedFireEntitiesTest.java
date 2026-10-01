package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class AdvancedFireEntitiesTest {

    @Test
    public void runeBlastScalesIndependentlyOfItsPermanentTriggerFootprint() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityPig(world));
        var rune = new EntityCombustionRune(world, owner, 0, 64, 0, 4);
        assertEquals(1, rune.getEffectRadius(), 0);
        assertEquals(2, rune.width, 0);
        assertEquals(-1, rune.getLifetime());
        assertTrue(rune.isWandDispellable());
        var data = new NBTTagCompound();
        rune.writeEntityToNBT(data);
        var loaded = new EntityCombustionRune(world);
        loaded.readEntityFromNBT(data);
        assertEquals(owner.getId(), loaded.getSpellOwnerId());
        assertEquals(4, loaded.getBlastStrength(), 0);
        var buffer = Unpooled.buffer();
        rune.writeSpawnData(buffer);
        var client = new EntityCombustionRune(world);
        client.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        assertEquals(4, client.getBlastStrength(), 0);
        assertEquals(2, client.width, 0);
    }

    @Test
    public void emberOwnershipBurnAndAbsoluteExpirySurviveReload() {
        var world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        var owner = OwnerIdentity.of(new EntityPig(world));
        var ember = new EntityEmber(world);
        ember.configure(owner, 2, 64, 3, 310, 15);
        assertFalse(ember.noClip);
        assertEquals(.1, ember.width, 1e-6);
        var data = new NBTTagCompound();
        ember.writeEntityToNBT(data);
        assertEquals(410, data.getLong("expiresAt"));
        assertEquals(15, data.getInteger("burnSeconds"));
        world.setTotalWorldTime(200);
        var copy = new EntityEmber(world);
        copy.readEntityFromNBT(data);
        assertEquals(owner.getId(), copy.getSpellOwnerId());
        assertEquals(210, copy.remaining(0), 0);
        var buffer = Unpooled.buffer();
        ember.writeSpawnData(buffer);
        copy.readSpawnData(buffer);
        assertEquals(0, buffer.readableBytes());
        buffer.release();
        copy.writeEntityToNBT(data);
        assertEquals(15, data.getInteger("burnSeconds"));
    }

    @Test
    public void malformedRuneCannotCreateAnUnboundedExplosion() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityPig(world));
        assertTrue(new EntityCombustionRune(world, owner, 0, 64, 0, Float.NaN).isDead);
        assertTrue(new EntityCombustionRune(world, owner, 0, 64, 0, 100).isDead);
    }
}
