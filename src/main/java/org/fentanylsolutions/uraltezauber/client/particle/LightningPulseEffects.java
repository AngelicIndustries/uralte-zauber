package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.client.render.ShaderPackCompatibility;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Exact eight-frame ground pulse with late, depth-tested translucent rendering. */
@SideOnly(Side.CLIENT)
public final class LightningPulseEffects {

    public static final LightningPulseEffects INSTANCE = new LightningPulseEffects();

    private static final int FRAME_COUNT = 8;
    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final float ALPHA_THRESHOLD = 1F / 255F;
    private static final IIcon[] FRAMES = new IIcon[FRAME_COUNT];

    private final List<EntityLightningPulseFX> pulses = new ArrayList<>();

    @SubscribeEvent
    public void onTextureStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) {
            return;
        }
        for (int frame = 0; frame < FRAME_COUNT; frame++) {
            FRAMES[frame] = event.map.registerIcon(UralteZauber.MODID + ":particle/lightning_pulse_" + frame);
        }
    }

    public static void spawn(World world, double x, double y, double z, double effectRadius) {
        if (world == null || FRAMES[0] == null || effectRadius <= 0 || !Double.isFinite(effectRadius)) {
            return;
        }
        EntityLightningPulseFX pulse = new EntityLightningPulseFX(world, x, y, z, effectRadius, FRAMES);
        INSTANCE.pulses.add(pulse);
        Minecraft.getMinecraft().effectRenderer.addEffect(pulse);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        Iterator<EntityLightningPulseFX> iterator = pulses.iterator();
        while (iterator.hasNext()) {
            EntityLightningPulseFX pulse = iterator.next();
            if (world == null || pulse.worldObj != world || pulse.isDead) {
                iterator.remove();
            }
        }
        if (pulses.isEmpty() || ShaderPackCompatibility.isShadowPass()) {
            return;
        }

        pulses.sort(
            Comparator.comparingDouble(
                pulse -> -distanceFromCameraSquared(
                    pulse,
                    RenderManager.renderPosX,
                    RenderManager.renderPosY,
                    RenderManager.renderPosZ)));
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try (ShaderPackCompatibility.PhaseScope ignored = ShaderPackCompatibility.enterParticlePhase()) {
            minecraft.entityRenderer.enableLightmap(event.partialTicks);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, ALPHA_THRESHOLD);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            minecraft.renderEngine.bindTexture(TextureMap.locationBlocksTexture);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.setBrightness(FULL_BRIGHTNESS);
            for (EntityLightningPulseFX pulse : pulses) {
                pulse.appendLateQuad(tessellator, event.partialTicks);
            }
            tessellator.draw();
        } finally {
            minecraft.entityRenderer.disableLightmap(event.partialTicks);
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static double distanceFromCameraSquared(EntityLightningPulseFX pulse, double cameraX, double cameraY,
        double cameraZ) {
        double x = pulse.posX - cameraX;
        double y = pulse.posY - cameraY;
        double z = pulse.posZ - cameraZ;
        return x * x + y * y + z * z;
    }

    private LightningPulseEffects() {}
}
