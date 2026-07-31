package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityIceShardTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityIceShard original = new EntityIceShard(null, caster, 7.5F, 260, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityIceShard decoded = new EntityIceShard(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7.5F, decoded.getResolvedDamage(), 0);
        assertEquals(260, decoded.getResolvedEffectDuration());
        assertEquals(2, decoded.getResolvedEffectStrength());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityIceShard original = new EntityIceShard(null, OwnerIdentity.of(owner), 6, 200, 0);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityIceShard decoded = new EntityIceShard(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(6, decoded.getResolvedDamage(), 0);
        assertEquals(200, decoded.getResolvedEffectDuration());
        assertEquals(0, decoded.getResolvedEffectStrength());
    }

    @Test
    public void usesFrostDamageAndNeverRendersFireOverlay() {
        EntityIceShard shard = new EntityIceShard(null);

        assertEquals(SpellDamageType.FROST, shard.getSpellDamageType());
        assertFalse(shard.canRenderOnFire());
    }
}
