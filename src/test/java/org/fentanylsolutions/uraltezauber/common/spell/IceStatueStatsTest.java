package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.assertEquals;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class IceStatueStatsTest {

    @Test
    public void bossDurationStartsAtOneAndAHalfSecondsAndOnlyGrowsSlightly() {
        double oldIncrease = GameplayConfig.durationIncreasePerLevel;
        int oldBase = GameplayConfig.iceStatueBossBaseDurationTicks;
        int oldPerUpgrade = GameplayConfig.iceStatueBossDurationPerUpgradeTicks;
        int oldMaximum = GameplayConfig.iceStatueBossMaximumDurationTicks;
        try {
            GameplayConfig.durationIncreasePerLevel = 0.25;
            GameplayConfig.iceStatueBossBaseDurationTicks = 30;
            GameplayConfig.iceStatueBossDurationPerUpgradeTicks = 5;
            GameplayConfig.iceStatueBossMaximumDurationTicks = 60;

            assertEquals(30, IceStatueStats.bossDurationTicks(1));
            assertEquals(35, IceStatueStats.bossDurationTicks(1.25));
            assertEquals(45, IceStatueStats.bossDurationTicks(1.75));
            assertEquals(60, IceStatueStats.bossDurationTicks(10));
        } finally {
            GameplayConfig.durationIncreasePerLevel = oldIncrease;
            GameplayConfig.iceStatueBossBaseDurationTicks = oldBase;
            GameplayConfig.iceStatueBossDurationPerUpgradeTicks = oldPerUpgrade;
            GameplayConfig.iceStatueBossMaximumDurationTicks = oldMaximum;
        }
    }
}
