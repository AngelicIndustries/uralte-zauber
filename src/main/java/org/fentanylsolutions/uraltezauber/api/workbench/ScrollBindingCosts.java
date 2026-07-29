package org.fentanylsolutions.uraltezauber.api.workbench;

/**
 * Overflow-safe crystal-cost rules for copying spells onto blank scrolls.
 */
public final class ScrollBindingCosts {

    public static long totalMana(int spellCost, int scrollCount, boolean continuous, int castingTicks) {
        if (spellCost < 0 || scrollCount <= 0 || castingTicks < 0) {
            throw new IllegalArgumentException("Scroll cost inputs are outside the supported range");
        }
        long multiplier = continuous ? castingTicks / 20L : 1L;
        return Math.multiplyExact(Math.multiplyExact((long) spellCost, scrollCount), multiplier);
    }

    public static int sourceItemsRequired(long totalMana, int manaPerItem) {
        if (totalMana < 0 || manaPerItem <= 0) {
            throw new IllegalArgumentException("Scroll mana must be non-negative and source value must be positive");
        }
        if (totalMana == 0) {
            return 0;
        }
        long required = (totalMana + manaPerItem - 1L) / manaPerItem;
        return (int) Math.min(Integer.MAX_VALUE, required);
    }

    private ScrollBindingCosts() {}
}
