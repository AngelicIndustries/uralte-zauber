package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class FrostRayBehaviorTest {

    @Test
    public void damagesEveryTenCastingTicks() {
        assertFalse(FrostRayBehavior.isDamageTick(1));
        assertFalse(FrostRayBehavior.isDamageTick(9));
        assertTrue(FrostRayBehavior.isDamageTick(10));
        assertTrue(FrostRayBehavior.isDamageTick(20));
    }

    @Test
    public void doublesDamageAgainstHotMobs() {
        assertEquals(2, FrostRayBehavior.damageMultiplier(new EntityBlaze(null)), 0);
        assertEquals(2, FrostRayBehavior.damageMultiplier(new EntityMagmaCube(null)), 0);
        assertEquals(1, FrostRayBehavior.damageMultiplier(new EntityZombie(null)), 0);
    }
}
