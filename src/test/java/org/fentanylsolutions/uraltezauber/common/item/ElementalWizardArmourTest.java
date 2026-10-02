package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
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
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ElementalWizardArmourTest {

    private double previousReduction;

    @Before
    public void setDefaultReduction() {
        previousReduction = GameplayConfig.wizardArmourCostReduction;
        GameplayConfig.wizardArmourCostReduction = 0.1;
    }

    @After
    public void restoreConfig() {
        GameplayConfig.wizardArmourCostReduction = previousReduction;
    }

    @Test
    public void allSevenSetsHaveMatchingTexturesAndKeepNeutralEquipmentStats() {
        String[] pieces = { "hat", "robe", "leggings", "boots" };
        for (SpellElement element : SpellElement.values()) {
            if (element == SpellElement.MAGIC) continue;
            for (int slot = 0; slot < 4; slot++) {
                ItemWizardArmour armour = ModItems.getWizardArmour(slot, element);
                ItemStack stack = new ItemStack(armour);
                ItemWizardArmour neutral = ModItems.getWizardArmour(slot, null);
                assertSame(element, armour.getElement());
                assertSame(neutral, ModItems.getWizardArmour(slot, SpellElement.MAGIC));
                assertNull(neutral.getElement());
                assertEquals(neutral.getManaCapacity(new ItemStack(neutral)), armour.getMana(stack));
                assertEquals(neutral.protection(new ItemStack(neutral)), armour.protection(stack));
                assertEquals(0, armour.getWorkbenchSpellSlotCount(stack));
                String suffix = element.getSerializedName();
                assertEquals("item.uraltezauber.wizard_" + pieces[slot] + "_" + suffix, armour.getUnlocalizedName());
                assertNotNull(
                    getClass().getResource(
                        "/assets/uraltezauber/textures/items/wizard_" + pieces[slot] + "_" + suffix + ".png"));
                String texture = "textures/armor/wizard_armor_" + suffix + (slot == 2 ? "_legs" : "") + ".png";
                assertEquals("uraltezauber:" + texture, armour.getArmorTexture(stack, null, slot, null));
                assertNotNull(getClass().getResource("/assets/uraltezauber/" + texture));
            }
        }
    }

    @Test
    public void onlyChargedMatchingPiecesInTheirEquipmentSlotsContributeAdditively() {
        EntityZombie caster = new EntityZombie(new SpellTestWorld());
        for (int slot = 0; slot < 4; slot++) {
            caster.setCurrentItemOrArmor(4 - slot, new ItemStack(ModItems.getWizardArmour(slot, SpellElement.FIRE)));
            assertEquals(
                1 - (slot + 1) * .1,
                WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE),
                1e-9);
        }
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.ICE), 0);
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.MAGIC), 0);
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(null, SpellElement.FIRE), 0);
        ItemStack hat = caster.getEquipmentInSlot(4);
        ((ItemWizardArmour) hat.getItem()).setMana(hat, 0);
        caster.setCurrentItemOrArmor(3, new ItemStack(ModItems.WIZARD_ROBE));
        caster.setCurrentItemOrArmor(2, new ItemStack(ModItems.getWizardArmour(2, SpellElement.ICE)));
        assertEquals(.9, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
        caster.setCurrentItemOrArmor(1, new ItemStack(ModItems.getWizardArmour(0, SpellElement.FIRE))); // Wrong slot.
        caster.setCurrentItemOrArmor(0, new ItemStack(ModItems.getWizardArmour(3, SpellElement.FIRE))); // Held, not
                                                                                                        // worn.
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 0);
        ((ItemWizardArmour) hat.getItem()).setMana(hat, 1);
        assertEquals(.9, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
        GameplayConfig.wizardArmourCostReduction = .2;
        assertEquals(.8, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 1e-9);
        GameplayConfig.wizardArmourCostReduction = 0;
        assertEquals(1, WizardArmourEventHandler.manaCostMultiplier(caster, SpellElement.FIRE), 0);
    }

    @Test
    public void castSnapshotComposesCostsWithoutChangingPowerChargeTimeOrProgression() {
        EntityZombie caster = new EntityZombie(new SpellTestWorld());
        for (int slot = 0; slot < 4; slot++) {
            caster.setCurrentItemOrArmor(4 - slot, new ItemStack(ModItems.getWizardArmour(slot, SpellElement.FIRE)));
        }
        SpellModifiers external = SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.MANA_COST, .8)
            .build();
        SpellCastEvent.Pre pre = new SpellCastEvent.Pre(SpellCastSource.WAND, definition(), caster, external);
        WizardArmourEventHandler.INSTANCE.onSpellPre(pre);
        ResolvedSpellProfile snapshot = pre.getProfile();
        assertEquals(48, snapshot.getManaCost());
        assertEquals(20, snapshot.getChargeUpTicks());
        assertEquals(100, snapshot.getProgression());
        assertEquals(
            1,
            snapshot.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY),
            0);
        // Like other Pre modifiers, the result stays fixed for a charged/continuous session.
        for (int slot = 1; slot <= 4; slot++) caster.setCurrentItemOrArmor(slot, null);
        for (int tick = 1; tick < 40; tick++) {
            SpellCastEvent.Tick event = new SpellCastEvent.Tick(
                SpellCastSource.WAND,
                snapshot.getDefinition(),
                caster,
                snapshot.getModifiers(),
                tick);
            assertEquals(
                48,
                event.getProfile()
                    .getManaCost());
        }
        SpellCastEvent.Pre next = new SpellCastEvent.Pre(SpellCastSource.WAND, definition(), caster, external);
        WizardArmourEventHandler.INSTANCE.onSpellPre(next);
        assertEquals(
            80,
            next.getProfile()
                .getManaCost());
    }

    private static SpellDefinition definition() {
        Map<SpellAvailability, Boolean> availability = new EnumMap<>(SpellAvailability.class);
        for (SpellAvailability source : SpellAvailability.values()) availability.put(source, true);
        ResourceLocation id = new ResourceLocation("uraltezauber", "armour_test");
        return new SpellDefinition(
            id,
            id,
            availability,
            SpellTier.NOVICE,
            SpellElement.FIRE,
            SpellType.UTILITY,
            100,
            20,
            20,
            SpellProperties.empty());
    }
}
