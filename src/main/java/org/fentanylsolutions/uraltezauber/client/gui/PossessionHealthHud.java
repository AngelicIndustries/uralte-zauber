package org.fentanylsolutions.uraltezauber.client.gui;

import java.awt.image.BufferedImage;
import java.io.IOException;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/** Vanilla heart sprites/layout, recoloured once per resource reload, never per frame. */
public final class PossessionHealthHud extends Gui implements IResourceManagerReloadListener {

    public static final PossessionHealthHud INSTANCE = new PossessionHealthHud();
    private static final ResourceLocation PURPLE_ICONS = new ResourceLocation(
        "uraltezauber",
        "dynamic/possession_hearts");
    private ResourceLocation purpleIcons;

    public static void init() {
        var resources = Minecraft.getMinecraft()
            .getResourceManager();
        if (resources instanceof IReloadableResourceManager reloadable) reloadable.registerReloadListener(INSTANCE);
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        var textures = Minecraft.getMinecraft()
            .getTextureManager();
        if (purpleIcons != null) textures.deleteTexture(purpleIcons);
        purpleIcons = null;
        try (var input = resources.getResource(icons)
            .getInputStream()) {
            BufferedImage source = ImageIO.read(input);
            if (source == null) return;
            // Resource packs may supply an indexed PNG; recolouring it in-place would quantize back to red.
            BufferedImage tinted = new BufferedImage(
                source.getWidth(),
                source.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++) {
                int pixel = source.getRGB(x, y);
                int value = Math.max(pixel >> 16 & 255, Math.max(pixel >> 8 & 255, pixel & 255));
                // Colour multiplication cannot turn a red sprite purple: map brightness, preserving alpha/shape.
                tinted.setRGB(x, y, pixel & 0xff000000 | (int) (value * .76) << 16 | (int) (value * .28) << 8 | value);
            }
            textures.loadTexture(PURPLE_ICONS, new DynamicTexture(tinted));
            purpleIcons = PURPLE_ICONS;
        } catch (IOException exception) {
            org.fentanylsolutions.uraltezauber.UralteZauber.LOG.warn("Could not recolour possession hearts", exception);
        }
    }

    public void render(EntityLivingBase body, int width, int height) {
        var mc = Minecraft.getMinecraft();
        if (mc.gameSettings.hideGUI) return;
        int health = MathHelper.ceiling_float_int(body.getHealth());
        float absorption = body.getAbsorptionAmount();
        int hearts = MathHelper.ceiling_float_int((body.getMaxHealth() + absorption) / 2);
        int rows = MathHelper.ceiling_float_int(hearts / 10F);
        int rowHeight = Math.max(10 - (rows - 2), 3);
        boolean highlight = body.hurtResistantTime >= 10 && body.hurtResistantTime / 3 % 2 == 1;
        int previous = MathHelper.ceiling_float_int(body.prevHealth);
        int top = 9 * (mc.theWorld.getWorldInfo()
            .isHardcoreModeEnabled() ? 5 : 0);
        int margin = 16 + (body.isPotionActive(Potion.poison) ? 36 : body.isPotionActive(Potion.wither) ? 72 : 0);
        int regen = body.isPotionActive(Potion.regeneration)
            ? body.ticksExisted % Math.max(1, MathHelper.ceiling_float_int(body.getMaxHealth()) + 5)
            : -1;
        boolean lowHealth = body.getHealth() <= body.getMaxHealth() * .2F;
        float remaining = absorption;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glColor4f(1, 1, 1, 1);
            mc.getTextureManager()
                .bindTexture(purpleIcons == null ? icons : purpleIcons);
            for (int i = hearts - 1; i >= 0; i--) {
                int x = width / 2 - 91 + i % 10 * 8;
                int y = height - 39 - i / 10 * rowHeight;
                if (lowHealth) y += (body.ticksExisted * 31 + i * 17) & 1;
                if (i == regen) y -= 2;
                drawTexturedModalRect(x, y, highlight ? 25 : 16, top, 9, 9);
                if (highlight && i * 2 + 1 <= previous)
                    drawTexturedModalRect(x, y, margin + (i * 2 + 1 == previous ? 63 : 54), top, 9, 9);
                if (remaining > 0) {
                    drawTexturedModalRect(
                        x,
                        y,
                        margin + (remaining == absorption && absorption % 2 == 1 ? 153 : 144),
                        top,
                        9,
                        9);
                    remaining -= 2;
                } else if (i * 2 + 1 <= health)
                    drawTexturedModalRect(x, y, margin + (i * 2 + 1 == health ? 45 : 36), top, 9, 9);
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private PossessionHealthHud() {}
}
