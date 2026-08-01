package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityLightningArrowTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedDamage() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningArrow original = new EntityLightningArrow(null, caster, 8.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityLightningArrow decoded = new EntityLightningArrow(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(8.5F, decoded.getResolvedDamage(), 0);
        assertEquals(20, decoded.getLifetime());
        assertFalse(decoded.hasGravity());
        assertFalse(decoded.hasDeceleration());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedDamage() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningArrow original = new EntityLightningArrow(null, OwnerIdentity.of(caster), 7);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityLightningArrow decoded = new EntityLightningArrow(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7, decoded.getResolvedDamage(), 0);
    }
}
