package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.junit.Test;

public class FireResistanceBehaviorTest {

    @Test
    public void appliesVanillaFireResistanceWithResolvedDurationAndAmplifier() {
        EntityZombie target = new EntityZombie(new TestWorld());

        FireResistanceBehavior.applyEffect(target, 900, 1);

        PotionEffect effect = target.getActivePotionEffect(Potion.fireResistance);
        assertNotNull(effect);
        assertEquals(900, effect.getDuration());
        assertEquals(1, effect.getAmplifier());
        assertTrue(target.isPotionActive(Potion.fireResistance));
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "fire-resistance-behavior-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
