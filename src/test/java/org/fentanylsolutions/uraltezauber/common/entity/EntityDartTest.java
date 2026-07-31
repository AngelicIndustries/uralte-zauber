package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityDartTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDart original = new EntityDart(null, caster, 5.5F, 240, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityDart decoded = new EntityDart(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(5.5F, decoded.getResolvedDamage(), 0);
        assertEquals(240, decoded.getResolvedEffectDuration());
        assertEquals(2, decoded.getResolvedEffectStrength());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityDart original = new EntityDart(null, caster, 4, 200, 1);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityDart decoded = new EntityDart(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(4, decoded.getResolvedDamage(), 0);
        assertEquals(200, decoded.getResolvedEffectDuration());
        assertEquals(1, decoded.getResolvedEffectStrength());
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityDart dart = new EntityDart(null, OwnerIdentity.of(owner.getUniqueID()), 4, 200, 1);

        assertEquals(owner.getUniqueID(), dart.getSpellOwnerId());
    }
}
