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

public class EntityForceArrowTest {

    @Test
    public void spawnDataRetainsOwnerDamageAndOfficialFlightRules() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityForceArrow original = new EntityForceArrow(null, caster, 8.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityForceArrow decoded = new EntityForceArrow(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(8.5F, decoded.getResolvedDamage(), 0);
        assertEquals(20, decoded.getLifetime());
        assertEquals(SpellDamageType.FORCE, decoded.getSpellDamageType());
        assertFalse(decoded.hasGravity());
        assertFalse(decoded.hasDeceleration());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedDamage() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityForceArrow original = new EntityForceArrow(null, OwnerIdentity.of(caster), 7);
        original.setRefundableMana(9);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityForceArrow decoded = new EntityForceArrow(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(7, decoded.getResolvedDamage(), 0);
        NBTTagCompound savedAgain = new NBTTagCompound();
        decoded.writeEntityToNBT(savedAgain);
        assertEquals(9, savedAgain.getInteger("refundableMana"));
    }
}
