package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** The texture is a cuboid UV sheet, not a sprite: render the real hammer in every item view. */
public final class RenderItemLightningHammer implements IItemRenderer {

    @Override
    public boolean handleRenderType(ItemStack stack, ItemRenderType type) {
        return type != ItemRenderType.FIRST_PERSON_MAP;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack stack, ItemRendererHelper helper) {
        return type == ItemRenderType.ENTITY
            && (helper == ItemRendererHelper.ENTITY_BOBBING || helper == ItemRendererHelper.ENTITY_ROTATION);
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDepthMask(true);
            if (type == ItemRenderType.INVENTORY) {
                RenderHelper.enableGUIStandardItemLighting();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                // Pixel-space framing: centre the entire silhouette, not just its grip.
                GL11.glTranslatef(8, 8, 0);
                GL11.glScalef(6, -6, 6);
                GL11.glRotatef(20, 1, 0, 0);
                GL11.glRotatef(-30, 0, 1, 0);
                GL11.glRotatef(-35, 0, 0, 1);
                GL11.glTranslatef(0, -9 / 16F, 0);
            } else if (type == ItemRenderType.ENTITY) {
                GL11.glScalef(.65F, .65F, .65F);
                GL11.glTranslatef(0, -9 / 16F, 0);
            } else {
                // Follow vanilla's tool transform, placing the shaft at the sprite's usual grip.
                // Backhand supplies the same logical hand transform; do not guess a screen side.
                GL11.glTranslatef(.25F, .25F, 0);
                GL11.glRotatef(-45, 0, 0, 1);
                GL11.glScalef(.65F, .65F, .65F);
                GL11.glTranslatef(0, -4 / 16F, 0);
            }
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(ModelLightningHammer.TEXTURE);
            ModelLightningHammer.INSTANCE.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
    }
}
