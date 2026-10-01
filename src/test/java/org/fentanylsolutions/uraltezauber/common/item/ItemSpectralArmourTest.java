package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class ItemSpectralArmourTest {

    @Test
    public void ironProtectionAndDamageConsumeLifetimeInsteadOfCorruptingDisplay() {
        var armour = new ItemSpectralArmour(1, "chestplate");
        ItemStack stack = new ItemStack(armour);
        SpellTestWorld world = new SpellTestWorld();
        world.setTotalWorldTime(100);
        EntityZombie entity = new EntityZombie(world);
        armour.onUpdate(stack, world, entity, 0, false);
        assertEquals(6, armour.getArmorDisplay(null, stack, 2));
        assertEquals(
            0.24,
            armour.getProperties(entity, stack, DamageSource.causeMobDamage(entity), 10, 2).AbsorbRatio,
            0);
        assertEquals(0, armour.getProperties(entity, stack, DamageSource.outOfWorld, 10, 2).AbsorbRatio, 0);
        armour.damageArmor(entity, stack, DamageSource.generic, 4, 2);
        assertEquals(4, ConjuredItemData.getUsage(stack));
        assertEquals(0, stack.getItemDamage());
        assertTrue(ConjuredItemData.hasExpired(stack, 1896, 1800));
    }
}
