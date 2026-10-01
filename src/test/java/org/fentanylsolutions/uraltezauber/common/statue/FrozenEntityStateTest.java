package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityChicken;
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
    private static final FrozenEntityState.Snapshot STONE_SNAPSHOT = new FrozenEntityState.Snapshot(
        StatueMaterial.STONE,
        0,
        0,
        0,
        SNAPSHOT.pose());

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
    public void petrifiedStateUsesTheSamePersistentLiveEntityFramework() {
        EntityZombie original = new EntityZombie((World) null);
        FrozenEntityState.applyClient(original, STONE_SNAPSHOT);
        NBTTagCompound data = new NBTTagCompound();

        original.writeToNBT(data);
        EntityZombie decoded = new EntityZombie((World) null);
        decoded.readFromNBT(data);

        assertTrue(FrozenEntityState.isPetrified(decoded));
        assertFalse(FrozenEntityState.isIceStatue(decoded));
        assertEquals(
            StatueMaterial.STONE,
            FrozenEntityState.snapshot(decoded)
                .material());
        assertEquals(
            STONE_SNAPSHOT.pose(),
            FrozenEntityState.snapshot(decoded)
                .pose());
    }

    @Test
    public void stoneAnchorMigrationKeepsPoseCollisionAndWeatherTimersWithoutBlocks() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState.applyClient(zombie, STONE_SNAPSHOT);
        NBTTagCompound state = FrozenEntityState.validState(zombie);
        state.removeTag("entityOnly");
        state.setInteger("anchorParts", 2);
        state.setInteger("anchorX", 12);
        state.setInteger("anchorY", 64);
        state.setInteger("anchorZ", -9);

        FrozenEntityState.detachStoneAnchor(zombie, 600, 800);

        assertTrue(FrozenEntityState.isPetrified(zombie));
        assertSame(zombie.boundingBox, FrozenEntityState.solidCollisionBox(zombie));
        assertEquals(
            STONE_SNAPSHOT.pose(),
            FrozenEntityState.snapshot(zombie)
                .pose());
        assertFalse(state.hasKey("anchorParts"));
        assertFalse(state.hasKey("anchorY"));
        assertEquals(600, state.getLong("minimumReleaseAt"));
        assertEquals(800, state.getLong("nextWeatherCheckAt"));
        assertEquals(
            5,
            FrozenEntityState.snapshot(zombie)
                .hitsRemaining());
    }

    @Test
    public void petrifiedStateReleasesTheOriginalEntityInsteadOfReconstructingIt() {
        EntityZombie zombie = new EntityZombie((World) null);
        FrozenEntityState.applyClient(zombie, STONE_SNAPSHOT);

        assertTrue(FrozenEntityState.releasePetrified(zombie));
        assertFalse(FrozenEntityState.isFrozen(zombie));
        assertFalse(FrozenEntityState.releasePetrified(zombie));
    }

    @Test
    public void legacyIceStatueDataMigratesIntoTheSharedMaterialState() {
        EntityZombie zombie = new EntityZombie((World) null);
        NBTTagCompound legacy = new NBTTagCompound();
        legacy.setInteger("v", 1);
        legacy.setLong("expiresAt", SNAPSHOT.expiresAt());
        legacy.setInteger("hits", SNAPSHOT.hitsRemaining());
        legacy.setInteger("dimension", SNAPSHOT.dimension());
        SNAPSHOT.pose()
            .writeTo(legacy);
        zombie.getEntityData()
            .setTag("uraltezauber:ice_statue", legacy);

        FrozenEntityState.Snapshot migrated = FrozenEntityState.snapshot(zombie);

        assertEquals(StatueMaterial.ICE, migrated.material());
        assertEquals(SNAPSHOT.pose(), migrated.pose());
        assertFalse(
            zombie.getEntityData()
                .hasKey("uraltezauber:ice_statue"));
        assertTrue(
            zombie.getEntityData()
                .hasKey("uraltezauber:statue_stasis", 10));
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
        assertFalse(
            data.getCompoundTag("ForgeData")
                .hasKey("uraltezauber:statue_stasis"));
    }

    @Test
    public void chickenWingInterpolationIsPinnedForBothStatueMaterials() {
        for (FrozenEntityState.Snapshot snapshot : new FrozenEntityState.Snapshot[] { SNAPSHOT, STONE_SNAPSHOT }) {
            EntityChicken chicken = new EntityChicken((World) null);
            chicken.field_70886_e = 2.4F;
            chicken.destPos = .85F;
            chicken.field_70888_h = .9F;
            chicken.field_70884_g = .2F;
            chicken.field_70889_i = .7F;

            FrozenEntityState.applyClient(chicken, snapshot);

            assertEquals(2.4F, chicken.field_70886_e, 0);
            assertEquals(.85F, chicken.destPos, 0);
            assertEquals(chicken.field_70886_e, chicken.field_70888_h, 0);
            assertEquals(chicken.destPos, chicken.field_70884_g, 0);
            assertEquals(.7F, chicken.field_70889_i, 0); // Resume the native wing motion when thawed.
        }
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

    @Test
    public void frozenAndThawedPacketsDiscardQueuedVanillaInterpolation() {
        InterpolationZombie zombie = new InterpolationZombie();
        zombie.pendingSteps = 3;

        FrozenEntityState.applyClient(zombie, SNAPSHOT);

        assertEquals(0, zombie.pendingSteps);
        assertEquals(SNAPSHOT.x(), zombie.pendingX, 0);
        assertEquals(SNAPSHOT.y(), zombie.pendingY, 0);
        assertEquals(SNAPSHOT.z(), zombie.pendingZ, 0);
        assertEquals(SNAPSHOT.yaw(), zombie.pendingYaw, 0);

        zombie.pendingSteps = 3;
        FrozenEntityState.applyClient(zombie, FrozenEntityState.Snapshot.THAWED);

        assertEquals(0, zombie.pendingSteps);
    }

    private static final class InterpolationZombie extends EntityZombie implements FrozenEntityInterpolationAccess {

        private int pendingSteps;
        private double pendingX;
        private double pendingY;
        private double pendingZ;
        private double pendingYaw;
        private double pendingPitch;

        private InterpolationZombie() {
            super((World) null);
        }

        @Override
        public int uraltezauber$getPendingInterpolationSteps() {
            return pendingSteps;
        }

        @Override
        public double uraltezauber$getPendingX() {
            return pendingX;
        }

        @Override
        public double uraltezauber$getPendingY() {
            return pendingY;
        }

        @Override
        public double uraltezauber$getPendingZ() {
            return pendingZ;
        }

        @Override
        public double uraltezauber$getPendingYaw() {
            return pendingYaw;
        }

        @Override
        public double uraltezauber$getPendingPitch() {
            return pendingPitch;
        }

        @Override
        public void uraltezauber$clearPendingInterpolation(double x, double y, double z, float yaw, float pitch) {
            pendingSteps = 0;
            pendingX = x;
            pendingY = y;
            pendingZ = z;
            pendingYaw = yaw;
            pendingPitch = pitch;
        }
    }
}
