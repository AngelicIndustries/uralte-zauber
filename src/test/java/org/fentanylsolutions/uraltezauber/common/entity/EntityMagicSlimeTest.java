package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityMagicSlimeTest {

    @Test
    public void spawnDataRetainsOfficialSizeOwnerAndLifetime() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie victim = new EntityZombie((World) null);
        EntityMagicSlime original = new EntityMagicSlime(null, OwnerIdentity.of(owner), victim, 200);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityMagicSlime decoded = new EntityMagicSlime(null);
        decoded.readSpawnData(buffer);

        assertSame(victim, original.ridingEntity);
        assertSame(original, victim.riddenByEntity);
        assertEquals(2, original.getSlimeSize());
        assertEquals(4, original.getMaxHealth(), 0);
        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(200, decoded.getRemainingLifetimeTicks());
        assertEquals(SpellIds.SLIME, decoded.getSummoningSpellId());
    }

    @Test
    public void persistentDataRetainsSummonStateAndNoLoot() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityMagicSlime original = new EntityMagicSlime(null, OwnerIdentity.of(owner), new EntityZombie(null), 73);
        original.setHealth(2);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityMagicSlime decoded = new EntityMagicSlime(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(73, decoded.getRemainingLifetimeTicks());
        assertEquals(2, decoded.getSlimeSize());
        assertEquals(2, decoded.getHealth(), 0);
        assertNull(original.getDropItem());
        assertEquals(0, original.getExperiencePoints(null));
        assertFalse(original.canPickUpLoot());
    }

    @Test
    public void burstImmediatelyReleasesVictimWithoutVanillaSplitting() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombie victim = new EntityZombie((World) null);
        EntityMagicSlime slime = new EntityMagicSlime(null, OwnerIdentity.of(owner), victim, 200);

        slime.setDead();

        assertTrue(slime.isDead);
        assertEquals(0, slime.getHealth(), 0);
        assertNull(slime.ridingEntity);
        assertNull(victim.riddenByEntity);
    }

    @Test
    public void ignoresSuffocationAndVanillaContactDamage() {
        EntityMagicSlime slime = new EntityMagicSlime(null);

        assertFalse(slime.attackEntityFrom(DamageSource.inWall, 1));
        assertFalse(slime.canDamagePlayer());
    }

    @Test
    public void attackCadenceMatchesOfficialSixteenTickPulse() {
        assertFalse(EntityMagicSlime.isAttackTick(0));
        assertTrue(EntityMagicSlime.isAttackTick(1));
        assertFalse(EntityMagicSlime.isAttackTick(16));
        assertTrue(EntityMagicSlime.isAttackTick(17));
        assertTrue(EntityMagicSlime.isAttackTick(33));
    }

    @Test
    public void spawnInitializationRemovesVanillaSizeRandomization() {
        EntityMagicSlime slime = new EntityMagicSlime(null);
        IEntityLivingData marker = new IEntityLivingData() {};

        assertSame(marker, slime.onSpawnWithEgg(marker));
        assertEquals(2, slime.getSlimeSize());
    }
}
