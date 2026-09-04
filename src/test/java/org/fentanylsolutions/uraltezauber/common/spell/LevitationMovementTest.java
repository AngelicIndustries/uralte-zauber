package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class LevitationMovementTest {

    private static final LevitationStats OFFICIAL_STATS = new LevitationStats(0.5, 0.1);

    @Test
    public void acceleratesUpwardsAndCancelsAccumulatedFallDistance() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.motionY = -0.6;
        caster.fallDistance = 12;

        assertTrue(LevitationMovement.apply(caster, OFFICIAL_STATS));

        assertEquals(-0.5, caster.motionY, 0.000001);
        assertEquals(0, caster.fallDistance, 0);
    }

    @Test
    public void comparesBeforeAccelerationWithoutClampingTheResult() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.motionY = 0.45;

        assertTrue(LevitationMovement.apply(caster, OFFICIAL_STATS));
        assertEquals(0.55, caster.motionY, 0.000001);

        assertTrue(LevitationMovement.apply(caster, OFFICIAL_STATS));
        assertEquals(0.55, caster.motionY, 0.000001);
    }

    @Test
    public void rejectsUnsafeConfiguredMovementWithoutChangingTheCaster() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.motionY = -0.3;
        caster.fallDistance = 4;

        assertFalse(LevitationMovement.apply(caster, new LevitationStats(65, 0.1)));
        assertEquals(-0.3, caster.motionY, 0);
        assertEquals(4, caster.fallDistance, 0);
    }
}
