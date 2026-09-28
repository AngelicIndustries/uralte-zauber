package org.fentanylsolutions.uraltezauber.common.spell;

import static org.junit.Assert.*;

import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class PossessionBowTest {

    @Test
    public void holdNeverShootsReleaseUsesVanillaChargeAndCannotRepeat() {
        var bow = new ItemStack(new ItemBow());
        var draw = new PossessionBow.Draw();
        assertEquals(-1, draw.update(bow, true, false, 10), 0);
        assertEquals(-1, draw.update(bow, true, false, 30), 0);
        assertEquals(1, draw.update(bow, false, false, 31), 0);
        assertEquals(-1, draw.update(bow, false, false, 32), 0);
        draw.update(bow, true, false, 40);
        assertEquals(5F / 12, draw.update(bow, false, false, 50), 1e-6);
    }

    @Test
    public void tapFocusLossAndChangedBowDoNotShoot() {
        var bow = new ItemStack(new ItemBow());
        var draw = new PossessionBow.Draw();
        draw.update(bow, true, false, 1);
        assertEquals(-1, draw.update(bow, false, false, 2), 0);
        draw.update(bow, true, false, 10);
        assertEquals(-1, draw.update(bow, false, true, 40), 0);
        draw.update(bow, true, false, 50);
        assertEquals(-1, draw.update(new ItemStack(new ItemBow()), false, false, 80), 0);
    }
}
