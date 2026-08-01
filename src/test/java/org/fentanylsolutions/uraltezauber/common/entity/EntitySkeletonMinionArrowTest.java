package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySkeletonMinionArrowTest {

    @Test
    public void ownerSurvivesSpawnAndPersistentSerialization() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySkeletonMinionArrow original = new EntitySkeletonMinionArrow(null);
        original.setOwner(OwnerIdentity.of(owner));
        original.setSlowing(true);

        ByteBuf buffer = Unpooled.buffer();
        original.writeSpawnData(buffer);
        EntitySkeletonMinionArrow spawned = new EntitySkeletonMinionArrow(null);
        spawned.readSpawnData(buffer);
        assertEquals(owner.getUniqueID(), spawned.getSpellOwnerId());
        assertEquals(true, spawned.isSlowing());

        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);
        EntitySkeletonMinionArrow loaded = new EntitySkeletonMinionArrow(null);
        loaded.readEntityFromNBT(data);
        assertEquals(owner.getUniqueID(), loaded.getSpellOwnerId());
        assertEquals(true, loaded.isSlowing());
        assertEquals(0, loaded.canBePickedUp);
    }
}
