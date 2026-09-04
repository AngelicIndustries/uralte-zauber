package org.fentanylsolutions.uraltezauber.common.statue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.junit.Test;

public class StatuePoseTest {

    private static final StatuePose POSE = new StatuePose(12.25, 64.0625, -8.5, 35, -10, 42, 30);

    @Test
    public void serializedPoseRoundTripsForFrozenEntitiesAndPetrifiedTiles() {
        NBTTagCompound parent = new NBTTagCompound();

        POSE.writeTo(parent, "pose");

        assertEquals(POSE, StatuePose.readFrom(parent, "pose"));
    }

    @Test
    public void sharedPoseApplicationLocksPositionAndEveryLivingRotationField() {
        EntityZombie zombie = new EntityZombie((World) null);
        zombie.motionX = 0.5;
        zombie.motionY = -0.25;
        zombie.motionZ = 1;
        zombie.fallDistance = 4;
        zombie.moveForward = 1;
        zombie.moveStrafing = -1;

        POSE.applyTo(zombie);

        assertEquals(POSE.x(), zombie.posX, 0);
        assertEquals(POSE.x(), zombie.prevPosX, 0);
        assertEquals(POSE.x(), zombie.lastTickPosX, 0);
        assertEquals(POSE.y(), zombie.posY, 0);
        assertEquals(POSE.z(), zombie.posZ, 0);
        assertEquals(POSE.yaw(), zombie.rotationYaw, 0);
        assertEquals(POSE.yaw(), zombie.prevRotationYaw, 0);
        assertEquals(POSE.pitch(), zombie.rotationPitch, 0);
        assertEquals(POSE.pitch(), zombie.prevRotationPitch, 0);
        assertEquals(POSE.headYaw(), zombie.rotationYawHead, 0);
        assertEquals(POSE.headYaw(), zombie.prevRotationYawHead, 0);
        assertEquals(POSE.bodyYaw(), zombie.renderYawOffset, 0);
        assertEquals(POSE.bodyYaw(), zombie.prevRenderYawOffset, 0);
        assertEquals(0, zombie.motionX, 0);
        assertEquals(0, zombie.motionY, 0);
        assertEquals(0, zombie.motionZ, 0);
        assertEquals(0, zombie.fallDistance, 0);
        assertEquals(0, zombie.moveForward, 0);
        assertEquals(0, zombie.moveStrafing, 0);
        assertTrue(POSE.isFinite());
    }

    @Test
    public void sharedReleaseKeepsTheLivePositionAndClearsQueuedInterpolationAtTheHeldRotation() {
        InterpolatingZombie zombie = new InterpolatingZombie();
        zombie.setPosition(20, 70, -4);

        POSE.releaseTo(zombie);

        assertEquals(20, zombie.posX, 0);
        assertEquals(70, zombie.posY, 0);
        assertEquals(-4, zombie.posZ, 0);
        assertEquals(POSE.yaw(), zombie.rotationYaw, 0);
        assertEquals(POSE.pitch(), zombie.rotationPitch, 0);
        assertEquals(1, zombie.clearCalls);
        assertEquals(20, zombie.clearedX, 0);
        assertEquals(POSE.yaw(), zombie.clearedYaw, 0);
    }

    private static final class InterpolatingZombie extends EntityZombie implements FrozenEntityInterpolationAccess {

        private int clearCalls;
        private double clearedX;
        private float clearedYaw;

        private InterpolatingZombie() {
            super((World) null);
        }

        @Override
        public int uraltezauber$getPendingInterpolationSteps() {
            return 3;
        }

        @Override
        public double uraltezauber$getPendingX() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingY() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingZ() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingYaw() {
            return 0;
        }

        @Override
        public double uraltezauber$getPendingPitch() {
            return 0;
        }

        @Override
        public void uraltezauber$clearPendingInterpolation(double x, double y, double z, float yaw, float pitch) {
            clearCalls++;
            clearedX = x;
            clearedYaw = yaw;
        }
    }
}
