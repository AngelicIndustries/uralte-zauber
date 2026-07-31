package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySparkBombTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySparkBomb original = new EntitySparkBomb(null, caster, 10, 7.5F, 6, 5, 4.5F, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySparkBomb decoded = new EntitySparkBomb(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(2, decoded.getBlastMultiplier(), 0);
        assertEquals(7.5F, decoded.getDirectDamage(), 0);
        assertEquals(6, decoded.getEffectRadius(), 0);
        assertEquals(5, decoded.getSecondaryMaxTargets());
        assertEquals(4.5F, decoded.getSplashDamage(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySparkBomb original = new EntitySparkBomb(null, caster, 10, 5, 3, 4, 3, 1.5F);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntitySparkBomb decoded = new EntitySparkBomb(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(1.5F, decoded.getBlastMultiplier(), 0);
        assertEquals(5, decoded.getDirectDamage(), 0);
        assertEquals(3, decoded.getEffectRadius(), 0);
        assertEquals(4, decoded.getSecondaryMaxTargets());
        assertEquals(3, decoded.getSplashDamage(), 0);
    }
}
