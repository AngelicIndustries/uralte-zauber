package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Shared custom-icon potion implementation for Wizardry status effects whose
 * mechanics are supplied by event handlers.
 */
public class PotionMagicEffect extends Potion {

    private final ResourceLocation icon;

    PotionMagicEffect(int id, boolean badEffect, int color, String name, String iconPath) {
        super(id, badEffect, color);
        setPotionName(name);
        icon = new ResourceLocation(UralteZauber.MODID, iconPath);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft minecraft) {
        minecraft.getTextureManager()
            .bindTexture(icon);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x + 6, y + 25, 0, 0, 1);
        tessellator.addVertexWithUV(x + 24, y + 25, 0, 1, 1);
        tessellator.addVertexWithUV(x + 24, y + 7, 0, 1, 0);
        tessellator.addVertexWithUV(x + 6, y + 7, 0, 0, 0);
        tessellator.draw();
    }
}
