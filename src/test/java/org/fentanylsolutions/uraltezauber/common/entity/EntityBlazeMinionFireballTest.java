package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityBlazeMinionFireballTest {

    @Test
    public void ownerAndOfficialDamageSurviveSpawnAndPersistentSerialization() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityBlazeMinionFireball original = new EntityBlazeMinionFireball(null);
        original.setOwner(OwnerIdentity.of(owner));

        ByteBuf buffer = Unpooled.buffer();
        original.writeSpawnData(buffer);
        EntityBlazeMinionFireball spawned = new EntityBlazeMinionFireball(null);
        spawned.readSpawnData(buffer);
        assertEquals(owner.getUniqueID(), spawned.getSpellOwnerId());
        assertEquals(5, spawned.getSpellDamage(), 0);

        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);
        EntityBlazeMinionFireball loaded = new EntityBlazeMinionFireball(null);
        loaded.readEntityFromNBT(data);
        assertEquals(owner.getUniqueID(), loaded.getSpellOwnerId());
        assertEquals(5, loaded.getSpellDamage(), 0);
    }
}
