package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntitySmokeBombTest {

    @Test
    public void spawnDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySmokeBomb original = new EntitySmokeBomb(null, caster, 10, 4.5, 1.5F, 180);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntitySmokeBomb decoded = new EntitySmokeBomb(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(1.5F, decoded.getBlastMultiplier(), 0);
        assertEquals(4.5, decoded.getBlastRadius(), 0);
        assertEquals(180, decoded.getEffectDuration());
    }

    @Test
    public void persistentDataRetainsOwnerAndResolvedProperties() {
        EntityZombie caster = new EntityZombie((World) null);
        EntitySmokeBomb original = new EntitySmokeBomb(null, caster, 10, 6, 2, 240);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntitySmokeBomb decoded = new EntitySmokeBomb(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(2, decoded.getBlastMultiplier(), 0);
        assertEquals(6, decoded.getBlastRadius(), 0);
        assertEquals(240, decoded.getEffectDuration());
    }

    @Test
    public void officialHorizontalRangeDeterminesLaunchVelocity() {
        EntityZombie caster = new EntityZombie((World) null);
        double launchHeight = caster.getEyeHeight() - 0.1;
        double expected = 10 / Math.sqrt(2 * launchHeight / 0.03);

        assertEquals(expected, EntityBomb.calculateLaunchVelocity(10, caster), 0.000001);
        assertEquals(10 / Math.sqrt(2 * 0.375 / 0.03), EntityBomb.calculateLaunchVelocity(10, 0.375), 0.000001);
    }

    @Test
    public void positionalLaunchRetainsUnloadedOwner() {
        EntityZombie owner = new EntityZombie((World) null);
        EntitySmokeBomb bomb = new EntitySmokeBomb(
            null,
            OwnerIdentity.of(owner.getUniqueID()),
            1,
            2,
            3,
            net.minecraft.util.Vec3.createVectorHelper(1, 0, 0),
            10,
            4,
            1.5F,
            180);

        assertEquals(owner.getUniqueID(), bomb.getSpellOwnerId());
        assertEquals(1, bomb.posX, 0);
        assertEquals(2, bomb.posY, 0);
        assertEquals(3, bomb.posZ, 0);
    }
}
