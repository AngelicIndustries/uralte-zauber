package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.util.Vec3;

import org.junit.Test;

public class LightningPulseBehaviorTest {

    @Test
    public void usesSphericalEntityPositionTargeting() {
        EntityZombie target = new EntityZombie(null);
        target.setPosition(0, 0, 3);
        assertTrue(LightningPulseBehavior.isWithinRadius(target, 0, 0, 0, 9));

        target.setPosition(0, 0, 3.01);
        assertFalse(LightningPulseBehavior.isWithinRadius(target, 0, 0, 0, 9));
    }

    @Test
    public void repulsionIsHorizontalAndUsesTheOfficialFixedSpeed() {
        Vec3 velocity = LightningPulseBehavior.calculateRepulsion(1, 2, 4, 6, 0.8);

        assertEquals(0.48, velocity.xCoord, 0.000001);
        assertEquals(0, velocity.yCoord, 0);
        assertEquals(0.64, velocity.zCoord, 0.000001);
    }

    @Test
    public void coincidentHorizontalPositionsDoNotProduceInvalidMotion() {
        assertNull(LightningPulseBehavior.calculateRepulsion(1, 2, 1, 2, 0.8));
    }
}
