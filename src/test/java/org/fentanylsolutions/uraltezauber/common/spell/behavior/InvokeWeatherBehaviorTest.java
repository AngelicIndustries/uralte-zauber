package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Random;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.storage.WorldInfo;

import org.junit.Test;

public class InvokeWeatherBehaviorTest {

    @Test
    public void startsRainAndUsesConfiguredThunderChance() {
        WorldInfo worldInfo = new WorldInfo(new NBTTagCompound());

        assertTrue(InvokeWeatherBehavior.toggleWeather(worldInfo, new FixedRandom(17, 0.19), 0.2));
        assertTrue(worldInfo.isRaining());
        assertTrue(worldInfo.isThundering());
        assertEquals((300 + 17) * 20, worldInfo.getRainTime());
        assertEquals(worldInfo.getRainTime(), worldInfo.getThunderTime());
    }

    @Test
    public void startsOrdinaryRainWhenThunderRollMisses() {
        WorldInfo worldInfo = new WorldInfo(new NBTTagCompound());

        assertTrue(InvokeWeatherBehavior.toggleWeather(worldInfo, new FixedRandom(0, 0.2), 0.2));
        assertTrue(worldInfo.isRaining());
        assertFalse(worldInfo.isThundering());
    }

    @Test
    public void clearsExistingWeatherForTheSameRandomizedInterval() {
        WorldInfo worldInfo = new WorldInfo(new NBTTagCompound());
        worldInfo.setRaining(true);
        worldInfo.setThundering(true);

        assertFalse(InvokeWeatherBehavior.toggleWeather(worldInfo, new FixedRandom(599, 0), 0.2));
        assertFalse(worldInfo.isRaining());
        assertFalse(worldInfo.isThundering());
        assertEquals((300 + 599) * 20, worldInfo.getRainTime());
        assertEquals(worldInfo.getRainTime(), worldInfo.getThunderTime());
    }

    @Test
    public void durationStaysWithinOfficialFiveToFifteenMinuteBounds() {
        Random random = new Random(0xBAD5EEDL);
        for (int sample = 0; sample < 1000; sample++) {
            int duration = InvokeWeatherBehavior.randomWeatherDuration(random);
            assertTrue(duration >= 300 * 20);
            assertTrue(duration <= 899 * 20);
            assertEquals(0, duration % 20);
        }
    }

    private static final class FixedRandom extends Random {

        private final int integer;
        private final double decimal;

        private FixedRandom(int integer, double decimal) {
            this.integer = integer;
            this.decimal = decimal;
        }

        @Override
        public int nextInt(int bound) {
            return integer;
        }

        @Override
        public double nextDouble() {
            return decimal;
        }
    }
}
