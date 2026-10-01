package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class PotionBulletLevitationTest {

    @Test
    public void velocitySmoothlyApproachesVanillaTarget() {
        assertEquals(.01, PotionBulletLevitation.nextVelocity(0, 0), 1e-10);
        assertEquals(-.15, PotionBulletLevitation.nextVelocity(-.2, 0), 1e-10);
        assertEquals(.1, PotionBulletLevitation.nextVelocity(.1, 1), 1e-10);
    }

    @Test
    public void freshAndLoadedEffectHaveIdenticalLiftAndExpireNormally() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        try {
            var potion = new PotionBulletLevitation(id);
            var mob = new EntityPig(new SpellTestWorld());
            mob.addPotionEffect(new PotionEffect(id, 200, 0));
            var tag = new NBTTagCompound();
            mob.writeToNBT(tag);
            var loaded = new EntityPig(mob.worldObj);
            loaded.readFromNBT(tag);
            for (var target : new EntityPig[] { mob, loaded }) {
                target.motionY = -.2;
                target.fallDistance = 5;
                potion.performEffect(target, 0);
                assertEquals(-.15, target.motionY, 1e-10);
                assertEquals(0, target.fallDistance, 0);
                target.removePotionEffect(id);
                assertFalse(target.isPotionActive(potion));
            }
        } finally {
            Potion.potionTypes[id] = null;
        }
    }
}
