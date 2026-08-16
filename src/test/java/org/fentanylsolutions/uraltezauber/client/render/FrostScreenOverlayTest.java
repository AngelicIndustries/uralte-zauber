package org.fentanylsolutions.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionFrost;
import org.junit.Test;

public class FrostScreenOverlayTest {

    @Test
    public void activatesOnlyWhileEntityHasFrost() throws Exception {
        int frostId = firstAvailablePotionId();
        PotionFrost previous = ModPotions.frost;
        try {
            java.lang.reflect.Constructor<PotionFrost> constructor = PotionFrost.class
                .getDeclaredConstructor(int.class, double.class);
            constructor.setAccessible(true);
            ModPotions.frost = constructor.newInstance(frostId, 0.5);
            EntityZombie entity = new RecordingZombie();

            assertEquals(0, ModPotions.frost.getLiquidColor());
            assertFalse(FrostScreenOverlay.isFrosted(null));
            assertFalse(FrostScreenOverlay.isFrosted(entity));
            entity.addPotionEffect(new PotionEffect(ModPotions.frost.id, 40, 0));
            assertTrue(FrostScreenOverlay.isFrosted(entity));
            entity.removePotionEffectClient(ModPotions.frost.id);
            assertFalse(FrostScreenOverlay.isFrosted(entity));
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
