package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class DragonBreathStatsTest {

    @Test
    public void vanillaCloudWaitsThenGrowsFromThreeToSeven() {
        var stats = DragonBreathStats.defaults();
        assertEquals(3, stats.radiusAt(0), 0);
        assertEquals(3, stats.radiusAt(20), 0);
        assertEquals(5, stats.radiusAt(320), 0);
        assertEquals(7, stats.radiusAt(620), 0);
        assertEquals(7, stats.radiusAt(900), 0);
        assertEquals(6, stats.damage(), 0);
        assertEquals(4, stats.undeadHealing(), 0);
        assertEquals(20, stats.reapplicationDelay());
    }

    @Test
    public void cloudSnapshotRoundTripsEveryProperty() {
        var stats = new DragonBreathStats(400, 10, 30, 2, 5, 8, 3);
        var tag = new NBTTagCompound();
        stats.write(tag);
        assertEquals(stats, DragonBreathStats.read(tag));
    }

    @Test
    public void malformedJsonCannotCreateUnboundedCloudOrZeroDelay() {
        assertThrows(IllegalArgumentException.class, () -> new DragonBreathStats(600, 20, 0, 3, 7, 6, 4));
        assertThrows(IllegalArgumentException.class, () -> new DragonBreathStats(600, 20, 20, 3, Double.NaN, 6, 4));
        assertThrows(IllegalArgumentException.class, () -> new DragonBreathStats(600, 20, 20, 3, 1000, 6, 4));
    }
}
