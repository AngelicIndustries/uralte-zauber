package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class SageArmourTest {

    @Test
    public void allSageVariantsHaveAssetsProtectionEnchantabilityAndChargeGating() {
        String[] parts = { "hat", "robe", "leggings", "boots" };
        int[] protection = { 3, 6, 5, 2 };
        for (SpellElement element : SpellElement.values()) for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour item = ModItems.getWizardArmour(WizardArmourClass.SAGE, slot, element);
            ItemStack stack = new ItemStack(item);
            String suffix = element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName();
            assertEquals("item.uraltezauber.sage_" + parts[slot] + suffix, item.getUnlocalizedName());
            assertSame(WizardArmourClass.SAGE, item.getArmourClass());
            assertEquals(protection[slot], item.protection(stack));
            assertEquals(25, item.getItemEnchantability());
            ItemWizardArmour regular = ModItems.getWizardArmour(slot, element);
            assertEquals(regular.getManaCapacity(new ItemStack(regular)), item.getMana(stack));
            assertNotNull(
                getClass().getResource("/assets/uraltezauber/textures/items/sage_" + parts[slot] + suffix + ".png"));
            String texture = "textures/armor/sage_armor" + suffix + (slot == 2 ? "_legs" : "") + ".png";
            assertEquals("uraltezauber:" + texture, item.getArmorTexture(stack, null, slot, null));
            assertNotNull(getClass().getResource("/assets/uraltezauber/" + texture));
            item.setMana(stack, 0);
            assertEquals(0, item.protection(stack));
            item.setDamage(stack, 0);
            assertEquals(0, item.getMana(stack));
            assertEquals(1, stack.stackSize);
        }
        assertNotNull(getClass().getResource("/assets/uraltezauber/textures/items/resplendent_thread.png"));
    }

    @Test
    public void upgradePreservesIndependentNbtAndManaAndCommutesWithImbuement() {
        ItemStack source = new ItemStack(ModItems.WIZARD_HAT);
        ModItems.WIZARD_HAT.setMana(source, 37);
        source.setStackDisplayName("My old enchanted hat");
        NBTTagCompound enchantment = new NBTTagCompound();
        enchantment.setShort("id", (short) 0);
        enchantment.setShort("lvl", (short) 3);
        var enchantments = new net.minecraft.nbt.NBTTagList();
        enchantments.appendTag(enchantment);
        source.getTagCompound()
            .setTag("ench", enchantments);
        source.getTagCompound()
            .setInteger("AddonData", 42);
        ItemStack thread = new ItemStack(ModItems.RESPLENDENT_THREAD, 2);
        ItemStack preview = ArmourUpgrades.preview(source, thread);
        assertNotNull(preview);
        assertEquals(2, thread.stackSize);
        ItemStack output = ArmourUpgrades.apply(source, thread);
        assertSame(ModItems.getWizardArmour(WizardArmourClass.SAGE, 0, null), output.getItem());
        assertEquals(37, ((ItemWizardArmour) output.getItem()).getMana(output));
        assertEquals(source.getTagCompound(), output.getTagCompound());
        assertNotSame(source.getTagCompound(), output.getTagCompound());
        assertEquals(1, thread.stackSize);
        assertSame(ModItems.WIZARD_HAT, source.getItem());
        assertNull(ArmourUpgrades.apply(output, thread));
        assertEquals(1, thread.stackSize);
        assertNull(ArmourUpgrades.apply(new ItemStack(ModItems.NOVICE_WAND), thread));
        assertNull(ArmourUpgrades.preview(source, new ItemStack(ModItems.STORAGE_UPGRADE)));
        SpellElement[] fire = { SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE };
        ItemStack firstUpgrade = ImbuementRecipes.preview(output, fire);
        ItemStack firstImbue = ArmourUpgrades.preview(ImbuementRecipes.preview(source, fire), thread);
        assertTrue(ItemStack.areItemStacksEqual(firstUpgrade, firstImbue));
        assertSame(ModItems.getWizardArmour(WizardArmourClass.SAGE, 0, SpellElement.FIRE), firstUpgrade.getItem());
        var workbench = new TileEntityArcaneWorkbench();
        assertTrue(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.UPGRADE_SLOT, thread));
        assertTrue(workbench.isItemValidForSlot(TileEntityArcaneWorkbench.CENTER_SLOT, output));
        workbench.setInventorySlotContents(TileEntityArcaneWorkbench.CENTER_SLOT, source);
        workbench.setInventorySlotContents(TileEntityArcaneWorkbench.UPGRADE_SLOT, thread);
        workbench.applyWorkbenchItem(null);
        assertSame(source, workbench.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT));
        assertEquals(1, thread.stackSize);
    }

    @Test
    public void discountsRequireChargedCorrectSlotsAndFullSetRequiresOneElementAndClass() {
        double oldSage = GameplayConfig.sageArmourCostReduction;
        double oldSet = GameplayConfig.sageArmourSetCostReduction;
        double oldWizard = GameplayConfig.wizardArmourCostReduction;
        try {
            GameplayConfig.sageArmourCostReduction = .2;
            GameplayConfig.sageArmourSetCostReduction = .2;
            GameplayConfig.wizardArmourCostReduction = .1;
            EntityZombie caster = new EntityZombie(new SpellTestWorld());
            equipSet(caster, SpellElement.FIRE);
            assertEquals(.2, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
            assertEquals(.8, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.ICE), 1e-9);
            assertEquals(.8, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.MAGIC), 1e-9);
            caster.setCurrentItemOrArmor(1, new ItemStack(ModItems.getWizardArmour(3, SpellElement.FIRE)));
            assertEquals(.3, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
            assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.ICE), 0);
            caster.setCurrentItemOrArmor(
                1,
                new ItemStack(ModItems.getWizardArmour(WizardArmourClass.SAGE, 3, SpellElement.ICE)));
            assertEquals(.4, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
            assertEquals(.8, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.ICE), 1e-9);
            assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.MAGIC), 0);
            equipSet(caster, SpellElement.FIRE);
            ItemStack hat = caster.getEquipmentInSlot(4);
            ((ItemWizardArmour) hat.getItem()).setMana(hat, 0);
            assertEquals(.4, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
            assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.MAGIC), 0);
            caster.setCurrentItemOrArmor(
                4,
                caster.getEquipmentInSlot(1)
                    .copy()); // Boots in the head slot.
            assertFalse(WizardArmourEventHandler.hasChargedSet(caster, WizardArmourClass.SAGE));
            equipSet(caster, null);
            for (SpellElement element : SpellElement.values())
                assertEquals(.8, WizardArmourEventHandler.manaCostMultiplier(caster, element), 1e-9);
            GameplayConfig.sageArmourCostReduction = .1;
            GameplayConfig.sageArmourSetCostReduction = .35;
            equipSet(caster, SpellElement.FIRE);
            assertEquals(.6, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
            assertEquals(.65, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.MAGIC), 1e-9);
        } finally {
            GameplayConfig.sageArmourCostReduction = oldSage;
            GameplayConfig.sageArmourSetCostReduction = oldSet;
            GameplayConfig.wizardArmourCostReduction = oldWizard;
        }
    }

    private static void equipSet(EntityZombie entity, SpellElement element) {
        for (int slot = 0; slot < 4; slot++) entity.setCurrentItemOrArmor(
            4 - slot,
            new ItemStack(ModItems.getWizardArmour(WizardArmourClass.SAGE, slot, element)));
    }
}
