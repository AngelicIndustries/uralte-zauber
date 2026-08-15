package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityBlizzardTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityBlizzard original = new EntityBlizzard(null, OwnerIdentity.of(owner), 900, 4.5, 2.25F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBlizzard decoded = new EntityBlizzard(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(900, decoded.getLifetime());
        assertEquals(4.5, decoded.getEffectRadius(), 0);
        assertEquals(9, decoded.width, 0);
        assertEquals(3, decoded.height, 0);
        assertEquals(2.25, decoded.getDamage(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerLifetimeAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityBlizzard original = new EntityBlizzard(null, OwnerIdentity.of(owner), 240, 1.75, 7.5F);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityBlizzard decoded = new EntityBlizzard(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getLifetime());
        assertEquals(1.75, decoded.getEffectRadius(), 0);
        assertEquals(3.5, decoded.width, 0);
        assertEquals(3, decoded.height, 0);
        assertEquals(7.5, decoded.getDamage(), 0);
    }

    @Test
    public void targetAreaUsesATrueSphere() {
        EntityZombie target = new EntityZombie((World) null);
        target.setPosition(2, 2, 1);
        assertTrue(EntityBlizzard.isWithinRadius(target, 0, 0, 0, 3));

        target.setPosition(2, 2, 2);
        assertFalse(EntityBlizzard.isWithinRadius(target, 0, 0, 0, 3));
    }
}
