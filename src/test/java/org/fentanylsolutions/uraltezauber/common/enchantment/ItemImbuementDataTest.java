package org.fentanylsolutions.uraltezauber.common.enchantment;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.BeforeClass;
import org.junit.Test;

public class ItemImbuementDataTest {

    @BeforeClass
    public static void registerTestEnchantments() {
        if (ModEnchantments.magicSword == null) {
            ModEnchantments.magicSword = new EnchantmentMagicSword(250);
            ModEnchantments.magicBow = new EnchantmentMagicBow(251);
            ModEnchantments.flamingWeapon = new EnchantmentFlamingWeapon(252);
            ModEnchantments.freezingWeapon = new EnchantmentFreezingWeapon(253);
        }
    }

    @Test
    public void flamingWeaponCanCoexistWithMagicImbuement() {
        UUID owner = UUID.randomUUID();
        ItemStack stack = new ItemStack(new Item());
        ItemImbuementData.apply(stack, ImbuementType.MAGIC_SWORD, owner, 100, 2);
        ItemImbuementData.apply(stack, ImbuementType.FLAMING_WEAPON, owner, 80, 3);

        assertEquals(2, ItemImbuementData.getActiveLevel(stack, ImbuementType.MAGIC_SWORD, owner, 50));
        assertEquals(3, ItemImbuementData.getActiveLevel(stack, ImbuementType.FLAMING_WEAPON, owner, 50));
        assertTrue(ItemImbuementData.sanitize(stack, owner, 80));
        assertEquals(2, ItemImbuementData.getActiveLevel(stack, ImbuementType.MAGIC_SWORD, owner, 80));
        assertEquals(0, ItemImbuementData.getActiveLevel(stack, ImbuementType.FLAMING_WEAPON, owner, 80));
    }

    @Test
    public void freezingWeaponCanCoexistWithFlamingWeapon() {
        UUID owner = UUID.randomUUID();
        ItemStack stack = new ItemStack(new Item());
        ItemImbuementData.apply(stack, ImbuementType.FLAMING_WEAPON, owner, 100, 2);
        ItemImbuementData.apply(stack, ImbuementType.FREEZING_WEAPON, owner, 80, 3);

        assertEquals(2, ItemImbuementData.getActiveLevel(stack, ImbuementType.FLAMING_WEAPON, owner, 50));
        assertEquals(3, ItemImbuementData.getActiveLevel(stack, ImbuementType.FREEZING_WEAPON, owner, 50));
        assertTrue(ItemImbuementData.sanitize(stack, owner, 80));
        assertEquals(2, ItemImbuementData.getActiveLevel(stack, ImbuementType.FLAMING_WEAPON, owner, 80));
        assertEquals(0, ItemImbuementData.getActiveLevel(stack, ImbuementType.FREEZING_WEAPON, owner, 80));
    }

    @Test
    public void imbuementIsOwnerBoundAndExpiresWithoutLeavingNbt() {
        UUID owner = UUID.randomUUID();
        ItemStack stack = new ItemStack(new Item());
        ItemImbuementData.apply(stack, ImbuementType.MAGIC_SWORD, owner, 100, 3);

        assertTrue(ItemImbuementData.isActive(stack, ImbuementType.MAGIC_SWORD, owner, 99));
        assertEquals(3, ItemImbuementData.getActiveLevel(stack, ImbuementType.MAGIC_SWORD, owner, 99));
        assertFalse(ItemImbuementData.isActive(stack, ImbuementType.MAGIC_SWORD, UUID.randomUUID(), 99));
        assertTrue(ItemImbuementData.sanitize(stack, owner, 100));
        assertNull(stack.getTagCompound());
    }

    @Test
    public void cleanupPreservesUnrelatedTagsAndEnchantments() {
        UUID owner = UUID.randomUUID();
        ItemStack stack = new ItemStack(new Item());
        NBTTagCompound root = new NBTTagCompound();
        root.setString("addon:data", "kept");
        stack.setTagCompound(root);
        stack.addEnchantment(Enchantment.unbreaking, 1);
        ItemImbuementData.apply(stack, ImbuementType.MAGIC_BOW, owner, 20, 2);

        assertTrue(ItemImbuementData.stripAll(stack));
        assertEquals(
            "kept",
            stack.getTagCompound()
                .getString("addon:data"));
        assertEquals(
            1,
            net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(Enchantment.unbreaking.effectId, stack));
        assertEquals(
            0,
            net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(ModEnchantments.magicBow.effectId, stack));
    }
}
