package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class HealAllyBehaviorTest {

    private final HealAllyBehavior behavior = new HealAllyBehavior();

    @Test
    public void fullHealthLivingTargetStillCountsAsSuccessfulHit() {
        EntityZombie target = new EntityZombie((World) null);
        target.setHealth(target.getMaxHealth());

        assertTrue(behavior.onEntityHit(null, null, target));
    }

    @Test
    public void nonLivingTargetDoesNotCountAsSuccessfulHit() {
        assertFalse(behavior.onEntityHit(null, null, new EntityItem((World) null)));
    }
}
