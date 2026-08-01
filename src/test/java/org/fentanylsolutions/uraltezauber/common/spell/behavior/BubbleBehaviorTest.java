package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.entity.EntityBubble;
import org.junit.Test;

public class BubbleBehaviorTest {

    @Test
    public void detectsOnlyLivingTargetsCarriedByAnActiveBubble() {
        EntityZombie target = new EntityZombie((World) null);
        EntityBubble bubble = new EntityBubble(null);

        assertFalse(BubbleBehavior.hasActiveBubble(target));
        target.mountEntity(bubble);
        assertTrue(BubbleBehavior.hasActiveBubble(target));
        bubble.setDead();
        assertFalse(BubbleBehavior.hasActiveBubble(target));
    }
}
