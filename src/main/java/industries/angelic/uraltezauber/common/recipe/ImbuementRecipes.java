package industries.angelic.uraltezauber.common.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.uraltezauber.api.imbuement.ImbuementRecipeEvent;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ItemWizardArmour;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellBookPool;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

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
            if (!SpellBookPool.isTreasure(spell)) continue;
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
        EntityPlayer player = lastUser == null ? null : world.func_152378_a(lastUser);
        PlayerSpellData data = player == null ? null : PlayerSpellData.get(player);
        return SpellBookPool.draw(candidates, world.rand, data);
    }

    private ImbuementRecipes() {}
}
