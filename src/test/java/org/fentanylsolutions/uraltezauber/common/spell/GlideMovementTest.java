package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class GlideMovementTest {

    private static final GlideStats OFFICIAL_STATS = new GlideStats(0.4, 0.1, 0.1);

    @Test
    public void fallingCasterGlidesAlongHorizontalLookDirection() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.rotationYaw = -90;
        caster.rotationPitch = 35;
        caster.motionX = 0.1;
        caster.motionY = -0.7;
        caster.motionZ = -0.2;
        caster.fallDistance = 12;
        double expectedMotionX = caster.motionX + caster.getLookVec().xCoord * 0.1;

        assertTrue(GlideMovement.apply(caster, OFFICIAL_STATS));

        assertEquals(expectedMotionX, caster.motionX, 0.000001);
        assertEquals(-0.1, caster.motionY, 0.000001);
        assertEquals(-0.2, caster.motionZ, 0.000001);
        assertEquals(0, caster.fallDistance, 0);
    }

    @Test
    public void horizontalAccelerationStopsWhenEitherComponentReachesSpeedLimit() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.rotationYaw = -90;
        caster.motionX = 0.4;
        caster.motionY = -0.2;
        caster.motionZ = 0;

        assertTrue(GlideMovement.apply(caster, OFFICIAL_STATS));
        assertEquals(0.4, caster.motionX, 0);
        assertEquals(0, caster.motionZ, 0);
    }

    @Test
    public void slowFallsAndWaterDoNotActivateGlide() {
        EntityZombie slow = new EntityZombie((World) null);
        slow.motionY = GlideMovement.ACTIVATION_FALL_SPEED;
        slow.fallDistance = 4;
        assertFalse(GlideMovement.apply(slow, OFFICIAL_STATS));
        assertEquals(4, slow.fallDistance, 0);

        EntityZombie wet = new WetZombie();
        wet.motionY = -1;
        wet.fallDistance = 4;
        assertFalse(GlideMovement.apply(wet, OFFICIAL_STATS));
        assertEquals(-1, wet.motionY, 0);
        assertEquals(4, wet.fallDistance, 0);
    }

    private static final class WetZombie extends EntityZombie {

        private WetZombie() {
            super((World) null);
        }

        @Override
        public boolean isInWater() {
            return true;
        }
    }
}
