package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.*;

import java.util.Arrays;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.Unpooled;

public class EntityMasterMinionsTest {

    @Test
    public void allThreeSummonsRetainOwnershipLifetimeAndNoLoot() {
        EntityZombie owner = new EntityZombie(null);
        for (EntityArcaneMinion original : Arrays
            .asList(new EntityDecoy(null), new EntityPhoenix(null), new EntityIceGiant(null))) {
            original.initialize(OwnerIdentity.of(owner), 600, 1.5, 2);
            assertTrue(original instanceof ISummonedCreature);
            assertSame(owner, original.getSummoner());
            assertFalse(original.isValidMinionTarget(owner));
            assertFalse(original.canPickUpLoot());
            assertNull(original.getDropItem());
            assertEquals(0, original.getExperiencePoints(null));
            var buffer = Unpooled.buffer();
            original.writeSpawnData(buffer);
            EntityArcaneMinion decoded = create(original);
            decoded.readSpawnData(buffer);
            assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
            assertEquals(600, decoded.getRemainingLifetimeTicks());
            assertEquals(original.getSummoningSpellId(), decoded.getSummoningSpellId());
            buffer.release();
            NBTTagCompound nbt = new NBTTagCompound();
            original.writeEntityToNBT(nbt);
            decoded.worldObj = new org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld();
            decoded.readEntityFromNBT(nbt);
            assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
            assertEquals(600, decoded.getRemainingLifetimeTicks());
            assertEquals(original.getMaxHealth(), decoded.getMaxHealth(), 0);
        }
    }

    @Test
    public void phoenixRetainsFireImmunityAndThirtyBaseHealth() {
        EntityPhoenix phoenix = new EntityPhoenix(null);
        phoenix.initialize(OwnerIdentity.of(new EntityZombie(null)), 600, 1, 1);
        assertEquals(30, phoenix.getMaxHealth(), 0);
        assertTrue(phoenix.isImmuneToFire());
        assertFalse(phoenix.isBurning());
        assertEquals(2.1F, phoenix.getEyeHeight(), 0);
    }

    @Test
    public void phoenixCanAimSteeplyDownAfterEveryVanillaLookReset() {
        var world = new org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld();
        EntityPhoenix phoenix = new EntityPhoenix(world);
        EntityZombie target = new EntityZombie(world);
        phoenix.setPosition(0, 74, 0);
        target.setPosition(0, 70, 1);
        for (int tick = 0; tick < 4; tick++) {
            phoenix.getLookHelper()
                .onUpdateLook();
            phoenix.aimAtTarget(target);
            assertTrue(phoenix.rotationPitch > 70);
            var origin = org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin
                .entity(phoenix, OwnerIdentity.of(phoenix));
            assertTrue(origin.getDirectionY() < -0.9);
            double distance = (target.posY + target.getEyeHeight() - origin.getY()) / origin.getDirectionY();
            assertEquals(target.posZ, origin.getZ() + origin.getDirectionZ() * distance, 0.005);
        }
        target.setPosition(0, 70, 0);
        phoenix.getLookHelper()
            .onUpdateLook();
        phoenix.aimAtTarget(target);
        assertEquals(90, phoenix.rotationPitch, 0.001);
    }

    @Test
    public void giantUsesItsOwnSizeAndPotencyScaledGolemAttributes() {
        EntityIceGiant giant = new EntityIceGiant(null);
        giant.initialize(OwnerIdentity.of(new EntityZombie(null)), 600, 2, 1.5);
        assertEquals(1.4F, giant.width, 0);
        assertEquals(2.9F, giant.height, 0);
        assertEquals(150, giant.getMaxHealth(), 0);
        assertEquals(
            14,
            giant.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        giant.handleHealthUpdate((byte) 4);
        assertEquals(10, giant.getAttackAnimation());
    }

    @Test
    public void decoyIsHarmlessAndInvulnerable() {
        EntityDecoy decoy = new EntityDecoy(null);
        assertTrue(decoy.isEntityInvulnerable());
        assertFalse(decoy.attackEntityFrom(DamageSource.magic, 100));
        assertFalse(decoy.attackEntityAsMob(new EntityZombie(null)));
        assertFalse(decoy.isValidMinionTarget(new EntityZombie(null)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnboundedMinionStats() {
        new EntityPhoenix(null).initialize(OwnerIdentity.of(new EntityZombie(null)), 600, Double.NaN, 1);
    }

    private static EntityArcaneMinion create(EntityArcaneMinion original) {
        return original instanceof EntityDecoy ? new EntityDecoy(null)
            : original instanceof EntityPhoenix ? new EntityPhoenix(null) : new EntityIceGiant(null);
    }
}
