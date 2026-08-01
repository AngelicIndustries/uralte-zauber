package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityPoisonBombTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityPoisonBomb original = new EntityPoisonBomb(null, caster, 10, 7.5F, 4.5F, 6, 120, 2, 100, 1, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityPoisonBomb decoded = new EntityPoisonBomb(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(2, decoded.getBlastMultiplier(), 0);
        assertEquals(7.5F, decoded.getDirectDamage(), 0);
        assertEquals(4.5F, decoded.getSplashDamage(), 0);
        assertEquals(6, decoded.getEffectRadius(), 0);
        assertEquals(120, decoded.getDirectEffectDuration());
        assertEquals(2, decoded.getDirectEffectStrength());
        assertEquals(100, decoded.getSplashEffectDuration());
        assertEquals(1, decoded.getSplashEffectStrength());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityPoisonBomb original = new EntityPoisonBomb(null, caster, 10, 5, 3, 3, 120, 1, 100, 1, 1.5F);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityPoisonBomb decoded = new EntityPoisonBomb(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(1.5F, decoded.getBlastMultiplier(), 0);
        assertEquals(5, decoded.getDirectDamage(), 0);
        assertEquals(3, decoded.getSplashDamage(), 0);
        assertEquals(3, decoded.getEffectRadius(), 0);
        assertEquals(120, decoded.getDirectEffectDuration());
        assertEquals(1, decoded.getDirectEffectStrength());
        assertEquals(100, decoded.getSplashEffectDuration());
        assertEquals(1, decoded.getSplashEffectStrength());
    }
}
