package org.fentanylsolutions.uraltezauber.client.render;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Orthographic item-space preview used to calibrate one helix for every held-item view. */
@SideOnly(Side.CLIENT)
public final class WandHelixPreview {

    public static final WandHelixPreview INSTANCE = new WandHelixPreview();
    public static final List<String> ORIENTATION_NAMES = Arrays
        .asList("front", "back", "left", "right", "top", "bottom");

    private static boolean enabled;
    private static Orientation orientation = Orientation.FRONT;
    private static double scale = 1;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static boolean setEnabled(boolean value) {
        enabled = value;
        return enabled;
    }

    public static boolean toggle() {
        return setEnabled(!enabled);
    }

    public static String orientation() {
        return orientation.serializedName();
    }

    public static String setOrientation(String value) {
        orientation = Orientation.parse(value);
        return orientation();
    }

    public static String nextOrientation() {
        Orientation[] values = Orientation.values();
        orientation = values[(orientation.ordinal() + 1) % values.length];
        return orientation();
    }

    public static String previousOrientation() {
        Orientation[] values = Orientation.values();
        orientation = values[Math.floorMod(orientation.ordinal() - 1, values.length)];
        return orientation();
    }

    public static double setScale(double value) {
        if (!Double.isFinite(value) || value < 0.25 || value > 3) {
            throw new IllegalArgumentException("preview scale must be between 0.25 and 3");
        }
        scale = value;
        return scale;
    }

    public static double scale() {
        return scale;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void render(RenderGameOverlayEvent.Post event) {
        if (!enabled || event.type != RenderGameOverlayEvent.ElementType.ALL) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        ItemStack stack = player == null ? null : PlayerHandCompat.getPreferredWand(player);
        if (stack == null || !(stack.getItem() instanceof WandItem)) {
            drawLabel(minecraft, event, "Helix CAD: hold a wand");
            return;
        }
        IIcon icon = player.getItemIcon(stack, 0);
        if (icon == null) {
            return;
        }

        int width = event.resolution.getScaledWidth();
        int height = event.resolution.getScaledHeight();
        double modelScale = Math.min(width, height) * 0.45 * scale;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(-width * 0.5, width * 0.5, -height * 0.5, height * 0.5, -1000, 1000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        try {
            GL11.glLoadIdentity();
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, 0.01F);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);

            GL11.glScaled(modelScale, modelScale, modelScale);
            orientation.apply();
            GL11.glRotated(-45, 0, 0, 1);
            GL11.glTranslated(-0.5, -0.5, 0);

            minecraft.getTextureManager()
                .bindTexture(TextureMap.locationItemsTexture);
            ItemRenderer.renderItemIn2D(
                Tessellator.instance,
                icon.getMaxU(),
                icon.getMinV(),
                icon.getMinU(),
                icon.getMaxV(),
                icon.getIconWidth(),
                icon.getIconHeight(),
                0.0625F);
            WandReadyEffects.renderPreview(minecraft, player, stack, icon);
        } finally {
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
        drawLabel(
            minecraft,
            event,
            String.format(Locale.ROOT, "Helix CAD: %s | scale %.2f", orientation.serializedName(), scale));
    }

    private static void drawLabel(Minecraft minecraft, RenderGameOverlayEvent.Post event, String text) {
        int x = (event.resolution.getScaledWidth() - minecraft.fontRenderer.getStringWidth(text)) / 2;
        minecraft.fontRenderer.drawStringWithShadow(text, x, 8, 0xFFFFFF);
    }

    private enum Orientation {

        FRONT(0, 0),
        BACK(0, 180),
        LEFT(0, -90),
        RIGHT(0, 90),
        TOP(-90, 0),
        BOTTOM(90, 0);

        private final double pitch;
        private final double yaw;

        Orientation(double pitch, double yaw) {
            this.pitch = pitch;
            this.yaw = yaw;
        }

        private void apply() {
            GL11.glRotated(pitch, 1, 0, 0);
            GL11.glRotated(yaw, 0, 1, 0);
        }

        private String serializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        private static Orientation parse(String value) {
            try {
                return valueOf(value.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("orientation must be front, back, left, right, top, or bottom");
            }
        }
    }

    private WandHelixPreview() {}
}
