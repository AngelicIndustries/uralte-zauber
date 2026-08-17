package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityLightningWraithTest {

    @Test
    public void spawnDataRetainsOwnerLifetimeAndOfficialAttributes() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityLightningWraith original = new EntityLightningWraith(null, OwnerIdentity.of(owner), 600, 1.5, 2);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityLightningWraith decoded = new EntityLightningWraith(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getRemainingLifetimeTicks());
        assertEquals(SpellIds.SUMMON_LIGHTNING_WRAITH, decoded.getSummoningSpellId());
        assertEquals(
            9,
            original.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                .getBaseValue(),
            0);
        assertEquals(40, original.getMaxHealth(), 0);
        assertFalse(original.isImmuneToFire());
        assertTrue(original.canAttackClass(EntityCreeper.class));
        assertTrue(original.canAttackClass(EntityGhast.class));
    }

    @Test
    public void persistentDataRetainsSummonStateAndNoLoot() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityLightningWraith original = new EntityLightningWraith(null, OwnerIdentity.of(owner), 240, 1, 1);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        EntityLightningWraith decoded = new EntityLightningWraith(null);
        decoded.readEntityFromNBT(data);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(240, decoded.getRemainingLifetimeTicks());
        assertNull(original.getDropItem());
        assertEquals(0, original.getExperiencePoints(null));
        assertFalse(decoded.isImmuneToFire());
    }

    @Test
    public void arcTraceConnectsWraithToTargetCentre() {
        EntityLightningWraith wraith = new EntityLightningWraith(null);
        EntityZombie target = new EntityZombie((World) null);
        wraith.setPosition(1, 2, 3);
        wraith.rotationYaw = -90;
        target.setPosition(6, 4, 3);

        SpellRayTrace trace = wraith.createArcTrace(target);
        Vec3 end = trace.getEnd();

        assertSame(target, trace.getHit().entityHit);
        assertEquals(target.posX, end.xCoord, 1.0E-6);
        assertEquals(target.posY + target.height / 2, end.yCoord, 1.0E-6);
        assertEquals(target.posZ, end.zCoord, 1.0E-6);
    }
}
