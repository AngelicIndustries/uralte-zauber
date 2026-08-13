package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Collection;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.junit.Test;

import com.google.common.collect.Multimap;

public class ItemFlamingAxeTest {

    @Test
    public void usesResolvedLifetimeAndPotencyScaledEightDamage() {
        ItemFlamingAxe axe = new ItemFlamingAxe();
        ItemStack stack = new ItemStack(axe);
        ConjuredItemData.initialize(stack, 100, 2400, 1.5);

        assertEquals(2400, axe.getMaxDamage(stack));
        Multimap<String, AttributeModifier> modifiers = axe.getAttributeModifiers(stack);
        Collection<AttributeModifier> attack = modifiers
            .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName());
        assertEquals(1, attack.size());
        AttributeModifier damage = attack.iterator()
            .next();
        assertNotNull(damage);
        assertEquals(12, damage.getAmount(), 0);
        assertEquals(0, damage.getOperation());
    }

    @Test
    public void ignitesNonImmuneTargetsForConfiguredDuration() {
        RecordingZombie target = new RecordingZombie();

        assertTrue(ItemFlamingAxe.ignite(target, 8));
        assertEquals(8, target.fireSeconds);
        assertFalse(ItemFlamingAxe.ignite(new EntityBlaze(null), 8));
        assertFalse(ItemFlamingAxe.ignite(target, 0));
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemFlamingAxe axe = new ItemFlamingAxe();
        ItemStack stack = new ItemStack(axe);

        assertEquals(0, axe.getItemEnchantability());
        assertFalse(axe.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(axe.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(axe.onDroppedByPlayer(stack, null));
    }

    private static final class RecordingZombie extends EntityZombie {

        private int fireSeconds;

        private RecordingZombie() {
            super(null);
        }

        @Override
        public void setFire(int seconds) {
            fireSeconds = seconds;
        }
    }
}
