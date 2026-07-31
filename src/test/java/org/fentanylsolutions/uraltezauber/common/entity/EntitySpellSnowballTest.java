package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySpellSnowballTest {

    @Test
    public void spawnDataRetainsOwnerAndPotency() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySpellSnowball original = new EntitySpellSnowball(null, caster, 1.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySpellSnowball decoded = new EntitySpellSnowball(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(1.5F, decoded.getDamageMultiplier(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndPotency() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySpellSnowball original = new EntitySpellSnowball(null, caster, 2);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntitySpellSnowball decoded = new EntitySpellSnowball(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(2, decoded.getDamageMultiplier(), 0);
    }

    @Test
    public void vanillaBlazeDamageIsPotencyScaled() {
        assertEquals(4.5F, EntitySpellSnowball.calculateImpactDamage(new EntityBlaze(null), 1.5F), 0);
        assertEquals(0, EntitySpellSnowball.calculateImpactDamage(new EntityZombie(null), 1.5F), 0);
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySpellSnowball snowball = new EntitySpellSnowball(null, OwnerIdentity.of(owner.getUniqueID()), 1.5F);

        assertEquals(owner.getUniqueID(), snowball.getSpellOwnerId());
        assertEquals(1.5F, snowball.getDamageMultiplier(), 0);
    }
}
