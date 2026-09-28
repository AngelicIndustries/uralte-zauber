package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemBow;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.fentanylsolutions.uraltezauber.common.spell.PossessionBow;
import org.lwjgl.opengl.GL11;

/** Only the possessed mob's real held item, in vanilla's first-person item pass (also used by shaders). */
public final class PossessionHands {

    private static EntityLiving tracked;
    private static final PossessionBow.Draw draw = new PossessionBow.Draw();

    public static boolean supported() {
        var body = Possession.body(Minecraft.getMinecraft().thePlayer);
        return body != null && body.getHeldItem() != null;
    }

    public static void update(EntityLiving body, boolean held, boolean cancel) {
        if (tracked != body) {
            draw.cancel();
            tracked = body;
        }
        if (body == null) return;
        long now = body.worldObj.getTotalWorldTime();
        draw.update(
            body.getHeldItem(),
            held,
            cancel || !PossessionBow.supports(body)
                || org.fentanylsolutions.uraltezauber.common.effect.PotionParalysis.active(body)
                || org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState.isFrozen(body),
            now);
    }

    public static void render(ItemRenderer items, float partial) {
        var mc = Minecraft.getMinecraft();
        var body = Possession.body(mc.thePlayer);
        if (body == null || !supported()
            || body.isInvisible()
            || mc.gameSettings.thirdPersonView != 0
            || mc.gameSettings.hideGUI) return;
        float ticks = draw.ticks(body.worldObj.getTotalWorldTime(), partial);
        float swing = body.getSwingProgress(partial);
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_NORMALIZE);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPushMatrix();
            try {
                GL11.glRotatef(mc.renderViewEntity.rotationPitch, 1, 0, 0);
                GL11.glRotatef(mc.renderViewEntity.rotationYaw, 0, 1, 0);
                RenderHelper.enableStandardItemLighting();
            } finally {
                GL11.glPopMatrix();
            }
            int light = body.getBrightnessForRender(partial);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light & 65535, light >>> 16);
            boolean bow = PossessionBow.supports(body);
            heldItemPose(swing, bow && draw.active());
            if (bow) {
                bow(body, ticks);
            } else {
                var stack = body.getHeldItem();
                var item = stack.getItem();
                if (item.shouldRotateAroundWhenRendering()) GL11.glRotatef(180, 0, 1, 0);
                int passes = item.requiresMultipleRenderPasses() ? item.getRenderPasses(stack.getItemDamage()) : 1;
                for (int pass = 0; pass < passes; pass++) {
                    int color = item.getColorFromItemStack(stack, pass);
                    GL11.glColor4f((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, 1);
                    items.renderItem(body, stack, pass, ItemRenderType.EQUIPPED_FIRST_PERSON);
                }
            }
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    /** Vanilla equipped-item size, placement and swing; never use the caster's equip progress. */
    private static void heldItemPose(float swing, boolean charging) {
        double root = Math.sin(Math.sqrt(swing) * Math.PI);
        if (!charging) {
            GL11.glTranslated(
                -root * .4,
                Math.sin(Math.sqrt(swing) * Math.PI * 2) * .2,
                -Math.sin(swing * Math.PI) * .2);
        }
        GL11.glTranslatef(.56F, -.52F, -.72F);
        GL11.glRotatef(45, 0, 1, 0);
        GL11.glRotated(-Math.sin(swing * swing * Math.PI) * 20, 0, 1, 0);
        GL11.glRotated(-root * 20, 0, 0, 1);
        GL11.glRotated(-root * 80, 1, 0, 0);
        GL11.glScalef(.4F, .4F, .4F);
    }

    private static void bow(EntityLiving body, float ticks) {
        float charge = PossessionBow.power(ticks);
        if (draw.active()) {
            // Exact vanilla bow-use transform, driven by the possessed skeleton's draw clock.
            GL11.glRotatef(-18, 0, 0, 1);
            GL11.glRotatef(-12, 0, 1, 0);
            GL11.glRotatef(-8, 1, 0, 0);
            GL11.glTranslatef(-.9F, .2F, 0);
            if (charge > .1F) {
                GL11.glTranslated(0, Math.sin((ticks - .1F) * 1.3F) * .01F * (charge - .1F), 0);
            }
            GL11.glTranslatef(0, 0, charge * .1F);
            GL11.glRotatef(-335, 0, 0, 1);
            GL11.glRotatef(-50, 0, 1, 0);
            GL11.glTranslatef(0, .5F, 0);
            GL11.glScalef(1, 1, 1 + charge * .2F);
            GL11.glTranslatef(0, -.5F, 0);
            GL11.glRotatef(50, 0, 1, 0);
            GL11.glRotatef(335, 0, 0, 1);
        }
        // ItemRenderer.renderItem's sprite transform, including its 1.5x scale.
        GL11.glTranslatef(0, -.3F, 0);
        GL11.glScalef(1.5F, 1.5F, 1.5F);
        GL11.glRotatef(50, 0, 1, 0);
        GL11.glRotatef(335, 0, 0, 1);
        GL11.glTranslatef(-.9375F, -.0625F, 0);

        // Like vanilla's first-person bow: only the item, no additional arm geometry.
        var item = (ItemBow) body.getHeldItem()
            .getItem();
        var icon = draw.active() ? item.getItemIconForUseDuration(ticks >= 18 ? 2 : ticks > 13 ? 1 : 0)
            : body.getHeldItem()
                .getIconIndex();
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationItemsTexture);
        ItemRenderer.renderItemIn2D(
            Tessellator.instance,
            icon.getMaxU(),
            icon.getMinV(),
            icon.getMinU(),
            icon.getMaxV(),
            icon.getIconWidth(),
            icon.getIconHeight(),
            .0625F);
    }

    private PossessionHands() {}
}
