package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySpiderMinionTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndOfficialAttributes() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySpiderMinion original = new EntitySpiderMinion(null, OwnerIdentity.of(owner), 600, 1.5, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySpiderMinion decoded = new EntitySpiderMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(SpellIds.SPIDER_SWARM, decoded.getSummoningSpellId());
        assertEquals(
            3,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(24, original.getMaxHealth(), 0);
        assertTrue(original.canAttackClass(EntityCreeper.class));
        assertFalse(original.canAttackClass(EntityGhast.class));
    }

    @Test
    public void persistentDataRetainsSummonStateAndNoLoot() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySpiderMinion original = new EntitySpiderMinion(null, OwnerIdentity.of(owner), 240, 1, 1);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntitySpiderMinion decoded = new EntitySpiderMinion(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
        assertNull(original.getDropItem());
        assertEquals(0, original.getExperiencePoints(null));
    }

    @Test
    public void summonedSpawnInitializationSkipsSpiderJockeyAndPotionRolls() {
        EntitySpiderMinion minion = new EntitySpiderMinion(null);
        IEntityLivingData marker = new IEntityLivingData() {};

        assertSame(marker, minion.onSpawnWithEgg(marker));
        assertTrue(
            minion.getActivePotionEffects()
                .isEmpty());
    }

    @Test
    public void poisonDurationMatchesVanillaCaveSpiderDifficultyRules() {
        assertEquals(0, EntitySpiderMinion.getPoisonDurationTicks(EnumDifficulty.PEACEFUL));
        assertEquals(0, EntitySpiderMinion.getPoisonDurationTicks(EnumDifficulty.EASY));
        assertEquals(140, EntitySpiderMinion.getPoisonDurationTicks(EnumDifficulty.NORMAL));
        assertEquals(300, EntitySpiderMinion.getPoisonDurationTicks(EnumDifficulty.HARD));
    }
}
