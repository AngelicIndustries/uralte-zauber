package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityIceLanceTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityIceLance original = new EntityIceLance(null, caster, 12.5F, 360, 2, 1.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityIceLance decoded = new EntityIceLance(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(12.5F, decoded.getResolvedDamage(), 0);
        assertEquals(360, decoded.getResolvedEffectDuration());
        assertEquals(2, decoded.getResolvedEffectStrength());
        assertEquals(1.5F, decoded.getResolvedKnockbackStrength(), 0);
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityIceLance original = new EntityIceLance(null, OwnerIdentity.of(owner), 10, 300, 0, 1);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityIceLance decoded = new EntityIceLance(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(10, decoded.getResolvedDamage(), 0);
        assertEquals(300, decoded.getResolvedEffectDuration());
        assertEquals(0, decoded.getResolvedEffectStrength());
        assertEquals(1, decoded.getResolvedKnockbackStrength(), 0);
    }

    @Test
    public void usesFrostDamageOverpenetrationAndNoFireOverlay() {
        EntityIceLance lance = new EntityIceLance(null);

        assertEquals(SpellDamageType.FROST, lance.getSpellDamageType());
        assertTrue(lance.hasGravity());
        assertTrue(lance.hasDeceleration());
        assertTrue(lance.hasOverpenetration());
        assertFalse(lance.canRenderOnFire());
    }

    @Test
    public void knockbackUsesOfficialHorizontalImpulseAndLift() {
        EntityZombie target = new EntityZombie((World) null);

        EntityIceLance.applyKnockback(target, 2, 0, 1);

        assertEquals(0.6000000238418579, target.motionX, 0.000000001);
        assertEquals(0.1, target.motionY, 0);
        assertEquals(0, target.motionZ, 0);
    }
}
