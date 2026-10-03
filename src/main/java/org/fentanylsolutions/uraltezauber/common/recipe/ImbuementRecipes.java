package org.fentanylsolutions.uraltezauber.common.recipe;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.imbuement.ImbuementRecipeEvent;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.SpellTier;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.ItemMagicCrystal;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;

public final class ImbuementRecipes {

    public static boolean filled(SpellElement[] elements) {
        if (elements == null || elements.length != 4) return false;
        for (SpellElement element : elements) if (element == null || element == SpellElement.MAGIC) return false;
        return true;
    }

    /** Deterministic preview shared with NEI; a generic book denotes a random restoration result. */
    public static ItemStack preview(ItemStack input, SpellElement[] elements) {
        if (input == null || input.stackSize != 1 || !filled(elements)) return null;
        if (input.getItem() == ModItems.RUINED_SPELL_BOOK) return new ItemStack(ModItems.SPELL_BOOK);
        for (SpellElement element : elements) if (element != elements[0]) return null;
        if (input.getItem() instanceof ItemWizardArmour armour && armour.getElement() == null) {
            ItemWizardArmour resultItem = ModItems
                .getWizardArmour(armour.getArmourClass(), armour.armorType, elements[0]);
            if (!resultItem.isEnabled()) return null;
            ItemStack result = new ItemStack(resultItem);
            if (input.hasTagCompound()) result.setTagCompound(
                (net.minecraft.nbt.NBTTagCompound) input.getTagCompound()
                    .copy());
            resultItem.setMana(result, armour.getMana(input));
            return result;
        }
        if (input.getItemDamage() == 0 && (input.getItem() == ModItems.MAGIC_CRYSTAL
            || input.getItem() == Item.getItemFromBlock(ModBlocks.CRYSTAL_BLOCK))) {
            ItemStack result = input.copy();
            result.setItemDamage(ItemMagicCrystal.metadataFor(elements[0]));
            return result;
        }
        return null;
    }

    public static ItemStack resolve(ItemStack input, SpellElement[] elements, World world, UUID lastUser,
        boolean preview) {
        if (world == null || world.isRemote || input == null || input.stackSize != 1 || !filled(elements)) return null;
        ItemStack result = preview(input, elements);
        if (!preview && result != null && input.getItem() == ModItems.RUINED_SPELL_BOOK) {
            result = restoreBook(elements[world.rand.nextInt(4)], world, lastUser);
        }
        ImbuementRecipeEvent event = new ImbuementRecipeEvent(input, elements, world, lastUser, preview, result);
        if (MinecraftForge.EVENT_BUS.post(event) || event.result == null || event.result.stackSize != 1) return null;
        if (event.result.getItem() instanceof ItemWizardArmour armour && !armour.isEnabled()) return null;
        return event.result.copy();
    }

    public static List<SpellDefinition> bookCandidates(SpellElement element, boolean matching) {
        List<SpellDefinition> candidates = new ArrayList<>();
        for (SpellDefinition spell : SpellDataManager.current()
            .values()) {
            if (!spell.isAvailableFrom(SpellAvailability.BOOK) || !spell.isAvailableFrom(SpellAvailability.TREASURE)
                || WandData.EMPTY_SPELL.equals(spell.getId())) continue;
            if (matching ? spell.getElement() == element : spell.getTier() != SpellTier.MASTER) candidates.add(spell);
        }
        return candidates;
    }

    private static ItemStack restoreBook(SpellElement element, World world, UUID lastUser) {
        // Official restoration pools: matching element (all tiers) weight 3, random non-master weight 2.
        boolean matching = world.rand.nextInt(5) < 3;
        List<SpellDefinition> candidates = bookCandidates(element, matching);
        if (candidates.isEmpty()) candidates = bookCandidates(element, !matching);
        if (candidates.isEmpty()) return null;
        // Choose a nonempty tier with the original 12:5:2:1 weights, then a nonempty element
        // uniformly. Drawing straight from all spells biases schools with more registered spells.
        EnumSet<SpellTier> tiers = EnumSet.noneOf(SpellTier.class);
        for (SpellDefinition spell : candidates) tiers.add(spell.getTier());
        int[] weights = { 12, 5, 2, 1 };
        int total = 0;
        for (SpellTier tier : tiers) total += weights[tier.ordinal()];
        int roll = world.rand.nextInt(total);
        SpellTier selected = null;
        for (SpellTier tier : tiers) {
            roll -= weights[tier.ordinal()];
            if (roll < 0) {
                selected = tier;
                break;
            }
        }
        SpellTier selectedTier = selected;
        candidates.removeIf(spell -> spell.getTier() != selectedTier);
        EnumSet<SpellElement> schools = EnumSet.noneOf(SpellElement.class);
        for (SpellDefinition spell : candidates) schools.add(spell.getElement());
        SpellElement selectedElement = schools.toArray(new SpellElement[0])[world.rand.nextInt(schools.size())];
        candidates.removeIf(spell -> spell.getElement() != selectedElement);
        EntityPlayer player = lastUser == null ? null : world.func_152378_a(lastUser);
        PlayerSpellData data = player == null ? null : PlayerSpellData.get(player);
        if (data != null) {
            int known = 0;
            for (SpellDefinition spell : candidates) if (data.isDiscovered(spell.getId())) known++;
            if (known > 0 && known < candidates.size()) {
                boolean keepKnown = world.rand.nextFloat() > .65F; // 0.5 + 0.5 * the table's 0.3 bias.
                candidates.removeIf(spell -> data.isDiscovered(spell.getId()) != keepKnown);
            }
        }
        return ModItems.SPELL_BOOK.createStack(
            candidates.get(world.rand.nextInt(candidates.size()))
                .getId());
    }

    private ImbuementRecipes() {}
}
