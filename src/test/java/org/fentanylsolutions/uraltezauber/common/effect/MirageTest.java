package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class MirageTest {

    @Test
    public void freshAndPersistedIllusionsSuppressTargetingWithoutMovingBodies() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        var old = ModPotions.mirage;
        try {
            ModPotions.mirage = new PotionSynchronizedMagic(id, false, 0, "mirage");
            var world = new SpellTestWorld();
            var target = new EntityPig(world);
            target.setPosition(3, 64, 4);
            var observer = new EntityZombie(world);
            target.addPotionEffect(new PotionEffect(id, 400));
            assertTrue(UtilityMagicEffectHandler.hiddenFrom(observer, target));
            var tag = new NBTTagCompound();
            target.writeToNBT(tag);
            var loaded = new EntityPig(world);
            loaded.readFromNBT(tag);
            assertTrue(UtilityMagicEffectHandler.hiddenFrom(observer, loaded));
            assertEquals(3, loaded.posX, 0);
            assertEquals(64, loaded.posY, 0);
            assertEquals(4, loaded.posZ, 0);
            loaded.removePotionEffect(id);
            assertFalse(UtilityMagicEffectHandler.hiddenFrom(observer, loaded));
        } finally {
            ModPotions.mirage = old;
            Potion.potionTypes[id] = null;
        }
    }
}
