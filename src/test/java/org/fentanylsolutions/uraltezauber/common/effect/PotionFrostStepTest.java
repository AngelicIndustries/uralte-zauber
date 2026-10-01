package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PotionFrostStepTest {

    @Test
    public void freshAndPersistedNonPlayerEffectsUseSynchronizedLifecycle() {
        int id = 24;
        while (id < Potion.potionTypes.length && Potion.potionTypes[id] != null) id++;
        assertTrue(id < Potion.potionTypes.length);
        try {
            var potion = new PotionFrostStep(id);
            var mob = new EntityPig(new SpellTestWorld());
            mob.addPotionEffect(new PotionEffect(id, 600, 2));
            assertTrue(potion instanceof PotionSynchronizedMagic);
            assertEquals(
                600,
                mob.getActivePotionEffect(potion)
                    .getDuration());
            var data = new NBTTagCompound();
            mob.writeToNBT(data);
            var loaded = new EntityPig(mob.worldObj);
            loaded.readFromNBT(data);
            assertEquals(
                2,
                loaded.getActivePotionEffect(potion)
                    .getAmplifier());
            assertTrue(potion.isReady(10, 2));
            mob.removePotionEffect(id);
            assertFalse(mob.isPotionActive(id));
        } finally {
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void radiusMatchesFrostWalkerAndIsBounded() {
        assertEquals(2, PotionFrostStep.radius(0));
        assertEquals(5, PotionFrostStep.radius(3));
        assertEquals(16, PotionFrostStep.radius(Integer.MAX_VALUE));
    }
}
