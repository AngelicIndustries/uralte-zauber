package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityZombieMinionTest {

    @Test
    public void spawnDataRetainsOwnerAndRemainingLifetime() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombieMinion original = new EntityZombieMinion(null, owner, 600, 1.5, 2);
        original.setMinionVariant(EntityZombieMinion.Variant.HUSK);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityZombieMinion decoded = new EntityZombieMinion(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(EntityZombieMinion.Variant.HUSK, decoded.getMinionVariant());
        assertEquals(SpellIds.SUMMON_ZOMBIE, decoded.getSummoningSpellId());
        assertEquals(
            4.5,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(40, original.getMaxHealth(), 0);
    }

    @Test
    public void persistentDataRetainsOnlyEntityLocalSummonState() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityZombieMinion original = new EntityZombieMinion(null, owner, 240, 1, 1);
        original.setMinionVariant(EntityZombieMinion.Variant.HUSK);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityZombieMinion decoded = new EntityZombieMinion(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
        assertEquals(EntityZombieMinion.Variant.HUSK, decoded.getMinionVariant());
    }
}
