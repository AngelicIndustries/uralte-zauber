package industries.angelic.uraltezauber.common.effect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;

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
        drawIcon(minecraft, x + 6, y + 7);
    }

    /** Books and the dial need the icon alone, even when a curse writes its own inventory label. */
    @SideOnly(Side.CLIENT)
    public void drawIcon(Minecraft minecraft, int x, int y) {
        minecraft.getTextureManager()
            .bindTexture(icon);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(x, y + 18, 0, 0, 1);
        tessellator.addVertexWithUV(x + 18, y + 18, 0, 1, 1);
        tessellator.addVertexWithUV(x + 18, y, 0, 1, 0);
        tessellator.addVertexWithUV(x, y, 0, 0, 0);
        tessellator.draw();
    }
}
