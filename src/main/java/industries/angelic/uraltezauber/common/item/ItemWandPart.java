package industries.angelic.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.render.WandSprites;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.wand.WandMaterial;

public final class ItemWandPart extends Item {

    public final WandMaterial material;

    ItemWandPart(WandMaterial material) {
        this.material = material;
        setCreativeTab(CreativeTabs.tabMaterials);
        setHasSubtypes(material.tier != null);
        setUnlocalizedName("uraltezauber.wand_part_" + material.id);
        setTextureName("uraltezauber:wand_novice");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return WandSprites.part(material, ItemMagicCrystal.elementFor(metadata));
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (material.tier == null || stack.getItemDamage() == 0) return super.getItemStackDisplayName(stack);
        MagicElement element = MagicElement.of(ItemMagicCrystal.elementFor(stack.getItemDamage()));
        return StatCollector.translateToLocalFormatted(
            getUnlocalizedName() + ".element",
            StatCollector.translateToLocal(element.getTranslationKey()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand_part.cost",
                material.stats().mana,
                material.stats().flux));
        double bonus = material.stats().prismaticBonus;
        if (bonus > 0) tooltip.add(
            EnumChatFormatting.DARK_AQUA + StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand_part.prismatic_bonus",
                industries.angelic.uraltezauber.common.magic.ChannelProfile.number(bonus)));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        if (material.tier == null) list.add(new ItemStack(item));
        else for (SpellElement e : SpellElement.values()) {
            ItemStack stack = material.stack(e);
            if (stack.getItem() == item) list.add(stack);
        }
    }
}
