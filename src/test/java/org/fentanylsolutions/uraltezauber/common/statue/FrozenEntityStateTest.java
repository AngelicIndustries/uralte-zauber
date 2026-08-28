package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

public class FrozenEntityStateTest {

    private static final FrozenEntityState.Snapshot SNAPSHOT = new FrozenEntityState.Snapshot(
        true,
        1200,
        3,
        0,
        12.25,
        64,
        -8.5,
        35,
        -10,
        42,
        30);

    @Test
    public void clientSnapshotLocksTheOriginalEntityInPlace() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState.applyClient(zombie, SNAPSHOT);
        zombie.setPosition(100, 4, 100);
        zombie.motionX = 2;
        zombie.ticksExisted = 901;
        zombie.setFire(20);

        FrozenEntityState.lock(zombie, FrozenEntityState.validState(zombie));

        assertTrue(FrozenEntityState.isFrozen(zombie));
        assertEquals(12.25, zombie.posX, 0);
        assertEquals(64, zombie.posY, 0);
        assertEquals(-8.5, zombie.posZ, 0);
        assertEquals(0, zombie.motionX, 0);
        assertEquals(42, zombie.rotationYawHead, 0);
        assertEquals(30, zombie.renderYawOffset, 0);
        assertEquals(0, zombie.ticksExisted);
        assertFalse(zombie.isBurning());
    }

    @Test
    public void frozenStatePersistsWithTheEntityWithoutReplacingIt() {
        EntityZombie original = new EntityZombie((World) null);
        FrozenEntityState.applyClient(original, SNAPSHOT);
        NBTTagCompound data = new NBTTagCompound();

        original.writeToNBT(data);
        EntityZombie decoded = new EntityZombie((World) null);
        decoded.readFromNBT(data);

        FrozenEntityState.Snapshot decodedSnapshot = FrozenEntityState.snapshot(decoded);
        assertTrue(decodedSnapshot.frozen());
        assertEquals(SNAPSHOT.expiresAt(), decodedSnapshot.expiresAt());
        assertEquals(SNAPSHOT.hitsRemaining(), decodedSnapshot.hitsRemaining());
        assertEquals(SNAPSHOT.x(), decodedSnapshot.x(), 0);
    }

    @Test
    public void frozenEntityUsesItsBoundsAsSolidCollisionUntilThawed() {
        EntityZombie zombie = new EntityZombie((World) null);
        assertNull(FrozenEntityState.solidCollisionBox(zombie));

        FrozenEntityState.applyClient(zombie, SNAPSHOT);

        assertSame(zombie.boundingBox, FrozenEntityState.solidCollisionBox(zombie));

        FrozenEntityState.applyClient(zombie, FrozenEntityState.Snapshot.THAWED);
        assertNull(FrozenEntityState.solidCollisionBox(zombie));
    }

    @Test
    public void thawPacketStateRemovesAllPersistentFrozenData() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState.applyClient(zombie, SNAPSHOT);

        FrozenEntityState.applyClient(zombie, FrozenEntityState.Snapshot.THAWED);

        assertFalse(FrozenEntityState.isFrozen(zombie));
        NBTTagCompound data = new NBTTagCompound();
        zombie.writeToNBT(data);
        assertFalse(
            data.getCompoundTag("ForgeData")
                .hasKey("uraltezauber:ice_statue"));
    }

    @Test
    public void frozenSquidKeepsItsNativeModelInterpolationPose() {
        EntitySquid squid = new EntitySquid((World) null);
        FrozenEntityState.applyClient(squid, SNAPSHOT);
        squid.squidPitch = 22;
        squid.squidYaw = 41;
        squid.squidRotation = 1.5F;
        squid.tentacleAngle = 0.65F;
        squid.prevSquidPitch = -30;
        squid.prevSquidYaw = -40;
        squid.prevSquidRotation = -1;
        squid.lastTentacleAngle = -0.5F;

        FrozenEntityState.lock(squid, FrozenEntityState.validState(squid));

        assertEquals(squid.squidPitch, squid.prevSquidPitch, 0);
        assertEquals(squid.squidYaw, squid.prevSquidYaw, 0);
        assertEquals(squid.squidRotation, squid.prevSquidRotation, 0);
        assertEquals(squid.tentacleAngle, squid.lastTentacleAngle, 0);
    }
}
