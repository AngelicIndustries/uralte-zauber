package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySkeletonMinionTest {

    @Test
    public void summonStateAndOfficialEquipmentAreDeterministic() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySkeletonMinion original = new EntitySkeletonMinion(null, OwnerIdentity.of(owner), 600, 1.5, 2);
        original.setMinionVariant(EntitySkeletonMinion.Variant.STRAY);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySkeletonMinion decoded = new EntitySkeletonMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(EntitySkeletonMinion.Variant.STRAY, decoded.getMinionVariant());
        assertEquals(SpellIds.SUMMON_SKELETON, decoded.getSummoningSpellId());
        assertEquals(
            Items.bow,
            original.getHeldItem()
                .getItem());
        assertEquals(0, original.getSkeletonType());
        assertEquals(
            3,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(40, original.getMaxHealth(), 0);
    }

    @Test
    public void persistentDataRetainsOnlyEntityLocalSummonStateAndNoLoot() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySkeletonMinion original = new EntitySkeletonMinion(null, OwnerIdentity.of(owner), 240, 1, 1);
        original.setMinionVariant(EntitySkeletonMinion.Variant.WITHER);
        NBTTagCompound data = new NBTTagCompound();

        // The stripped unit-test runtime does not bootstrap vanilla item IDs.
        original.getLastActiveItems()[0] = null;
        original.writeEntityToNBT(data);
        EntitySkeletonMinion decoded = new EntitySkeletonMinion(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
        assertEquals(EntitySkeletonMinion.Variant.WITHER, decoded.getMinionVariant());
        assertEquals(SpellIds.SUMMON_SKELETON, decoded.getSummoningSpellId());
        assertNull(original.getDropItem());
        assertEquals(0, original.getExperiencePoints(null));
    }

    @Test
    public void dedicatedWitherSummonUsesOfficialMeleeStateAndRetainsSpellIdentity() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySkeletonMinion original = new EntitySkeletonMinion(
            null,
            OwnerIdentity.of(owner),
            600,
            1.5,
            2,
            EntitySkeletonMinion.Variant.WITHER);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySkeletonMinion decoded = new EntitySkeletonMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(EntitySkeletonMinion.Variant.WITHER, decoded.getMinionVariant());
        assertEquals(SpellIds.SUMMON_WITHER_SKELETON, decoded.getSummoningSpellId());
        assertEquals(
            Items.stone_sword,
            original.getHeldItem()
                .getItem());
        assertEquals(1, original.getSkeletonType());
        assertEquals(
            6,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(40, original.getMaxHealth(), 0);
        assertTrue(original.canAttackClass(EntityCreeper.class));
        assertFalse(original.canAttackClass(EntityGhast.class));

        NBTTagCompound data = new NBTTagCompound();
        // The stripped unit-test runtime does not bootstrap vanilla item IDs.
        original.getLastActiveItems()[0] = null;
        original.writeEntityToNBT(data);
        EntitySkeletonMinion loaded = new EntitySkeletonMinion(null);
        loaded.readEntityFromNBT(data);
        assertEquals(EntitySkeletonMinion.Variant.WITHER, loaded.getMinionVariant());
        assertEquals(SpellIds.SUMMON_WITHER_SKELETON, loaded.getSummoningSpellId());
    }
}
