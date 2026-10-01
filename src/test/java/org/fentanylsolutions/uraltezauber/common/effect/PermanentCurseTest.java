package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import org.fentanylsolutions.uraltezauber.common.spell.behavior.RemoveCurseBehavior;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PermanentCurseTest {

    @Test
    public void freshAndLoadedCurseClampsHealthAndRemovesCleanly() {
        int id = slot();
        try {
            var potion = new PotionPermanentCurse(id, false);
            var mob = new EntityPig(new SpellTestWorld());
            float health = mob.getMaxHealth();
            mob.addPotionEffect(PotionPermanentCurse.effect(potion, 0));
            assertEquals(health * .8, mob.getMaxHealth(), 1e-6);
            assertEquals(mob.getMaxHealth(), mob.getHealth(), 0);
            assertTrue(
                mob.getActivePotionEffect(potion)
                    .getCurativeItems()
                    .isEmpty());
            var nbt = new NBTTagCompound();
            mob.writeToNBT(nbt);
            var loaded = new EntityPig(mob.worldObj);
            loaded.readFromNBT(nbt);
            UtilityMagicEffectHandler.INSTANCE.onJoin(new EntityJoinWorldEvent(loaded, mob.worldObj));
            assertEquals(
                Integer.MAX_VALUE,
                loaded.getActivePotionEffect(potion)
                    .getDuration());
            assertTrue(
                loaded.getActivePotionEffect(potion)
                    .getCurativeItems()
                    .isEmpty());
            assertEquals(health * .8, loaded.getMaxHealth(), 1e-6);
            assertTrue(RemoveCurseBehavior.remove(loaded));
            assertEquals(health, loaded.getMaxHealth(), 1e-6);
            assertFalse(RemoveCurseBehavior.remove(loaded));
        } finally {
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void removalPreservesOrdinaryPotions() {
        int id = slot();
        try {
            var potion = new PotionPermanentCurse(id, true);
            var mob = new EntityPig(new SpellTestWorld());
            mob.addPotionEffect(PotionPermanentCurse.effect(potion, 0));
            mob.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 80, 1));
            assertTrue(RemoveCurseBehavior.remove(mob));
            assertTrue(mob.isPotionActive(Potion.moveSpeed));
            assertEquals(10, mob.getMaxHealth(), 0);
        } finally {
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void HighAmplifiersCannotCreateNegativeHealth() {
        int id = slot();
        try {
            var potion = new PotionPermanentCurse(id, false);
            var mob = new EntityPig(new SpellTestWorld());
            mob.addPotionEffect(PotionPermanentCurse.effect(potion, 255));
            assertTrue(mob.getMaxHealth() > 0);
            assertTrue(mob.isEntityAlive());
        } finally {
            Potion.potionTypes[id] = null;
        }
    }

    private static int slot() {
        for (int i = 24; i < Potion.potionTypes.length; i++) if (Potion.potionTypes[i] == null) return i;
        throw new AssertionError();
    }
}
