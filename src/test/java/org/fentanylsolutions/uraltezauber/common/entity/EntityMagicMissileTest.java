package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityMagicMissileTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityMagicMissile original = new EntityMagicMissile(null, caster, 4.5F, 24);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityMagicMissile decoded = new EntityMagicMissile(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4.5F, decoded.getSpellDamage(), 0);
        assertEquals(24, decoded.getMaxDistance(), 0);
        assertEquals(0, decoded.getDistanceTraveled(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityMagicMissile original = new EntityMagicMissile(null, caster, 3, 18);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityMagicMissile decoded = new EntityMagicMissile(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(3, decoded.getSpellDamage(), 0);
        assertEquals(18, decoded.getMaxDistance(), 0);
    }

    @Test
    public void positionalLaunchRetainsExplicitOwnerAndAim() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityMagicMissile missile = new EntityMagicMissile(
            null,
            OwnerIdentity.of(owner),
            2,
            3,
            4,
            Vec3.createVectorHelper(0, 0, 1),
            5,
            20,
            0);

        assertEquals(owner.getUniqueID(), missile.getSpellOwnerId());
        assertEquals(2, missile.posX, 0);
        assertEquals(3, missile.posY, 0);
        assertEquals(4, missile.posZ, 0);
        assertEquals(0, missile.motionX, 0.0001);
        assertEquals(0, missile.motionY, 0.0001);
        assertEquals(1.5, missile.motionZ, 0.0001);
    }
}
