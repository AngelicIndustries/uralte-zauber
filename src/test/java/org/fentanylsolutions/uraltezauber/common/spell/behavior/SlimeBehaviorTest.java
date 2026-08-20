package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

public class SlimeBehaviorTest {

    @Test
    public void rejectsTargetsWhoseSingleRiderSlotIsAlreadyOccupied() {
        EntityZombie target = new EntityZombie((World) null);
        EntityZombie passenger = new EntityZombie((World) null);

        assertFalse(SlimeBehavior.hasOccupiedRiderSlot(target));
        passenger.mountEntity(target);
        assertTrue(SlimeBehavior.hasOccupiedRiderSlot(target));
        passenger.mountEntity(null);
        assertFalse(SlimeBehavior.hasOccupiedRiderSlot(target));
    }
}
