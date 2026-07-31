package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityMagicFireballTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityMagicFireball original = new EntityMagicFireball(null, caster, 7.5F, 8);
        original.setLifetime(40);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityMagicFireball decoded = new EntityMagicFireball(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7.5F, decoded.getSpellDamage(), 0);
        assertEquals(8, decoded.getBurnDuration());
        assertEquals(40, decoded.getLifetime());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityMagicFireball original = new EntityMagicFireball(null, caster, 4, 3);
        original.setLifetime(75);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityMagicFireball decoded = new EntityMagicFireball(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4, decoded.getSpellDamage(), 0);
        assertEquals(3, decoded.getBurnDuration());
        assertEquals(75, decoded.getLifetime());
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwnerAndOrigin() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityMagicFireball fireball = new EntityMagicFireball(
            null,
            OwnerIdentity.of(owner.getUniqueID()),
            1,
            2,
            3,
            5,
            5);

        assertEquals(owner.getUniqueID(), fireball.getSpellOwnerId());
        assertEquals(1, fireball.posX, 0);
        assertEquals(2, fireball.posY, 0);
        assertEquals(3, fireball.posZ, 0);
    }

    @Test
    public void redirectionPreservesSpeedAndTransfersOwnership() {
        EntityZombie originalCaster = new EntityZombie((World) null);
        EntityZombie attacker = new EntityZombie((World) null);
        EntityMagicFireball fireball = new EntityMagicFireball(null, originalCaster, 5, 5);
        fireball.motionX = 3;
        fireball.motionY = 4;
        fireball.motionZ = 0;

        fireball.attackEntityFrom(DamageSource.causeMobDamage(attacker), 1);

        double speed = Math.sqrt(
            fireball.motionX * fireball.motionX + fireball.motionY * fireball.motionY
                + fireball.motionZ * fireball.motionZ);
        assertEquals(5, speed, 0.000001);
        assertEquals(attacker.getUniqueID(), fireball.getSpellOwnerId());
        assertEquals(EntityMagicFireball.REDIRECTED_LIFETIME, fireball.getLifetime());
    }
}
