package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class DartBehaviorTest {

    @Test
    public void launchVelocityMatchesOfficialGravityRangeCalculation() {
        EntityZombie caster = new EntityZombie((World) null);

        float velocity = DartBehavior.calculateLaunchVelocity(15, caster);

        assertEquals(15 / Math.sqrt(2 * (caster.getEyeHeight() - 0.1) / 0.05), velocity, 0.000001);
        assertEquals(15 / Math.sqrt(2 * 0.375 / 0.05), DartBehavior.calculateLaunchVelocity(15, 0.375), 0.000001);
    }
}
