package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.ServersideAttributeMap;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.uraltezauber.api.mana.ManaRecharging;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class WarlockArmourTest {

    private double oldCost, oldCooldown, oldSpeed, oldBattlemageCooldown;

    @Before
    public void defaults() {
        oldCost = GameplayConfig.warlockArmourCostReduction;
        oldCooldown = GameplayConfig.warlockArmourCooldownReduction;
        oldSpeed = GameplayConfig.warlockArmourSetSpeedBoost;
        oldBattlemageCooldown = GameplayConfig.battlemageArmourCooldownReduction;
        GameplayConfig.warlockArmourCostReduction = .1;
        GameplayConfig.warlockArmourCooldownReduction = .1;
        GameplayConfig.warlockArmourSetSpeedBoost = .2;
        GameplayConfig.battlemageArmourCooldownReduction = .05;
    }

    @After
    public void restoreConfig() {
        GameplayConfig.warlockArmourCostReduction = oldCost;
        GameplayConfig.warlockArmourCooldownReduction = oldCooldown;
        GameplayConfig.warlockArmourSetSpeedBoost = oldSpeed;
        GameplayConfig.battlemageArmourCooldownReduction = oldBattlemageCooldown;
    }

    @Test
    public void allVariantsUpgradeWithoutFreeManaAndKeepDataThroughImbuementAndRecharging() {
        int[] protection = { 2, 5, 4, 2 };
        int[] capacity = { 220, 320, 300, 260 };
        String[] parts = { "hood", "robe", "leggings", "boots" };
        for (SpellElement element : SpellElement.values()) for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour item = ModItems.getWizardArmour(WizardArmourClass.WARLOCK, slot, element);
            ItemStack full = new ItemStack(item);
            assertEquals(capacity[slot], item.getMana(full));
            assertEquals(protection[slot], item.protection(full));
            assertEquals(15, item.getItemEnchantability());
            String suffix = element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName();
            assertEquals("item.uraltezauber.warlock_" + parts[slot] + suffix, item.getUnlocalizedName());
            assertNotNull(
                getClass().getResource("/assets/uraltezauber/textures/items/warlock_" + parts[slot] + suffix + ".png"));
            String texture = "textures/armor/warlock_armor" + suffix + (slot == 2 ? "_legs" : "") + ".png";
            assertEquals("uraltezauber:" + texture, item.getArmorTexture(full, null, slot, null));
            assertNotNull(getClass().getResource("/assets/uraltezauber/" + texture));
            ItemWizardArmour regular = ModItems.getWizardArmour(slot, element);
            ItemStack source = new ItemStack(regular);
            source.setStackDisplayName("My robes");
            source.addEnchantment(net.minecraft.enchantment.Enchantment.protection, 2);
            int mana = regular.getMana(source);
            ItemStack weave = new ItemStack(ModItems.ETHEREAL_CRYSTALWEAVE, 2);
            ItemStack upgraded = ArmourUpgrades.apply(source, weave);
            assertSame(item, upgraded.getItem());
            assertEquals(mana, item.getMana(upgraded)); // Larger reserve, not a free refill.
            assertTrue(mana < capacity[slot]);
            assertEquals(1, weave.stackSize);
            assertEquals(source.getTagCompound(), upgraded.getTagCompound());
            assertNotSame(source.getTagCompound(), upgraded.getTagCompound());
            assertNull(ArmourUpgrades.apply(upgraded, weave));
            assertEquals(1, weave.stackSize);
            if (element == SpellElement.MAGIC) {
                SpellElement[] dust = { SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE };
                assertTrue(
                    ItemStack.areItemStacksEqual(
                        ImbuementRecipes.preview(upgraded, dust),
                        ArmourUpgrades.preview(ImbuementRecipes.preview(source, dust), weave)));
            }
            ManaRecharging.recharge(upgraded, new ItemStack(ModItems.MAGIC_CRYSTAL, 64));
            assertEquals(capacity[slot], item.getMana(upgraded));
            assertEquals(source.getTagCompound(), upgraded.getTagCompound());
            item.setMana(upgraded, 0);
            item.setDamage(upgraded, 0);
            assertEquals(0, item.getMana(upgraded));
            assertEquals(0, item.protection(upgraded));
            assertEquals(1, upgraded.stackSize);
        }
        assertTrue(WizardArmourClass.WARLOCK.usesRobeModel());
        assertSame(ModItems.ETHEREAL_CRYSTALWEAVE, WizardArmourClass.WARLOCK.upgradeItem());
        assertNotNull(getClass().getResource("/assets/uraltezauber/textures/items/ethereal_crystalweave.png"));
    }

    @Test
    public void discountsUseChargedSlotsAndComposeWithOtherClassesAndIndependentModifiers() {
        var caster = new EntityZombie(new SpellTestWorld());
        equip(caster, SpellElement.FIRE);
        for (SpellElement element : SpellElement.values()) {
            var modifiers = WizardArmourEventHandler.modifiersFor(caster, element);
            assertEquals(.6, modifiers.get(BuiltInSpellModifiers.COOLDOWN), 1e-9);
            assertEquals(element == SpellElement.FIRE ? .6 : 1, modifiers.get(BuiltInSpellModifiers.MANA_COST), 1e-9);
        }
        var snapshot = WizardArmourEventHandler.modifiersFor(caster, SpellElement.FIRE);
        caster.setCurrentItemOrArmor(1, new ItemStack(ModItems.getWizardArmour(WizardArmourClass.BATTLEMAGE, 3, null)));
        assertEquals(.65, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
        assertEquals(.7, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
        ItemStack hood = caster.getEquipmentInSlot(4);
        ((ItemWizardArmour) hood.getItem()).setMana(hood, 0);
        caster.setCurrentItemOrArmor(
            3,
            caster.getEquipmentInSlot(2)
                .copy()); // Wrong slot.
        assertEquals(.85, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
        equip(caster, null);
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 0);
        assertEquals(.6, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
        GameplayConfig.warlockArmourCooldownReduction = .2;
        assertEquals(.2, WizardArmourEventHandler.cooldownMultiplier(caster), 1e-9);
        assertEquals(.6, snapshot.get(BuiltInSpellModifiers.COOLDOWN), 1e-9);
        assertEquals(
            .3,
            snapshot.combine(
                SpellModifiers.builder()
                    .multiply(BuiltInSpellModifiers.COOLDOWN, .5)
                    .build())
                .get(BuiltInSpellModifiers.COOLDOWN),
            1e-9);
    }

    @Test
    public void speedIsTransientSyncedWithoutTickChurnAndDoesNotDisturbOtherBonuses() {
        var wearer = new EntityZombie(new SpellTestWorld());
        var speed = wearer.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        wearer.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 1200, 1));
        double baseline = speed.getAttributeValue();
        equip(wearer, null);
        update(wearer);
        var bonus = speed.getModifier(WizardArmourEventHandler.WARLOCK_SPEED_ID);
        assertNotNull(bonus);
        assertFalse(bonus.isSaved());
        assertEquals(baseline * 1.2, speed.getAttributeValue(), 1e-9);
        var watched = ((ServersideAttributeMap) wearer.getAttributeMap()).getAttributeInstanceSet();
        assertTrue(watched.contains(speed));
        watched.clear();
        for (int tick = 0; tick < 40; tick++) update(wearer);
        assertSame(bonus, speed.getModifier(WizardArmourEventHandler.WARLOCK_SPEED_ID));
        assertTrue(watched.isEmpty());
        var saved = SharedMonsterAttributes.writeBaseAttributeMapToNBT(wearer.getAttributeMap());
        var loaded = new EntityZombie(wearer.worldObj);
        SharedMonsterAttributes.func_151475_a(loaded.getAttributeMap(), saved);
        assertNull(
            loaded.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getModifier(WizardArmourEventHandler.WARLOCK_SPEED_ID));
        equip(loaded, SpellElement.ICE);
        update(loaded);
        assertNotNull(
            loaded.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getModifier(WizardArmourEventHandler.WARLOCK_SPEED_ID));
        wearer.setCurrentItemOrArmor(1, null);
        update(wearer);
        assertEquals(baseline, speed.getAttributeValue(), 1e-9);
        assertTrue(wearer.isPotionActive(Potion.moveSpeed));
        equip(wearer, SpellElement.FIRE);
        update(wearer);
        assertEquals(baseline * 1.2, speed.getAttributeValue(), 1e-9);
        wearer.setCurrentItemOrArmor(
            1,
            new ItemStack(ModItems.getWizardArmour(WizardArmourClass.WARLOCK, 3, SpellElement.ICE)));
        update(wearer);
        assertEquals(baseline, speed.getAttributeValue(), 1e-9);
        equip(wearer, SpellElement.FIRE);
        ItemStack hood = wearer.getEquipmentInSlot(4);
        ((ItemWizardArmour) hood.getItem()).setMana(hood, 0);
        update(wearer);
        assertEquals(baseline, speed.getAttributeValue(), 1e-9);
        ((ItemWizardArmour) hood.getItem()).setMana(hood, 1);
        update(wearer);
        assertEquals(baseline * 1.2, speed.getAttributeValue(), 1e-9);
        GameplayConfig.warlockArmourSetSpeedBoost = .35;
        update(wearer);
        assertEquals(baseline * 1.35, speed.getAttributeValue(), 1e-9);
        GameplayConfig.warlockArmourSetSpeedBoost = 0;
        update(wearer);
        assertEquals(baseline, speed.getAttributeValue(), 1e-9);
        assertNull(speed.getModifier(WizardArmourEventHandler.WARLOCK_SPEED_ID));
    }

    private static void equip(EntityZombie wearer, SpellElement element) {
        for (int slot = 0; slot < 4; slot++) wearer.setCurrentItemOrArmor(
            4 - slot,
            new ItemStack(ModItems.getWizardArmour(WizardArmourClass.WARLOCK, slot, element)));
    }

    private static void update(EntityZombie wearer) {
        WizardArmourEventHandler.INSTANCE.onLivingUpdate(new LivingEvent.LivingUpdateEvent(wearer));
    }
}
