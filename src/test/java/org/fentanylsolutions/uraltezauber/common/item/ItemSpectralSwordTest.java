package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.util.Collection;
import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.junit.Test;

import com.google.common.collect.Multimap;

public class ItemSpectralSwordTest {

    private static final UUID POTENCY_MODIFIER = UUID.fromString("da067ea6-0b35-4140-8436-5476224de9dd");

    @Test
    public void usesResolvedLifetimeAndOfficialPotencyModifier() {
        ItemSpectralSword sword = new ItemSpectralSword();
        ItemStack stack = new ItemStack(sword);
        ConjuredItemData.initialize(stack, 100, 2400, 1.5);

        assertEquals(2400, sword.getMaxDamage(stack));
        Multimap<String, AttributeModifier> modifiers = sword.getAttributeModifiers(stack);
        Collection<AttributeModifier> attack = modifiers
            .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName());
        AttributeModifier potency = attack.stream()
            .filter(modifier -> POTENCY_MODIFIER.equals(modifier.getID()))
            .findFirst()
            .orElse(null);
        assertNotNull(potency);
        assertEquals(0.5, potency.getAmount(), 0);
        assertEquals(2, potency.getOperation());
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemSpectralSword sword = new ItemSpectralSword();
        ItemStack stack = new ItemStack(sword);

        assertEquals(0, sword.getItemEnchantability());
        assertFalse(sword.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(sword.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(sword.onDroppedByPlayer(stack, null));
    }
}
