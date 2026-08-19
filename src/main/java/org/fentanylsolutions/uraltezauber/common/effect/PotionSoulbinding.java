package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.potion.PotionEffect;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Permanent curse marker whose relationship mechanics live in its handler. */
public final class PotionSoulbinding extends PotionMagicEffect {

    PotionSoulbinding(int id) {
        super(
            id,
            true,
            0x0f000f,
            "potion.uraltezauber.curse_of_soulbinding",
            "textures/gui/potion_icons/curse_of_soulbinding.png");
    }

    @Override
    public void applyAttributesModifiersToEntity(EntityLivingBase entity, BaseAttributeMap attributes, int amplifier) {
        super.applyAttributesModifiersToEntity(entity, attributes, amplifier);
        PotionEffectNetworkSync.broadcastApplied(this, entity);
    }

    @Override
    public void removeAttributesModifiersFromEntity(EntityLivingBase entity, BaseAttributeMap attributes,
        int amplifier) {
        super.removeAttributesModifiersFromEntity(entity, attributes, amplifier);
        if (!entity.isPotionActive(this)) {
            SoulbindingEffectHandler.onEffectRemoved(entity);
        }
        PotionEffectNetworkSync.broadcastRemoved(this, entity, amplifier);
    }

    @Override
    public boolean shouldRenderInvText(PotionEffect effect) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft minecraft) {
        super.renderInventoryEffect(x, y, effect, minecraft);
        minecraft.fontRenderer
            .drawStringWithShadow(net.minecraft.client.resources.I18n.format(getName()), x + 28, y + 6, 0xbf00ee);
    }
}
