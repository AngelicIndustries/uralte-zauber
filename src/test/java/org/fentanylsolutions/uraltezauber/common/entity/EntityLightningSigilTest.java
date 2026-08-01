package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityLightningSigilTest {

    @Test
    public void spawnDataRetainsPermanentOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningSigil original = new EntityLightningSigil(null, OwnerIdentity.of(caster), 1.5, 7, 2.5, 4, 5);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityLightningSigil decoded = new EntityLightningSigil(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(EntityMagicConstruct.PERMANENT, decoded.getLifetime());
        assertEquals(1.5, decoded.getEffectRadius(), 0);
        assertEquals(3, decoded.width, 0);
        assertEquals(0.2, decoded.height, 0.0001);
        assertEquals(7, decoded.getDamage(), 0);
        assertEquals(2.5, decoded.getSecondaryRange(), 0);
        assertEquals(4, decoded.getSecondaryMaxTargets());
        assertEquals(5, decoded.getSplashDamage(), 0);
    }

    @Test
    public void persistentDataRetainsPermanentOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningSigil original = new EntityLightningSigil(null, OwnerIdentity.of(caster), 1, 6, 1, 3, 4);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityLightningSigil decoded = new EntityLightningSigil(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(EntityMagicConstruct.PERMANENT, decoded.getLifetime());
        assertEquals(1, decoded.getEffectRadius(), 0);
        assertEquals(6, decoded.getDamage(), 0);
        assertEquals(1, decoded.getSecondaryRange(), 0);
        assertEquals(3, decoded.getSecondaryMaxTargets());
        assertEquals(4, decoded.getSplashDamage(), 0);
    }
}
