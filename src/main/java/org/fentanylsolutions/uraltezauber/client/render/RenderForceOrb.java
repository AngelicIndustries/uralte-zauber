package org.fentanylsolutions.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForceOrb;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Original Force Orb artwork, composited unlit over the finished world without writing a cutout into scene depth. */
@SideOnly(Side.CLIENT)
public final class RenderForceOrb extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/force_orb.png");
    private static final float SCALE = 0.7F;
    private static final Comparator<EntityForceOrb> BACK_TO_FRONT = Comparator
        .comparingDouble(
            (EntityForceOrb orb) -> orb
                .getDistanceSq(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ))
        .reversed();

    private final List<EntityForceOrb> pending = new ArrayList<>();

    public RenderForceOrb() {
        shadowSize = 0;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            // Also discard references if a world render was interrupted or the player disconnected.
            pending.clear();
        }
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        // Let vanilla perform its usual entity visibility/culling; don't scan the world's entities each frame.
        if (entity instanceof EntityForceOrb orb && !orb.isDead
            && !ShaderPackCompatibility.isShadowPass()
            && !pending.contains(orb)) {
            pending.add(orb);
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        pending.removeIf(orb -> orb.isDead || orb.worldObj != minecraft.theWorld);
        if (pending.isEmpty()) {
            return;
        }
        pending.sort(BACK_TO_FRONT);

        // Angelica finalizes its composite and unbinds the shader program before dispatchRenderLast.
        // Its main framebuffer retains world depth. Drawing here avoids entity lighting/tone mapping
        // and later cloud compositing turning the sprite's translucent edge into an opaque silhouette.
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_LIGHTING_BIT);
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            bindTexture(TEXTURE);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            for (EntityForceOrb orb : pending) {
                renderOrb(orb, event.partialTicks);
            }
        } finally {
            pending.clear();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private void renderOrb(EntityForceOrb orb, float partialTicks) {
        double x = orb.lastTickPosX + (orb.posX - orb.lastTickPosX) * partialTicks - RenderManager.renderPosX;
        double y = orb.lastTickPosY + (orb.posY - orb.lastTickPosY) * partialTicks - RenderManager.renderPosY;
        double z = orb.lastTickPosZ + (orb.posZ - orb.lastTickPosZ) * partialTicks - RenderManager.renderPosZ;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glScalef(SCALE, SCALE, SCALE);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            for (ForceOrbMesh.Vertex vertex : ForceOrbMesh.VERTICES) {
                tessellator.setColorRGBA_F(1, 1, 1, vertex.alpha());
                tessellator.addVertexWithUV(vertex.x(), vertex.y(), 0, vertex.u(), vertex.v());
            }
            tessellator.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
