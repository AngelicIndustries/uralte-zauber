package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class LeapBehaviorTest {

    @Test
    public void appliesOfficialVerticalAndLookVectorVelocity() {
        EntityZombie caster = new EntityZombie((World) null);
        caster.rotationYaw = -90;
        caster.rotationPitch = 0;
        caster.motionX = 0.1;
        caster.motionY = -0.4;
        caster.motionZ = -0.2;

        LeapBehavior.applyVelocity(caster, 0.3, 0.65);

        assertEquals(0.4, caster.motionX, 0.000001);
        assertEquals(0.65, caster.motionY, 0.000001);
        assertEquals(-0.2, caster.motionZ, 0.000001);
        assertTrue(caster.velocityChanged);
    }
}
