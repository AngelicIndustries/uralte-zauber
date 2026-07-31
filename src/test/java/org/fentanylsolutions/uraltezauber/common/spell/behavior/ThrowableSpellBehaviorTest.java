package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class ThrowableSpellBehaviorTest {

    @Test
    public void officialHorizontalRangeDeterminesLaunchVelocity() {
        EntityZombie caster = new EntityZombie((World) null);
        double launchHeight = caster.getEyeHeight() - 0.1;
        double expected = 15 / Math.sqrt(2 * launchHeight / 0.03);

        assertEquals(expected, ThrowableSpellBehavior.calculateLaunchVelocity(15, caster), 0.000001);
        assertEquals(
            15 / Math.sqrt(2 * 0.375 / 0.03),
            ThrowableSpellBehavior.calculateLaunchVelocity(15, 0.375),
            0.000001);
    }
}
