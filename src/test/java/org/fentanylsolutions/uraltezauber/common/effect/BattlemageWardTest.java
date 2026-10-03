package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourClass;
import org.fentanylsolutions.uraltezauber.common.item.WizardArmourEventHandler;
import org.fentanylsolutions.uraltezauber.config.ArmourConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class BattlemageWardTest {

    @Test
    public void setRefreshesSyncedWardWithoutChangingStrongerSpellsOrRemovingExistingEffects() {
        int id = freeSlot();
        var oldWard = ModPotions.ward;
        boolean oldEnabled = GameplayConfig.battlemageArmourWard;
        boolean oldAcquisition = ArmourConfig.battlemageEnabled;
        try {
            ArmourConfig.battlemageEnabled = false; // Acquisition gating must not weaken existing sets.
            ModPotions.ward = new PotionSynchronizedMagic(id, false, 0, "ward");
            GameplayConfig.battlemageArmourWard = true;
            var wearer = new EntityZombie(new SpellTestWorld());
            equip(wearer, null);
            update(wearer);
            assertEquals(
                219,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            assertEquals(
                0,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getAmplifier());
            wearer.getActivePotionEffect(ModPotions.ward)
                .onUpdate(wearer);
            wearer.ticksExisted = 1;
            update(wearer);
            assertEquals(
                218,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            wearer.ticksExisted = 20;
            update(wearer);
            assertEquals(
                219,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            wearer.removePotionEffect(id);
            wearer.addPotionEffect(new PotionEffect(id, 60, 1));
            update(wearer);
            assertEquals(
                60,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            assertEquals(
                1,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getAmplifier());
            wearer.removePotionEffect(id);
            wearer.addPotionEffect(new PotionEffect(id, 600, 0));
            update(wearer);
            assertEquals(
                600,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            wearer.removePotionEffect(id);
            ItemStack helmet = wearer.getEquipmentInSlot(4);
            ((ItemWizardArmour) helmet.getItem()).setMana(helmet, 0);
            update(wearer);
            assertFalse(wearer.isPotionActive(id));
            equip(wearer, SpellElement.FIRE);
            wearer.setCurrentItemOrArmor(
                1,
                new ItemStack(ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, 3, SpellElement.ICE)));
            update(wearer);
            assertFalse(wearer.isPotionActive(id));
            equip(wearer, SpellElement.FIRE);
            GameplayConfig.battlemageArmourWard = false;
            update(wearer);
            assertFalse(wearer.isPotionActive(id));
            GameplayConfig.battlemageArmourWard = true;
            update(wearer);
            assertTrue(wearer.isPotionActive(id));
            for (int slot = 1; slot <= 4; slot++) wearer.setCurrentItemOrArmor(slot, null);
            update(wearer);
            assertEquals(
                219,
                wearer.getActivePotionEffect(ModPotions.ward)
                    .getDuration());
            // Existing effects survive unequipping/reloading, then expire without continued refresh.
            var tag = new NBTTagCompound();
            wearer.writeToNBT(tag);
            var loaded = new EntityZombie(wearer.worldObj);
            loaded.readFromNBT(tag);
            update(loaded);
            PotionEffect persisted = loaded.getActivePotionEffect(ModPotions.ward);
            assertNotNull(persisted);
            assertEquals(219, persisted.getDuration());
            for (int tick = 0; tick < 218; tick++) assertTrue(persisted.onUpdate(loaded));
            assertFalse(persisted.onUpdate(loaded));
        } finally {
            ModPotions.ward = oldWard;
            Potion.potionTypes[id] = null;
            GameplayConfig.battlemageArmourWard = oldEnabled;
            ArmourConfig.battlemageEnabled = oldAcquisition;
        }
    }

    private static void equip(EntityZombie wearer, SpellElement element) {
        for (int slot = 0; slot < 4; slot++) wearer.setCurrentItemOrArmor(
            4 - slot,
            new ItemStack(ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, slot, element)));
    }

    private static void update(EntityZombie wearer) {
        WizardArmourEventHandler.INSTANCE.onLivingUpdate(new LivingEvent.LivingUpdateEvent(wearer));
    }

    private static int freeSlot() {
        for (int i = 24; i < Potion.potionTypes.length; i++) if (Potion.potionTypes[i] == null) return i;
        throw new AssertionError("No potion slots");
    }
}
