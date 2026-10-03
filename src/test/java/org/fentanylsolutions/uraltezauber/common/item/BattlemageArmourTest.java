package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import java.util.EnumMap;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.spell.SpellType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.property.SpellProperties;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class BattlemageArmourTest {

    @Test
    public void allVariantsHaveAssetsAndPlatingPreservesManaNbtAndImbuement() {
        int[] protection = { 3, 8, 6, 3 };
        String[] parts = { "helmet", "chestplate", "leggings", "boots" };
        for (SpellElement element : SpellElement.values()) for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour item = ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, slot, element);
            ItemStack stack = new ItemStack(item);
            String suffix = element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName();
            assertEquals("item.uraltezauber.battlemage_" + parts[slot] + suffix, item.getUnlocalizedName());
            assertEquals(protection[slot], item.protection(stack));
            assertEquals(15, item.getItemEnchantability());
            assertNotNull(
                getClass()
                    .getResource("/assets/uraltezauber/textures/items/battlemage_" + parts[slot] + suffix + ".png"));
            String texture = "textures/armor/battlemage_armor" + suffix + (slot == 2 ? "_legs" : "") + ".png";
            assertEquals("uraltezauber:" + texture, item.getArmorTexture(stack, null, slot, null));
            assertNotNull(getClass().getResource("/assets/uraltezauber/" + texture));
            ItemWizardArmour regular = ModItems.getWizardArmour(slot, element);
            ItemStack source = new ItemStack(regular);
            assertEquals(regular.getMana(source), item.getMana(stack));
            regular.setMana(source, 37);
            source.setStackDisplayName("Old armour");
            source.getTagCompound()
                .setInteger("AddonData", 42);
            ItemStack plating = new ItemStack(ModItems.CRYSTAL_SILVER_PLATING, 2);
            ItemStack output = ArmourUpgrades.apply(source, plating);
            assertSame(item, output.getItem());
            assertEquals(37, item.getMana(output));
            assertEquals(1, plating.stackSize);
            assertEquals(source.getTagCompound(), output.getTagCompound());
            assertNotSame(source.getTagCompound(), output.getTagCompound());
            assertNull(ArmourUpgrades.apply(output, plating));
            assertEquals(1, plating.stackSize);
            if (element != SpellElement.MAGIC) {
                SpellElement[] dust = { element, element, element, element };
                ItemWizardArmour neutral = ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, slot, null);
                assertSame(
                    item,
                    ImbuementRecipes.preview(new ItemStack(neutral), dust)
                        .getItem());
            }
            item.setMana(stack, 0);
            assertEquals(0, item.protection(stack));
        }
        assertSame(ModItems.CRYSTAL_SILVER_PLATING, WizardArmourClass.BATTLEMAGE.upgradeItem());
        assertNotNull(getClass().getResource("/assets/uraltezauber/textures/items/crystal_silver_plating.png"));
    }

    @Test
    public void cooldownIsUniversalChargedAndSnapshottedWithIndependentModifiers() {
        double oldCost = GameplayConfig.battlemageArmourCostReduction;
        double oldCooldown = GameplayConfig.battlemageArmourCooldownReduction;
        try {
            GameplayConfig.battlemageArmourCostReduction = .05;
            GameplayConfig.battlemageArmourCooldownReduction = .05;
            var caster = new EntityZombie(new SpellTestWorld());
            for (int slot = 0; slot < 4; slot++) caster.setCurrentItemOrArmor(
                4 - slot,
                new ItemStack(ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, slot, SpellElement.FIRE)));
            for (SpellElement element : SpellElement.values()) {
                SpellModifiers modifiers = WizardArmourEventHandler.modifiersFor(caster, element);
                assertEquals(.8, modifiers.get(BuiltInSpellModifiers.COOLDOWN), 1e-9);
                assertEquals(
                    element == SpellElement.FIRE ? .8 : 1,
                    modifiers.get(BuiltInSpellModifiers.MANA_COST),
                    1e-9);
            }
            var available = new EnumMap<SpellAvailability, Boolean>(SpellAvailability.class);
            for (SpellAvailability source : SpellAvailability.values()) available.put(source, true);
            var id = new ResourceLocation("uraltezauber", "battlemage_test");
            var definition = new SpellDefinition(
                id,
                id,
                available,
                SpellTier.NOVICE,
                SpellElement.FIRE,
                SpellType.UTILITY,
                100,
                20,
                100,
                SpellProperties.empty());
            var external = SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.COOLDOWN, .5)
                .build();
            var cast = new SpellCastEvent.Pre(SpellCastSource.WAND, definition, caster, external);
            WizardArmourEventHandler.INSTANCE.onSpellPre(cast);
            var snapshot = cast.getProfile();
            assertEquals(40, snapshot.getCooldownTicks());
            assertEquals(80, snapshot.getManaCost());
            assertEquals(20, snapshot.getChargeUpTicks());
            assertEquals(
                1,
                snapshot.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY),
                0);
            ItemStack helmet = caster.getEquipmentInSlot(4);
            ((ItemWizardArmour) helmet.getItem()).setMana(helmet, 0);
            assertEquals(.85, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
            caster.setCurrentItemOrArmor(3, new ItemStack(ModItems.getWizardArmour(WizardArmourClass.SAGE, 1, null)));
            caster.setCurrentItemOrArmor(
                2,
                new ItemStack(ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, 2, null)));
            assertEquals(.9, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
            caster.setCurrentItemOrArmor(
                1,
                caster.getEquipmentInSlot(2)
                    .copy()); // Wrong slot.
            assertEquals(.95, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
            GameplayConfig.battlemageArmourCooldownReduction = .1;
            assertEquals(.9, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
            var tick = new SpellCastEvent.Tick(SpellCastSource.WAND, definition, caster, snapshot.getModifiers(), 3);
            assertEquals(
                40,
                tick.getProfile()
                    .getCooldownTicks());
            var next = new SpellCastEvent.Pre(SpellCastSource.WAND, definition, caster, external);
            WizardArmourEventHandler.INSTANCE.onSpellPre(next);
            assertEquals(
                45,
                next.getProfile()
                    .getCooldownTicks());
        } finally {
            GameplayConfig.battlemageArmourCostReduction = oldCost;
            GameplayConfig.battlemageArmourCooldownReduction = oldCooldown;
        }
    }
}
