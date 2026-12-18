package industries.angelic.uraltezauber.common.wand;

import java.util.List;
import java.util.Locale;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.item.ItemMagicCrystal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/** The finished item itself identifies the crystal's grade and colour. Only the two material keys need saving. */
@Desugar
public record WandParts(SpellElement element, WandMaterial crystal, WandMaterial core, WandMaterial pommel) {

    private static final String TAG = "UralteZauberParts";

    public static WandParts starter(SpellElement element) {
        return new WandParts(element, WandMaterial.SHARD, WandMaterial.OAK, WandMaterial.GOLD);
    }

    /**
     * A wand of {@code tier}'s crystal grade on the rod and pommel with these material ids, or null for unknown ones.
     */
    public static WandParts of(SpellElement element, SpellTier tier, String rod, String pommel) {
        WandMaterial core = material(rod, 1), end = material(pommel, 0);
        return element == null || tier == null || core == null || end == null ? null
            : new WandParts(element, WandMaterial.grade(tier), core, end);
    }

    public static WandParts assemble(ItemStack end, ItemStack rod, ItemStack tip) {
        WandMaterial pommel = WandMaterial.of(end), core = WandMaterial.of(rod), crystal = WandMaterial.of(tip);
        if (pommel == null || pommel.slot != 0
            || core == null
            || core.slot != 1
            || crystal == null
            || crystal.slot != 2) return null;
        return new WandParts(ItemMagicCrystal.elementFor(tip.getItemDamage()), crystal, core, pommel);
    }

    public int mana() {
        return crystal.stats().mana + core.stats().mana + pommel.stats().mana;
    }

    public int flux() {
        return Math.max(crystal.stats().flux, Math.max(core.stats().flux, pommel.stats().flux));
    }

    public double conductivity() {
        double bonus = crystal == WandMaterial.PRISMATIC ? core.stats().prismaticBonus + pommel.stats().prismaticBonus
            : 0;
        return (crystal.stats().conductivity + core.stats().conductivity + pommel.stats().conductivity + bonus)
            * MagicKnobsConfig.wandConductivity;
    }

    public double misfireMultiplier() {
        return Math.max(0, 1 - (crystal.stats().stability + core.stats().stability + pommel.stats().stability) / 100);
    }

    public ItemStack fused() {
        ItemStack stack = new ItemStack(ModItems.getWand(crystal.tier, element));
        NBTTagCompound parts = new NBTTagCompound();
        parts.setString("core", core.id);
        parts.setString("pommel", pommel.id);
        stack.setTagInfo(TAG, parts);
        return stack;
    }

    private static final WandMaterial[] MATERIALS = WandMaterial.values();

    private static WandMaterial material(String id, int slot) {
        for (WandMaterial m : MATERIALS) if (m.slot == slot && m.id.equals(id)) return m;
        return null;
    }

    public static WandParts read(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey(TAG, 10)
            || !(stack.getItem() instanceof WandItem wand)) return null;
        NBTTagCompound parts = stack.getTagCompound()
            .getCompoundTag(TAG);
        String rod = parts.getString("core");
        WandMaterial core = rod.equals("wood") ? WandMaterial.OAK : material(rod, 1);
        WandMaterial pommel = material(parts.getString("pommel"), 0);
        if (core == null || pommel == null) return null;
        SpellElement element = wand.getElement(stack);
        return new WandParts(
            element == null ? SpellElement.MAGIC : element,
            WandMaterial.grade(wand.getTier(stack)),
            core,
            pommel);
    }

    public void describe(List<String> tooltip) {
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand.parts",
                core.stack(element)
                    .getDisplayName(),
                pommel.stack(element)
                    .getDisplayName()));
        double risk = misfireMultiplier();
        String feel = risk < 0.9 ? "steady" : risk > 1.05 ? "volatile" : "balanced";
        tooltip.add(
            EnumChatFormatting.DARK_AQUA + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand.conduction",
                String.format(Locale.ROOT, "%.1f", conductivity()),
                StatCollector.translateToLocal("item.uraltezauber.wand." + feel)));
    }
}
