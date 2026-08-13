package org.fentanylsolutions.uraltezauber.common.enchantment;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class ImbuementEventHandlerTest {

    @Test
    public void flamingSwordLevelControlsIgnitionAndHonoursFireImmunity() {
        EntityZombie target = new EntityZombie(null);

        assertTrue(ImbuementEventHandler.ignite(target, 2));
        assertTrue(target.isBurning());
        assertFalse(ImbuementEventHandler.ignite(target, 0));
        assertFalse(ImbuementEventHandler.ignite(new EntityBlaze(null), 2));
    }
}
