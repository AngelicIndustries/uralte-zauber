package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityFlamecatcherArrowTest {

    @Test
    public void straightFlightAndSnapshotSurviveSpawnAndSave() {
        EntityZombie owner = new EntityZombie(null);
        EntityFlamecatcherArrow arrow = new EntityFlamecatcherArrow(null, owner, 16, 15, 13);
        ByteBuf buffer = Unpooled.buffer();
        arrow.writeSpawnData(buffer);
        EntityFlamecatcherArrow decoded = new EntityFlamecatcherArrow(null);
        decoded.readSpawnData(buffer);
        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(16, decoded.getSpellDamage(), 0);
        assertEquals(13, decoded.getLifetime());
        assertEquals(SpellDamageType.MAGIC, decoded.getSpellDamageType());
        assertFalse(decoded.hasGravity());
        assertFalse(decoded.hasDeceleration());
        NBTTagCompound nbt = new NBTTagCompound();
        arrow.writeEntityToNBT(nbt);
        EntityFlamecatcherArrow saved = new EntityFlamecatcherArrow(null);
        saved.readEntityFromNBT(nbt);
        assertEquals(16, saved.getSpellDamage(), 0);
        assertEquals(13, saved.getLifetime());
        assertEquals(owner.getUniqueID(), saved.getSpellOwnerId());
    }
}
