package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityBlazeMinionTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndOfficialAttributes() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityBlazeMinion original = new EntityBlazeMinion(null, OwnerIdentity.of(owner), 600, 1.5, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityBlazeMinion decoded = new EntityBlazeMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(SpellIds.SUMMON_BLAZE, decoded.getSummoningSpellId());
        assertEquals(
            9,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(40, original.getMaxHealth(), 0);
        assertTrue(original.canAttackClass(EntityCreeper.class));
        assertTrue(original.canAttackClass(EntityGhast.class));
    }

    @Test
    public void persistentDataRetainsSummonStateAndNoLoot() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityBlazeMinion original = new EntityBlazeMinion(null, OwnerIdentity.of(owner), 240, 1, 1);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityBlazeMinion decoded = new EntityBlazeMinion(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
        assertNull(original.getDropItem());
        assertEquals(0, original.getExperiencePoints(null));
    }
}
