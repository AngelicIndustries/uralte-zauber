package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityDartTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDart original = new EntityDart(null, caster, 5.5F, 240, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityDart decoded = new EntityDart(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(5.5F, decoded.getResolvedDamage(), 0);
        assertEquals(240, decoded.getResolvedEffectDuration());
        assertEquals(2, decoded.getResolvedEffectStrength());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDart original = new EntityDart(null, caster, 4, 200, 1);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityDart decoded = new EntityDart(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4, decoded.getResolvedDamage(), 0);
        assertEquals(200, decoded.getResolvedEffectDuration());
        assertEquals(1, decoded.getResolvedEffectStrength());
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityDart dart = new EntityDart(null, OwnerIdentity.of(owner.getUniqueID()), 4, 200, 1);

        assertEquals(owner.getUniqueID(), dart.getSpellOwnerId());
    }

    @Test
    public void serverEmbeddingStopsMotionAtTheAuthoritativeImpactPosition() {
        EntityDart dart = new EntityDart(null);
        dart.motionX = 3;
        dart.motionY = -0.5;
        dart.motionZ = 1;
        dart.prevPosX = dart.lastTickPosX = -40;
        dart.prevPosY = dart.lastTickPosY = 90;
        dart.prevPosZ = dart.lastTickPosZ = 20;

        dart.publishEmbeddedPosition(12.25, 64.5, -7.75);

        assertEquals(12.25, dart.posX, 0);
        assertEquals(64.5, dart.posY, 0);
        assertEquals(-7.75, dart.posZ, 0);
        assertEquals(12.25, dart.prevPosX, 0);
        assertEquals(64.5, dart.prevPosY, 0);
        assertEquals(-7.75, dart.prevPosZ, 0);
        assertEquals(12.25, dart.lastTickPosX, 0);
        assertEquals(64.5, dart.lastTickPosY, 0);
        assertEquals(-7.75, dart.lastTickPosZ, 0);
        assertEquals(0, dart.motionX, 0);
        assertEquals(0, dart.motionY, 0);
        assertEquals(0, dart.motionZ, 0);
        org.junit.Assert.assertTrue(dart.isEmbedded());
    }
}
