package org.fentanylsolutions.uraltezauber.client.render;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationDestination;
import org.fentanylsolutions.uraltezauber.api.transportation.TransportationTargeting;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * First-person world markers used to aim the Transportation spell when the
 * Ancient Compass is equipped.
 */
@SideOnly(Side.CLIENT)
public final class TransportationMarkers {

    public static final TransportationMarkers INSTANCE = new TransportationMarkers();
    private static final float RED = 0x86 / 255F;
    private static final float GREEN = 1;
    private static final float BLUE = 0x65 / 255F;
    private static final double MARKER_RENDER_SCALE = 0.55;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        if (!ClientConfig.showTransportationMarkers || !GameplayConfig.enableAncientCompass
            || player == null
            || player.worldObj == null
            || minecraft.gameSettings.thirdPersonView != 0
            || !hasTransportationSelected(player)
            || !ArtefactAccess.isActive(player, ModItems.CHARM_TRANSPORTATION)) {
            return;
        }

        PlayerSpellData data = PlayerSpellData.get(player);
        if (data == null) {
            return;
        }
        List<TransportationDestination> destinations = data.getTransportationDestinations();
        if (destinations.isEmpty()) {
            return;
        }

        float partialTicks = event.partialTicks;
        Vec3 eye = player.getPosition(partialTicks)
            .addVector(0, player.getEyeHeight(), 0);
        Vec3 look = player.getLook(partialTicks);
        TransportationDestination selected = TransportationTargeting.findAimedAt(
            destinations,
            player.dimension,
            eye.xCoord,
            eye.yCoord,
            eye.zCoord,
            look.xCoord,
            look.yCoord,
            look.zCoord);

        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try {
            for (TransportationDestination destination : destinations) {
                if (destination.getDimension() == player.dimension) {
                    renderDestination(minecraft, destination, destination.equals(selected), eye, look);
                }
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static boolean hasTransportationSelected(EntityPlayer player) {
        ItemStack stack = PlayerHandCompat.getPreferredWand(player);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            return false;
        }
        int slotCount = wand.getSpellSlotCount(stack);
        return slotCount > 0 && SpellIds.TRANSPORTATION.equals(WandData.getSelectedSpell(stack, slotCount));
    }

    private static void renderDestination(Minecraft minecraft, TransportationDestination destination, boolean selected,
        Vec3 eye, Vec3 look) {
        double directionX = destination.getX() + 0.5 - eye.xCoord;
        double directionY = destination.getY() + 0.5 - eye.yCoord;
        double directionZ = destination.getZ() + 0.5 - eye.zCoord;
        double distance = Math.sqrt(directionX * directionX + directionY * directionY + directionZ * directionZ);
        if (distance < 1.0E-7) {
            return;
        }

        double distanceCap = Math.max(8, minecraft.gameSettings.renderDistanceChunks * 16 - 8);
        double displayDistance = Math.min(distance, distanceCap);
        double factor = displayDistance / distance;
        double displayX = eye.xCoord + directionX * factor;
        double displayY = eye.yCoord + directionY * factor;
        double displayZ = eye.zCoord + directionZ * factor;
        double angularSize = TransportationTargeting.iconAngularSize(distance);
        double deviation = TransportationTargeting
            .lookDeviationAngle(destination, eye.xCoord, eye.yCoord, eye.zCoord, look.xCoord, look.yCoord, look.zCoord);
        double proximity = Math.max(0, Math.pow(1 - deviation * deviation / (angularSize * angularSize), 3));
        double iconSize = angularSize * (1 + 0.3 * proximity) * displayDistance;
        double renderedIconSize = iconSize * MARKER_RENDER_SCALE;

        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                displayX - RenderManager.renderPosX,
                displayY - RenderManager.renderPosY,
                displayZ - RenderManager.renderPosZ);
            faceCamera();
            drawMarker(renderedIconSize, selected ? 1 : 0.5F);
        } finally {
            GL11.glPopMatrix();
        }

        if (selected) {
            String label = destination.getX() + ", " + destination.getY() + ", " + destination.getZ();
            drawLabel(
                minecraft.fontRenderer,
                label,
                displayX,
                displayY + renderedIconSize * 1.5,
                displayZ,
                (float) displayDistance * 0.2F);
        }
    }

    private static void faceCamera() {
        GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
    }

    private static void drawMarker(double size, float brightness) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glRotated(45, 0, 0, 1);

        drawQuad(size, RED * brightness, GREEN, BLUE * brightness, brightness);
        drawQuad(size * 0.67, 0.02F, 0.06F, 0.02F, 0.72F);
        if (brightness >= 1) {
            drawQuad(size * 0.18, RED, GREEN, BLUE, 1);
        }
    }

    private static void drawQuad(double size, float red, float green, float blue, float alpha) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setColorRGBA_F(red, green, blue, alpha);
        tessellator.addVertex(-size, -size, 0);
        tessellator.addVertex(size, -size, 0);
        tessellator.addVertex(size, size, 0);
        tessellator.addVertex(-size, size, 0);
        tessellator.draw();
    }

    private static void drawLabel(FontRenderer font, String label, double x, double y, double z, float scale) {
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x - RenderManager.renderPosX, y - RenderManager.renderPosY, z - RenderManager.renderPosZ);
            faceCamera();
            float textScale = 0.025F * scale;
            GL11.glScalef(-textScale, -textScale, textScale);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            int halfWidth = font.getStringWidth(label) / 2;
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.setColorRGBA_F(0, 0, 0, 0.25F);
            tessellator.addVertex(-halfWidth - 1, -1, 0);
            tessellator.addVertex(-halfWidth - 1, 8, 0);
            tessellator.addVertex(halfWidth + 1, 8, 0);
            tessellator.addVertex(halfWidth + 1, -1, 0);
            tessellator.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            font.drawString(label, -halfWidth, 0, 0x86FF65);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private TransportationMarkers() {}
}
