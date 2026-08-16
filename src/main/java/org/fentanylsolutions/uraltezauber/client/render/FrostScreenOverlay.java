package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Official icy screen-edge vignette shown while the local player has Frost. */
@SideOnly(Side.CLIENT)
public final class FrostScreenOverlay {

    public static final FrostScreenOverlay INSTANCE = new FrostScreenOverlay();

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/gui/frost_overlay.png");

    @SubscribeEvent
    public void onRenderOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HELMET || !isFrosted(Minecraft.getMinecraft().thePlayer)) {
            return;
        }

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO);
            GL11.glColor4f(1, 1, 1, 1);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TEXTURE);
            drawOverlay(event.resolution.getScaledWidth(), event.resolution.getScaledHeight());
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    static boolean isFrosted(EntityLivingBase entity) {
        PotionEffect frost = entity == null || ModPotions.frost == null ? null
            : entity.getActivePotionEffect(ModPotions.frost);
        return frost != null && frost.getDuration() > 0;
    }

    private static void drawOverlay(int width, int height) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.addVertexWithUV(0, height, -90, 0, 1);
        tessellator.addVertexWithUV(width, height, -90, 1, 1);
        tessellator.addVertexWithUV(width, 0, -90, 1, 0);
        tessellator.addVertexWithUV(0, 0, -90, 0, 0);
        tessellator.draw();
    }

    private FrostScreenOverlay() {}
}
