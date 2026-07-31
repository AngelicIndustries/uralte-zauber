package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityFireboltTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityFirebolt original = new EntityFirebolt(null, caster, 7.5F, 8);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityFirebolt decoded = new EntityFirebolt(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7.5F, decoded.getSpellDamage(), 0);
        assertEquals(8, decoded.getBurnDuration());
        assertEquals(EntityFirebolt.LIFETIME, decoded.getLifetime());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityFirebolt original = new EntityFirebolt(null, caster, 4, 3);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityFirebolt decoded = new EntityFirebolt(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4, decoded.getSpellDamage(), 0);
        assertEquals(3, decoded.getBurnDuration());
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwnerAndOrigin() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityFirebolt firebolt = new EntityFirebolt(null, OwnerIdentity.of(owner.getUniqueID()), 1, 2, 3, 5, 5);

        assertEquals(owner.getUniqueID(), firebolt.getSpellOwnerId());
        assertEquals(1, firebolt.posX, 0);
        assertEquals(2, firebolt.posY, 0);
        assertEquals(3, firebolt.posZ, 0);
    }
}
