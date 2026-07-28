package org.fentanylsolutions.uraltezauber.api.workbench;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult.Status;

/**
 * Authoritative spell-binding rules shared by workbench implementations.
 *
 * <p>
 * Callers must invoke mutation methods on the logical server. All inputs are
 * validated before the wand is changed, so a rejected operation cannot leave a
 * partially-written spell layout.
 * </p>
 */
public final class WandSpellBinding {

    public static WandBindingResult apply(ItemStack wandStack, List<ItemStack> bookSlots, SpellSnapshot spellSnapshot) {
        Objects.requireNonNull(spellSnapshot, "spellSnapshot");
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandBindingResult.failure(Status.INVALID_WAND, -1, null);
        }

        int capacity = wand.getManaCapacity(wandStack);
        int slotCount = wand.getSpellSlotCount(wandStack);
        if (capacity <= 0 || slotCount <= 0) {
            return WandBindingResult.failure(Status.INVALID_WAND, -1, null);
        }
        if (bookSlots == null || bookSlots.size() != slotCount) {
            return WandBindingResult.failure(Status.SLOT_COUNT_MISMATCH, -1, null);
        }

        List<ResourceLocation> original = WandData.getSpells(wandStack, slotCount);
        List<ResourceLocation> replacement = new ArrayList<>(original);
        for (int slot = 0; slot < slotCount; slot++) {
            ItemStack bookStack = bookSlots.get(slot);
            if (bookStack == null || bookStack.stackSize <= 0) {
                continue;
            }
            if (!(bookStack.getItem() instanceof SpellBookItem spellBook)) {
                return WandBindingResult.failure(Status.INVALID_BOOK, slot, null);
            }

            ResourceLocation spellId = spellBook.getSpellId(bookStack);
            if (spellId == null || WandData.EMPTY_SPELL.equals(spellId)) {
                return WandBindingResult.failure(Status.INVALID_BOOK, slot, spellId);
            }
            SpellDefinition definition = spellSnapshot.get(spellId);
            if (definition == null) {
                return WandBindingResult.failure(Status.UNKNOWN_SPELL, slot, spellId);
            }
            if (!definition.isAvailableFrom(SpellAvailability.BOOK)) {
                return WandBindingResult.failure(Status.BOOK_DISABLED, slot, spellId);
            }
            if (!definition.isAvailableFrom(SpellAvailability.WANDS)) {
                return WandBindingResult.failure(Status.WAND_DISABLED, slot, spellId);
            }
            if (definition.getTier()
                .ordinal()
                > wand.getTier(wandStack)
                    .ordinal()) {
                return WandBindingResult.failure(Status.TIER_TOO_LOW, slot, spellId);
            }
            replacement.set(slot, spellId);
        }

        int changedSlots = countChanges(original, replacement);
        if (changedSlots == 0) {
            return WandBindingResult.noChanges();
        }
        WandData.setSpells(wandStack, capacity, slotCount, replacement);
        return WandBindingResult.success(changedSlots);
    }

    public static WandBindingResult clear(ItemStack wandStack) {
        if (wandStack == null || !(wandStack.getItem() instanceof WandItem wand)) {
            return WandBindingResult.failure(Status.INVALID_WAND, -1, null);
        }
        int capacity = wand.getManaCapacity(wandStack);
        int slotCount = wand.getSpellSlotCount(wandStack);
        if (capacity <= 0 || slotCount <= 0) {
            return WandBindingResult.failure(Status.INVALID_WAND, -1, null);
        }

        List<ResourceLocation> original = WandData.getSpells(wandStack, slotCount);
        List<ResourceLocation> replacement = new ArrayList<>(slotCount);
        for (int slot = 0; slot < slotCount; slot++) {
            replacement.add(WandData.EMPTY_SPELL);
        }
        int changedSlots = countChanges(original, replacement);
        if (changedSlots == 0) {
            return WandBindingResult.noChanges();
        }
        WandData.setSpells(wandStack, capacity, slotCount, replacement);
        return WandBindingResult.success(changedSlots);
    }

    private static int countChanges(List<ResourceLocation> original, List<ResourceLocation> replacement) {
        int changes = 0;
        for (int slot = 0; slot < original.size(); slot++) {
            if (!original.get(slot)
                .equals(replacement.get(slot))) {
                changes++;
            }
        }
        return changes;
    }

    private WandSpellBinding() {}
}
