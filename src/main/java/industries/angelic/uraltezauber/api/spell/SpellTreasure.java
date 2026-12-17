package industries.angelic.uraltezauber.api.spell;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.SpellBookPool;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;

/** Random, bound spell loot for structure generators. Reads the current spell definitions on every roll. */
public final class SpellTreasure {

    private SpellTreasure() {}

    /** Uses serialized tier names so optional integrations can call this without linking the spell classes. */
    public static ItemStack draw(Random random, String lowest, String highest, boolean scroll) {
        return draw(random, SpellTier.fromSerializedName(lowest), SpellTier.fromSerializedName(highest), scroll);
    }

    /** Inclusive tier range. Returns null if there is no eligible spell for this kind of item. */
    public static ItemStack draw(Random random, SpellTier lowest, SpellTier highest, boolean scroll) {
        SpellAvailability source = scroll ? SpellAvailability.SCROLL : SpellAvailability.BOOK;
        List<SpellDefinition> candidates = new ArrayList<>();
        for (SpellDefinition spell : SpellDataManager.current()
            .values()) {
            SpellTier tier = spell.getTier();
            if (tier.compareTo(lowest) < 0 || tier.compareTo(highest) > 0) continue;
            if (!spell.isAvailableFrom(source) || !spell.isAvailableFrom(SpellAvailability.TREASURE)) continue;
            if (WandData.EMPTY_SPELL.equals(spell.getId()) || WandData.DEFAULT_SPELL.equals(spell.getId())) continue;
            candidates.add(spell);
        }
        SpellDefinition spell = SpellBookPool.drawSpell(candidates, random, null);
        if (spell == null) return null;
        return scroll ? ModItems.SPELL_SCROLL.createStack(spell.getId())
            : ModItems.SPELL_BOOK.createStack(spell.getId());
    }
}
