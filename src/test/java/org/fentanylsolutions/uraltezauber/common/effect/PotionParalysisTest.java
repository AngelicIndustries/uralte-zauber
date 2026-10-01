package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PotionParalysisTest {

    @Test
    public void freshAndLoadedEffectsRestoreMovementWithoutChangingMomentumOrPose() {
        int id = freeSlot();
        var old = ModPotions.paralysis;
        try {
            ModPotions.paralysis = new PotionParalysis(id);
            var mob = new EntityPig(new SpellTestWorld());
            double speed = mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue();
            mob.addPotionEffect(new PotionEffect(id, 100, 0));
            assertTrue(PotionParalysis.active(mob));
            assertEquals(
                0,
                mob.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                0);
            mob.moveForward = 1;
            mob.moveStrafing = 1;
            mob.motionY = -.2;
            mob.rotationYaw = 65;
            ModPotions.paralysis.performEffect(mob, 0);
            assertEquals(0, mob.moveForward, 0);
            assertEquals(0, mob.moveStrafing, 0);
            assertEquals(-.2, mob.motionY, 0);
            assertEquals(65, mob.rotationYaw, 0);
            var tag = new NBTTagCompound();
            mob.writeToNBT(tag);
            var loaded = new EntityPig(mob.worldObj);
            loaded.readFromNBT(tag);
            assertTrue(PotionParalysis.active(loaded));
            assertEquals(
                100,
                loaded.getActivePotionEffect(ModPotions.paralysis)
                    .getDuration());
            loaded.removePotionEffect(id);
            assertFalse(PotionParalysis.active(loaded));
            assertEquals(
                speed,
                loaded.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue(),
                1e-9);
        } finally {
            ModPotions.paralysis = old;
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void onlyPositiveCriticalDamageBreaksParalysis() throws Exception {
        int id = freeSlot();
        var old = ModPotions.paralysis;
        var field = SpellDataManager.class.getDeclaredField("current");
        field.setAccessible(true);
        Object oldData = field.get(null);
        try {
            ModPotions.paralysis = new PotionParalysis(id);
            field.set(
                null,
                new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
                    .load(new File("build/no-paralysis-overrides")));
            var mob = new EntityPig(new SpellTestWorld());
            mob.addPotionEffect(new PotionEffect(id, 100, 0));
            UtilityMagicEffectHandler.INSTANCE.onParalysisHurt(new LivingHurtEvent(mob, DamageSource.generic, 5));
            assertTrue(PotionParalysis.active(mob));
            UtilityMagicEffectHandler.INSTANCE.onParalysisHurt(new LivingHurtEvent(mob, DamageSource.generic, 0));
            assertTrue(PotionParalysis.active(mob));
            UtilityMagicEffectHandler.INSTANCE.onParalysisHurt(new LivingHurtEvent(mob, DamageSource.generic, 6));
            assertFalse(PotionParalysis.active(mob));
        } finally {
            field.set(null, oldData);
            ModPotions.paralysis = old;
            Potion.potionTypes[id] = null;
        }
    }

    private static int freeSlot() {
        for (int id = 24; id < Potion.potionTypes.length; id++) if (Potion.potionTypes[id] == null) return id;
        throw new AssertionError("No potion slot");
    }
}
