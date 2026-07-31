package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityThunderboltTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityThunderbolt original = new EntityThunderbolt(null, caster, 4.5F, 0.3F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityThunderbolt decoded = new EntityThunderbolt(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4.5F, decoded.getSpellDamage(), 0);
        assertEquals(0.3F, decoded.getKnockbackStrength(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityThunderbolt original = new EntityThunderbolt(null, caster, 3, 0.2F);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityThunderbolt decoded = new EntityThunderbolt(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(3, decoded.getSpellDamage(), 0);
        assertEquals(0.2F, decoded.getKnockbackStrength(), 0);
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwnerAndOrigin() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityThunderbolt projectile = new EntityThunderbolt(
            null,
            OwnerIdentity.of(owner.getUniqueID()),
            1,
            2,
            3,
            4,
            0.5F);

        assertEquals(owner.getUniqueID(), projectile.getSpellOwnerId());
        assertEquals(1, projectile.posX, 0);
        assertEquals(2, projectile.posY, 0);
        assertEquals(3, projectile.posZ, 0);
    }
}
