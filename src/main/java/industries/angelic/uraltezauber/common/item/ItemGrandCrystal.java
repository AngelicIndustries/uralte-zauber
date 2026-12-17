package industries.angelic.uraltezauber.common.item;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.mana.ManaSourceItem;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.client.render.WandSprites;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class ItemGrandCrystal extends Item implements ManaSourceItem {

    ItemGrandCrystal() {
        setCreativeTab(CreativeTabs.tabMaterials);
        setUnlocalizedName("uraltezauber.grand_crystal");
        setTextureName("uraltezauber:grand_crystal");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int metadata) {
        return WandSprites.part(WandMaterial.GRAND, SpellElement.MAGIC);
    }

    @Override
    public int getManaValue(ItemStack stack) {
        return GameplayConfig.manaPerGrandCrystal;
    }
}
