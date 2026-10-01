package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class PhaseStepBehaviorTest {

    @Test
    public void eachRangeUpgradeAllowsOneMoreWallBlock() {
        assertEquals(1, PhaseStepBehavior.maximumThickness(1, 1, 0.25));
        assertEquals(2, PhaseStepBehavior.maximumThickness(1, 1.25, 0.25));
        assertEquals(4, PhaseStepBehavior.maximumThickness(1, 1.75, 0.25));
    }

    @Test
    public void invalidUpgradeIncrementCannotExplodeSearch() {
        assertEquals(1, PhaseStepBehavior.maximumThickness(1, 5, 0));
        assertEquals(64, PhaseStepBehavior.maximumThickness(1, 1000, 0.25));
    }

    @Test
    public void summonFacingInitializesEveryInterpolationField() {
        EntityZombie entity = new EntityZombie(null);
        SummonMasterCreatureBehavior.align(entity, 123.5F);
        assertEquals(123.5F, entity.rotationYaw, 0);
        assertEquals(123.5F, entity.prevRotationYaw, 0);
        assertEquals(123.5F, entity.rotationYawHead, 0);
        assertEquals(123.5F, entity.prevRotationYawHead, 0);
        assertEquals(123.5F, entity.renderYawOffset, 0);
        assertEquals(123.5F, entity.prevRenderYawOffset, 0);
    }
}
