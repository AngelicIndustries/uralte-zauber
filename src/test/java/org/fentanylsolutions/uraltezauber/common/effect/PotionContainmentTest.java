package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PotionContainmentTest {

    @Test
    public void originalStrengthCurveCannotInvertBoundaryAtHighPotency() {
        assertEquals(15, PotionContainment.radius(0), 0);
        assertEquals(7, PotionContainment.radius(2), 0);
        assertEquals(1, PotionContainment.radius(Integer.MAX_VALUE), 0);
        assertEquals(0, PotionContainment.correction(-.5, .5, 0, 7), 0);
        assertEquals(-1, PotionContainment.correction(6.5, 7.5, 0, 7), 0);
        assertEquals(1, PotionContainment.correction(-7.5, -6.5, 0, 7), 0);
    }

    @Test
    public void freshAndPersistedEntitiesKeepTheSameFixedAnchor() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        try {
            var potion = new PotionContainment(id);
            var mob = new EntityPig(new SpellTestWorld());
            mob.setPosition(5.2, 64, 2.3);
            mob.addPotionEffect(new PotionEffect(id, 400, 2));
            var center = PotionContainment.anchor(mob);
            assertNotNull(center);
            mob.setPosition(20, 64, 2.3);
            var tag = new NBTTagCompound();
            mob.writeToNBT(tag);
            var loaded = new EntityPig(mob.worldObj);
            loaded.readFromNBT(tag);
            assertEquals(center.xCoord, PotionContainment.anchor(loaded).xCoord, 0);
            potion.performEffect(loaded, 2);
            assertEquals(-.15, loaded.motionX, 1e-10);
            loaded.removePotionEffect(id);
            assertNull(PotionContainment.anchor(loaded));
        } finally {
            Potion.potionTypes[id] = null;
        }
    }
}
