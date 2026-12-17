package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;

import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.world.WandLoot;

final class WizardTrades {

    private WizardTrades() {}

    @SuppressWarnings("unchecked")
    static MerchantRecipeList create(Random random, MagicElement affinity) {
        MerchantRecipeList offers = new MerchantRecipeList();
        // Vanilla 1.7 matches the input by item, so any spare spellbook is accepted.
        offers.add(new MerchantRecipe(new ItemStack(ModItems.SPELL_BOOK), new ItemStack(ModItems.MAGIC_CRYSTAL, 5)));
        List<SpellDefinition> stock = new ArrayList<>();
        for (SpellDefinition spell : SpellDataManager.current()
            .values()) {
            if (!spell.isAvailableFrom(SpellAvailability.BOOK) || !spell.isAvailableFrom(SpellAvailability.TRADES)
                || spell.getTier()
                    .compareTo(SpellTier.APPRENTICE) > 0
                || !MagicElement.of(spell.getElement())
                    .playable()
                || WandData.DEFAULT_SPELL.equals(spell.getId())
                || WandData.EMPTY_SPELL.equals(spell.getId())) continue;
            stock.add(spell);
        }
        Collections.shuffle(stock, random);
        // Offer a speciality first, leaving the other two slots open to any school.
        for (int i = 0; i < stock.size(); i++) {
            if (MagicElement.of(
                stock.get(i)
                    .getElement())
                == affinity) {
                Collections.swap(stock, 0, i);
                break;
            }
        }
        for (SpellDefinition spell : stock) {
            if (offers.size() == 4) break;
            int price = spell.getTier() == SpellTier.NOVICE ? 8 : 12;
            offers.add(
                new MerchantRecipe(
                    new ItemStack(ModItems.MAGIC_CRYSTAL, price),
                    ModItems.SPELL_BOOK.createStack(spell.getId())));
        }
        // One spare book pays for both pieces. Keep the existing book offers in their original slots.
        offers.add(
            new MerchantRecipe(
                new ItemStack(ModItems.MAGIC_CRYSTAL, 3),
                WandLoot.pommel(random)
                    .stack(SpellElement.MAGIC)));
        offers.add(
            new MerchantRecipe(
                new ItemStack(ModItems.MAGIC_CRYSTAL, 2),
                WandLoot.woodenRod(random)
                    .stack(SpellElement.MAGIC)));
        return offers;
    }
}
