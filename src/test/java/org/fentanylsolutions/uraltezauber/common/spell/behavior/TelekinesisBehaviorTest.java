package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class TelekinesisBehaviorTest {

    @Test
    public void calculatesOfficialItemPullVelocity() {
        Vec3 velocity = TelekinesisBehavior.calculatePullVelocity(Vec3.createVectorHelper(8, 4, -2), 2, 1, 4, 6);

        assertEquals(1, velocity.xCoord, 0.000001);
        assertEquals(0.5, velocity.yCoord, 0.000001);
        assertEquals(-1, velocity.zCoord, 0.000001);
    }

    @Test
    public void calculatesOfficialDisarmPullVelocity() {
        Vec3 velocity = TelekinesisBehavior.calculatePullVelocity(Vec3.createVectorHelper(10, 5, -10), 0, 1, 0, 20);

        assertEquals(0.5, velocity.xCoord, 0.000001);
        assertEquals(0.2, velocity.yCoord, 0.000001);
        assertEquals(-0.5, velocity.zCoord, 0.000001);
    }

    @Test
    public void defaultDisarmWhitelistIncludesRequestedEntities() {
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "Player"));
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "Zombie"));
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "PigZombie"));
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "Skeleton"));
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "VillagerGolem"));
        assertTrue(contains(GameplayConfig.telekinesisDisarmWhitelist, "Enderman"));
    }

    private static boolean contains(String[] values, String expected) {
        for (String value : values) {
            if (expected.equals(value)) {
                return true;
            }
        }
        return false;
    }
}
