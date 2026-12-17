package industries.angelic.uraltezauber.common.spell;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.spell.SpellAvailability;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;

/** Treasure books and altar restorations share the same tier and school distribution. */
public final class SpellBookPool {

    private SpellBookPool() {}

    public static boolean isTreasure(SpellDefinition spell) {
        return spell.isAvailableFrom(SpellAvailability.BOOK) && spell.isAvailableFrom(SpellAvailability.TREASURE)
            && !WandData.EMPTY_SPELL.equals(spell.getId());
    }

    /** Narrows a fresh candidate list in place. World generation has no reader to bias the result toward. */
    public static ItemStack draw(List<SpellDefinition> candidates, Random random, PlayerSpellData data) {
        SpellDefinition spell = drawSpell(candidates, random, data);
        return spell == null ? null : ModItems.SPELL_BOOK.createStack(spell.getId());
    }

    public static SpellDefinition drawSpell(List<SpellDefinition> candidates, Random random, PlayerSpellData data) {
        if (candidates.isEmpty()) return null;
        // Choose a nonempty tier with the original 12:5:2:1 weights, then a nonempty element
        // uniformly. Drawing straight from all spells biases schools with more registered spells.
        EnumSet<SpellTier> tiers = EnumSet.noneOf(SpellTier.class);
        for (SpellDefinition spell : candidates) tiers.add(spell.getTier());
        int[] weights = { 12, 5, 2, 1 };
        int total = 0;
        for (SpellTier tier : tiers) total += weights[tier.ordinal()];
        int roll = random.nextInt(total);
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
        SpellElement selectedElement = schools.toArray(new SpellElement[0])[random.nextInt(schools.size())];
        candidates.removeIf(spell -> spell.getElement() != selectedElement);
        if (data != null) {
            int known = 0;
            for (SpellDefinition spell : candidates) if (data.isDiscovered(spell.getId())) known++;
            if (known > 0 && known < candidates.size()) {
                boolean keepKnown = random.nextFloat() > .65F; // 0.5 + 0.5 * the table's 0.3 bias.
                candidates.removeIf(spell -> data.isDiscovered(spell.getId()) != keepKnown);
            }
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

}
