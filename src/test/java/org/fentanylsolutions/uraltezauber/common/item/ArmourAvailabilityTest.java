package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.uraltezauber.api.mana.ManaRecharging;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;
import org.fentanylsolutions.uraltezauber.common.recipe.WizardArmourRecipe;
import org.fentanylsolutions.uraltezauber.config.ArmourConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ArmourAvailabilityTest {

    private final Map<Field, Boolean> saved = new LinkedHashMap<>();

    @Before
    public void enableAll() throws Exception {
        for (Field field : ArmourConfig.class.getFields()) if (field.getType() == boolean.class) {
            saved.put(field, field.getBoolean(null));
            field.setBoolean(null, true);
        }
    }

    @After
    public void restore() throws Exception {
        for (Map.Entry<Field, Boolean> entry : saved.entrySet()) entry.getKey()
            .setBoolean(null, entry.getValue());
    }

    @Test
    public void allClassAndSetSwitchesAreIndependentAndCreativeListingsFollowThem() throws Exception {
        Properties names = new Properties();
        try (var stream = getClass().getResourceAsStream("/assets/uraltezauber/lang/en_US.lang")) {
            names.load(stream);
        }
        assertEquals(36, saved.size());
        // GTNHLib looks a field's name up in lower case
        for (Field field : saved.keySet()) assertNotNull(
            names.getProperty(
                "uraltezauber.config.armour." + field.getName()
                    .toLowerCase(java.util.Locale.ROOT)));
        for (WizardArmourClass type : WizardArmourClass.values()) {
            Field master = ArmourConfig.class.getField(type.getId() + "Enabled");
            master.setBoolean(null, false);
            for (WizardArmourClass other : WizardArmourClass.values())
                for (SpellElement element : SpellElement.values())
                    assertEquals(other != type, other.isEnabled(element));
            master.setBoolean(null, true);
            for (SpellElement element : SpellElement.values()) {
                String label = element == SpellElement.MAGIC ? "neutral" : element.getSerializedName();
                Field toggle = ArmourConfig.class
                    .getField(type.getId() + Character.toUpperCase(label.charAt(0)) + label.substring(1));
                toggle.setBoolean(null, false);
                for (WizardArmourClass other : WizardArmourClass.values())
                    for (SpellElement candidate : SpellElement.values()) {
                        boolean expected = other != type || candidate != element;
                        assertEquals(expected, other.isEnabled(candidate));
                        for (int slot = 0; slot < 4; slot++) {
                            ItemWizardArmour item = ModItems.getWizardArmour(other, slot, candidate);
                            var visible = new ArrayList<ItemStack>();
                            item.getSubItems(item, CreativeTabs.tabCombat, visible);
                            assertEquals(expected ? 1 : 0, visible.size());
                        }
                    }
                assertEquals(type.isEnabled(SpellElement.MAGIC), type.isEnabled(null));
                toggle.setBoolean(null, true);
            }
        }
    }

    @Test
    public void disabledOutputsCannotBeAcquiredButExistingEquipmentAndRechargeKeepWorking() {
        var world = new SpellTestWorld();
        var grid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int slot : new int[] { 0, 1, 2, 3, 5 })
            grid.setInventorySlotContents(slot, new ItemStack(ModItems.MAGIC_SILK));
        var recipe = new WizardArmourRecipe(ModItems.WIZARD_HAT, "SSS", "S S", 'S', ModItems.MAGIC_SILK);
        assertNotNull(recipe.getCraftingResult(grid));
        ArmourConfig.wizardNeutral = false;
        // Exercise our early gate without booting Forge's OreDictionary/LaunchClassLoader in JUnit.
        assertFalse(recipe.matches(grid, world));
        assertNull(recipe.getCraftingResult(grid));
        assertNotNull(recipe.getRecipeOutput()); // Integration metadata remains stable.
        assertEquals(1, grid.getStackInSlot(0).stackSize);
        ArmourConfig.wizardNeutral = true;
        assertNotNull(recipe.getCraftingResult(grid));
        var source = new ItemStack(ModItems.WIZARD_HAT);
        source.setStackDisplayName("Old hat");
        source.addEnchantment(net.minecraft.enchantment.Enchantment.protection, 2);
        ModItems.WIZARD_HAT.setMana(source, 37);
        var unchanged = source.copy();
        var weave = new ItemStack(ModItems.ETHEREAL_CRYSTALWEAVE, 2);
        ArmourConfig.warlockEnabled = false;
        assertNull(ArmourUpgrades.apply(source, weave));
        assertEquals(2, weave.stackSize);
        assertTrue(ItemStack.areItemStacksEqual(unchanged, source));
        ArmourConfig.warlockEnabled = true;
        ArmourConfig.wizardEnabled = false; // Existing input may become an enabled output.
        var output = ArmourUpgrades.apply(source, weave);
        assertNotNull(output);
        assertEquals(1, weave.stackSize);
        var hood = (ItemWizardArmour) output.getItem();
        assertEquals(37, hood.getMana(output));
        SpellElement[] fire = { SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE };
        ArmourConfig.warlockFire = false;
        assertNull(ImbuementRecipes.preview(output, fire));
        assertNull(ImbuementRecipes.resolve(output, fire, world, null, false));
        assertEquals(37, hood.getMana(output));
        ArmourConfig.warlockFire = true;
        ArmourConfig.warlockNeutral = false;
        assertNotNull(ImbuementRecipes.preview(output, fire));
        ArmourConfig.warlockEnabled = false;
        var wearer = new EntityZombie(world);
        for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour item = ModItems.getWizardArmour(WizardArmourClass.WARLOCK, slot, SpellElement.FIRE);
            ItemStack piece = new ItemStack(item);
            assertEquals(WizardArmourClass.WARLOCK.protection(slot), item.protection(piece));
            wearer.setCurrentItemOrArmor(4 - slot, piece);
        }
        assertEquals(
            Math.max(0, 1 - 4 * GameplayConfig.warlockArmourCostReduction),
            WizardArmourEventHandler.manaCostMultiplier(wearer, SpellElement.FIRE),
            1e-9);
        assertEquals(
            Math.max(0, 1 - 4 * GameplayConfig.warlockArmourCooldownReduction),
            WizardArmourEventHandler.cooldownMultiplier(wearer),
            1e-9);
        var speed = wearer.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        double baseSpeed = speed.getAttributeValue();
        WizardArmourEventHandler.INSTANCE.onLivingUpdate(new LivingEvent.LivingUpdateEvent(wearer));
        assertEquals(baseSpeed * (1 + GameplayConfig.warlockArmourSetSpeedBoost), speed.getAttributeValue(), 1e-9);
        ManaRecharging.recharge(output, new ItemStack(ModItems.MAGIC_CRYSTAL, 64));
        assertEquals(hood.getManaCapacity(output), hood.getMana(output));
        assertEquals(unchanged.getTagCompound(), output.getTagCompound());
    }

    @Test
    public void invisibilityIgnoresEveryWizardClassButKeepsOrdinaryArmourAndOtherContributions() {
        for (WizardArmourClass type : WizardArmourClass.values()) for (SpellElement element : SpellElement.values()) {
            ItemStack[] equipment = new ItemStack[4];
            for (int slot = 0; slot < 4; slot++) {
                ItemWizardArmour item = ModItems.getWizardArmour(type, slot, element);
                equipment[slot] = new ItemStack(item);
                item.setMana(equipment[slot], 0); // Visibility is independent of charge.
            }
            assertEquals(0, WizardArmourEventHandler.withoutWizardArmourVisibility(1, equipment), 0);
            equipment[0] = new ItemStack(Items.iron_boots);
            equipment[1] = new ItemStack(Items.diamond_leggings);
            assertEquals(.5, WizardArmourEventHandler.withoutWizardArmourVisibility(1, equipment), 0);
            equipment[2] = null;
            assertEquals(.5, WizardArmourEventHandler.withoutWizardArmourVisibility(.75F, equipment), 0);
            assertEquals(.6, WizardArmourEventHandler.withoutWizardArmourVisibility(.85F, equipment), 1e-6);
            assertEquals(0, WizardArmourEventHandler.withoutWizardArmourVisibility(.1F, equipment), 0);
        }
        ArmourConfig.wizardEnabled = false;
        assertEquals(
            0,
            WizardArmourEventHandler.withoutWizardArmourVisibility(
                .25F,
                new ItemStack[] { new ItemStack(ModItems.WIZARD_HAT), null, null, null }),
            0);
        assertEquals(
            .25,
            WizardArmourEventHandler.withoutWizardArmourVisibility(
                .25F,
                new ItemStack[] { new ItemStack(Items.iron_helmet), null, null, null }),
            0);
    }
}
