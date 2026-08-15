package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Collection;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionFrost;
import org.junit.Test;

import com.google.common.collect.Multimap;

public class ItemFrostAxeTest {

    @Test
    public void usesResolvedLifetimeAndPotencyScaledEightDamage() {
        ItemFrostAxe axe = new ItemFrostAxe();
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
    public void appliesConfiguredFrostToNonImmuneTargets() throws Exception {
        int frostId = firstAvailablePotionId();
        PotionFrost previous = ModPotions.frost;
        try {
            java.lang.reflect.Constructor<PotionFrost> constructor = PotionFrost.class
                .getDeclaredConstructor(int.class, double.class);
            constructor.setAccessible(true);
            ModPotions.frost = constructor.newInstance(frostId, 0.5);
            EntityZombie target = new RecordingZombie();

            assertTrue(ItemFrostAxe.applyFrost(target, 160, 1));
            PotionEffect frost = target.getActivePotionEffect(ModPotions.frost);
            assertNotNull(frost);
            assertEquals(160, frost.getDuration());
            assertEquals(1, frost.getAmplifier());
            assertFalse(ItemFrostAxe.applyFrost(new EntitySnowman(null), 160, 1));
            assertFalse(ItemFrostAxe.applyFrost(target, 0, 1));
        } finally {
            ModPotions.frost = previous;
            Potion.potionTypes[frostId] = null;
        }
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemFrostAxe axe = new ItemFrostAxe();
        ItemStack stack = new ItemStack(axe);

        assertEquals(0, axe.getItemEnchantability());
        assertFalse(axe.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(axe.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(axe.onDroppedByPlayer(stack, null));
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No free potion ID for test");
    }

    private static final class RecordingZombie extends EntityZombie {

        private RecordingZombie() {
            super(null);
        }

        @Override
        protected void onNewPotionEffect(PotionEffect effect) {}
    }
}
