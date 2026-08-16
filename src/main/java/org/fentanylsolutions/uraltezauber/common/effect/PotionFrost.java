package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.BaseAttributeMap;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class PotionFrost extends Potion {

    private static final String SPEED_MODIFIER_ID = "35dded48-2f19-4541-8510-b29e2dc2cd51";
    private static final ResourceLocation ICON = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/potion_icons/frost.png");

    PotionFrost(int id, double slownessPerLevel) {
        super(id, true, 0);
        setPotionName("potion.uraltezauber.frost");
        func_111184_a(SharedMonsterAttributes.movementSpeed, SPEED_MODIFIER_ID, -slownessPerLevel, 2);
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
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
        PotionEffectNetworkSync.broadcastRemoved(this, entity, amplifier);
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (entity.isBurning()) {
            entity.removePotionEffect(id);
            entity.extinguish();
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft minecraft) {
        minecraft.getTextureManager()
            .bindTexture(ICON);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x + 6, y + 25, 0, 0, 1);
        tessellator.addVertexWithUV(x + 24, y + 25, 0, 1, 1);
        tessellator.addVertexWithUV(x + 24, y + 7, 0, 1, 0);
        tessellator.addVertexWithUV(x + 6, y + 7, 0, 0, 0);
        tessellator.draw();
    }
}
