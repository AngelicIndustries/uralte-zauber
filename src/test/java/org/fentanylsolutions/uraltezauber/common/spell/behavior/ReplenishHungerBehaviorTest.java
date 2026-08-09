package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.FoodStats;

import org.junit.Test;

public class ReplenishHungerBehaviorTest {

    @Test
    public void restoresOfficialFoodAndSaturationAmounts() {
        FoodStats foodStats = foodStats(10, 0);

        assertTrue(ReplenishHungerBehavior.replenish(foodStats, 6, 0.1F));
        assertEquals(16, foodStats.getFoodLevel());
        assertEquals(1.2F, foodStats.getSaturationLevel(), 0.0001F);
    }

    @Test
    public void vanillaFoodStatsCapsFoodAtTwenty() {
        FoodStats foodStats = foodStats(18, 1);

        assertTrue(ReplenishHungerBehavior.replenish(foodStats, 6, 0.1F));
        assertEquals(20, foodStats.getFoodLevel());
        assertEquals(2.2F, foodStats.getSaturationLevel(), 0.0001F);
    }

    @Test
    public void fullFoodBarRejectsTheCastWithoutChangingStats() {
        FoodStats foodStats = foodStats(20, 5);

        assertFalse(ReplenishHungerBehavior.replenish(foodStats, 6, 0.1F));
        assertEquals(20, foodStats.getFoodLevel());
        assertEquals(5, foodStats.getSaturationLevel(), 0.0001F);
    }

    private static FoodStats foodStats(int foodLevel, float saturationLevel) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("foodLevel", foodLevel);
        tag.setInteger("foodTickTimer", 0);
        tag.setFloat("foodSaturationLevel", saturationLevel);
        tag.setFloat("foodExhaustionLevel", 0);
        FoodStats foodStats = new FoodStats();
        foodStats.readNBT(tag);
        return foodStats;
    }
}
