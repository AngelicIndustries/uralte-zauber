package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class WizardArmourEventHandler {

    public static final WizardArmourEventHandler INSTANCE = new WizardArmourEventHandler();

    @SubscribeEvent
    public void onSpellPre(SpellCastEvent.Pre event) {
        // Pre is snapshotted for charged and continuous casts. Applying this again in Tick
        // would double-discount channels; equipment changes take effect on the next cast.
        event.combineModifiers(
            modifiersFor(
                event.getCaster(),
                event.getDefinition()
                    .getElement()));
    }

    /** Also used by client readiness previews; never post authoritative cast events from rendering. */
    public static SpellModifiers modifiersFor(EntityLivingBase caster, SpellElement element) {
        double multiplier = manaCostMultiplier(caster, element);
        return multiplier == 1 ? SpellModifiers.empty()
            : SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.MANA_COST, multiplier)
                .build();
    }

    public static double manaCostMultiplier(EntityLivingBase caster, SpellElement element) {
        if (caster == null || element == null || element == SpellElement.MAGIC) return 1;
        int matchingPieces = 0;
        for (int slot = 0; slot < 4; slot++) {
            // Living equipment indexes are held/feet/legs/chest/head, unlike ItemArmor's order.
            ItemStack stack = caster.getEquipmentInSlot(4 - slot);
            if (stack != null && stack.stackSize > 0
                && stack.getItem() instanceof ItemWizardArmour armour
                && armour.armorType == slot
                && armour.getElement() == element
                && armour.getMana(stack) > 0) {
                matchingPieces++;
            }
        }
        // Pieces add together before composing with independent spell modifiers.
        return Math.max(0, 1 - matchingPieces * GameplayConfig.wizardArmourCostReduction);
    }

    private WizardArmourEventHandler() {}
}
