package org.fentanylsolutions.uraltezauber.common.enchantment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionFrost;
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

    @Test
    public void freezingWeaponLevelControlsDurationAndHonoursFrostImmunity() throws Exception {
        int frostId = firstAvailablePotionId();
        PotionFrost previous = ModPotions.frost;
        try {
            java.lang.reflect.Constructor<PotionFrost> constructor = PotionFrost.class
                .getDeclaredConstructor(int.class, double.class);
            constructor.setAccessible(true);
            ModPotions.frost = constructor.newInstance(frostId, 0.5);
            EntityZombie swordTarget = new RecordingZombie();
            EntityZombie arrowTarget = new RecordingZombie();

            assertTrue(ImbuementEventHandler.freeze(swordTarget, 2, 200));
            PotionEffect swordFrost = swordTarget.getActivePotionEffect(ModPotions.frost);
            assertNotNull(swordFrost);
            assertEquals(400, swordFrost.getDuration());
            assertEquals(0, swordFrost.getAmplifier());

            assertTrue(ImbuementEventHandler.freeze(arrowTarget, 2, 150));
            assertEquals(
                300,
                arrowTarget.getActivePotionEffect(ModPotions.frost)
                    .getDuration());
            assertFalse(ImbuementEventHandler.freeze(new EntitySnowman(null), 2, 200));
            assertFalse(ImbuementEventHandler.freeze(swordTarget, 0, 200));
        } finally {
            ModPotions.frost = previous;
            Potion.potionTypes[frostId] = null;
        }
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No free potion ID for test");
    }

    private static final class RecordingZombie extends EntityZombie {

        private RecordingZombie() {
            super(null);
        }

        @Override
        protected void onNewPotionEffect(PotionEffect effect) {}
    }
}
