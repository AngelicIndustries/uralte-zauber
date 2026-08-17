package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityLightningDiscTest {

    @Test
    public void spawnDataRetainsOwnerResolvedPropertiesAndOriginalBounds() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningDisc original = new EntityLightningDisc(null, caster, 14.5F, 4.5F);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityLightningDisc decoded = new EntityLightningDisc(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(14.5F, decoded.getSpellDamage(), 0);
        assertEquals(4.5F, decoded.getSeekingStrength(), 0);
        assertEquals(EntityLightningDisc.LIFETIME, decoded.getLifetime());
        assertEquals(2, decoded.width, 0);
        assertEquals(0.5F, decoded.height, 0);
        assertEquals(-1, decoded.getSeekingTargetId());
    }

    @Test
    public void persistentDataRetainsPropertiesWithoutAccumulatingTargetState() {
        EntityZombie caster = new EntityZombie((World) null);
        EntityLightningDisc original = new EntityLightningDisc(null, caster, 12, 5);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityLightningDisc decoded = new EntityLightningDisc(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(12, decoded.getSpellDamage(), 0);
        assertEquals(5, decoded.getSeekingStrength(), 0);
        assertEquals(-1, decoded.getSeekingTargetId());
        assertFalse(data.hasKey("seekingTarget"));
    }

    @Test
    public void entityImpactsPierceButBlockImpactsStopTheDisc() {
        MovingObjectPosition entityImpact = new MovingObjectPosition(new EntityZombie((World) null));
        MovingObjectPosition blockImpact = new MovingObjectPosition(1, 2, 3, 1, Vec3.createVectorHelper(1, 2, 3));

        assertFalse(EntityLightningDisc.stopsOnImpact(entityImpact));
        assertTrue(EntityLightningDisc.stopsOnImpact(blockImpact));
    }
}
