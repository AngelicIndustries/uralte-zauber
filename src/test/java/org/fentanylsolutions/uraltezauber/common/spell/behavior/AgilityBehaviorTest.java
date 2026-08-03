package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

public class AgilityBehaviorTest {

    @Test
    public void appliesIndependentSpeedAndJumpEffects() {
        EntityZombie target = new EntityZombie(new TestWorld());

        AgilityBehavior.applyEffects(target, 600, 1, 700, 2);

        PotionEffect speed = target.getActivePotionEffect(Potion.moveSpeed);
        PotionEffect jump = target.getActivePotionEffect(Potion.jump);
        assertEquals(600, speed.getDuration());
        assertEquals(1, speed.getAmplifier());
        assertEquals(700, jump.getDuration());
        assertEquals(2, jump.getAmplifier());
    }

    @Test
    public void npcDuplicateGuardRequiresBothEffects() {
        EntityZombie target = new EntityZombie(new TestWorld());
        assertFalse(AgilityBehavior.hasAllEffects(target));

        target.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 600, 1));
        assertFalse(AgilityBehavior.hasAllEffects(target));

        target.addPotionEffect(new PotionEffect(Potion.jump.id, 600, 1));
        assertTrue(AgilityBehavior.hasAllEffects(target));
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "agility-behavior-test",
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
