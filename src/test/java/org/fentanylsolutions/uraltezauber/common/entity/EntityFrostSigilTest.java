package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityFrostSigilTest {

    @Test
    public void spawnDataRetainsPermanentOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityFrostSigil original = new EntityFrostSigil(null, OwnerIdentity.of(caster), 2.5, 9, 240, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityFrostSigil decoded = new EntityFrostSigil(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(EntityMagicConstruct.PERMANENT, decoded.getLifetime());
        assertEquals(2.5, decoded.getEffectRadius(), 0);
        assertEquals(5, decoded.width, 0);
        assertEquals(0.2, decoded.height, 0.0001);
        assertEquals(9, decoded.getDamage(), 0);
        assertEquals(240, decoded.getEffectDuration());
        assertEquals(2, decoded.getEffectStrength());
    }

    @Test
    public void persistentDataRetainsPermanentOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityFrostSigil original = new EntityFrostSigil(null, OwnerIdentity.of(caster), 1.75, 7.5F, 200, 1);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityFrostSigil decoded = new EntityFrostSigil(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(EntityMagicConstruct.PERMANENT, decoded.getLifetime());
        assertEquals(1.75, decoded.getEffectRadius(), 0);
        assertEquals(3.5, decoded.width, 0);
        assertEquals(7.5, decoded.getDamage(), 0);
        assertEquals(200, decoded.getEffectDuration());
        assertEquals(1, decoded.getEffectStrength());
    }
}
