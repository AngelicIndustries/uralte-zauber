package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import net.minecraft.util.Vec3;

import org.junit.Test;

public class WhirlwindBehaviorTest {

    @Test
    public void launchesAlongOriginToTargetEyesWithOfficialUpwardBonus() {
        Vec3 horizontal = WhirlwindBehavior.calculateLaunchVelocity(vector(0, 0, 0), vector(3, 0, 4), 1.5);
        assertEquals(0.9, horizontal.xCoord, 0.000001);
        assertEquals(1, horizontal.yCoord, 0.000001);
        assertEquals(1.2, horizontal.zCoord, 0.000001);

        Vec3 elevated = WhirlwindBehavior.calculateLaunchVelocity(vector(0, 0, 0), vector(0, 3, 4), 1.5);
        assertEquals(0, elevated.xCoord, 0.000001);
        assertEquals(1.9, elevated.yCoord, 0.000001);
        assertEquals(1.2, elevated.zCoord, 0.000001);
    }

    @Test
    public void zeroRepulsionStillAppliesOfficialUpwardBonus() {
        Vec3 velocity = WhirlwindBehavior.calculateLaunchVelocity(vector(0, 0, 0), vector(1, 0, 0), 0);
        assertEquals(0, velocity.xCoord, 0);
        assertEquals(1, velocity.yCoord, 0);
        assertEquals(0, velocity.zCoord, 0);
    }

    @Test
    public void rejectsCoincidentOriginAndTargetEyes() {
        assertNull(WhirlwindBehavior.calculateLaunchVelocity(vector(1, 2, 3), vector(1, 2, 3), 1.5));
    }

    private static Vec3 vector(double x, double y, double z) {
        return Vec3.createVectorHelper(x, y, z);
    }
}
