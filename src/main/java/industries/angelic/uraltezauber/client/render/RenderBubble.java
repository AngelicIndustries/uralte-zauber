package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityBubble;

/** Bubble and Entrapment share a sphere under shaders and retain their original sprites otherwise. */
@SideOnly(Side.CLIENT)
public final class RenderBubble extends Render implements SoftProjectileRenderPass.Renderer {

    private static final SpellSurfaceProgram SURFACE = new SpellSurfaceProgram("captive_bubble", "time_bubble.vert");
    private static final float[] SPHERE = ForcefieldSurface.createSphere();

    private static final ResourceLocation PARTICLE_TEXTURES = new ResourceLocation("textures/particle/particles.png");
    private static final ResourceLocation ENTRAPMENT_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/entrapment.png");
    private static final double PIXEL_WIDTH = 1D / 128;
    private static final int FULL_BRIGHT = 15728880;
    private static final float ENTRAPMENT_DIAMETER = 3;
    private static final int ENTRAPMENT_FADE_TICKS = 10;
    private static final float SIZE_PADDING = 1.15F;
    private static final float ADDITIONAL_PADDING = 0.25F;
    private static final float LARGE_CAPTIVE_THRESHOLD = 2;
    private static final float LARGE_CAPTIVE_PADDING = 0.25F;
    private static final float MAXIMUM_LARGE_CAPTIVE_PADDING = 0.5F;
    private static final float MINIMUM_DIAMETER = 2;
    private static final float COLOR_ALPHA_THRESHOLD = 0.01F;
    private static final float DEPTH_ALPHA_THRESHOLD = 0.05F;

    public RenderBubble() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) {
        if (ShaderPackCompatibility.isShadowPass()) return;
        if (ShaderPackCompatibility.isShaderPackActive() && SURFACE.available()) {
            SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
            return;
        }
        EntityBubble bubble = (EntityBubble) entity;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;
        boolean darkOrb = bubble.isDarkOrb();

        OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT);
        try {
            bindTexture(darkOrb ? ENTRAPMENT_TEXTURE : PARTICLE_TEXTURES);
            GL11.glTranslated(x, y + bubble.getVisualCenterYOffset(), z);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            float pitch = Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                : -renderManager.playerViewX;
            GL11.glRotatef(pitch, 1, 0, 0);

            float scale = diameter(bubble, partialTicks, false);
            GL11.glScalef(scale, scale, scale);

            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            int brightness = darkOrb ? FULL_BRIGHT : bubble.getBrightnessForRender(partialTicks);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, brightness % 65536, brightness / 65536);
            GL11.glColor4f(1, 1, 1, 1);

            // Record only visible texels, rather than the whole transparent
            // billboard, so effects rendered later cannot shine through it.
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glAlphaFunc(GL11.GL_GREATER, DEPTH_ALPHA_THRESHOLD);
            GL11.glColorMask(false, false, false, false);
            GL11.glDepthMask(true);
            drawBubble(brightness, darkOrb);

            GL11.glColorMask(true, true, true, true);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glAlphaFunc(GL11.GL_GREATER, COLOR_ALPHA_THRESHOLD);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            drawBubble(brightness, darkOrb);
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    @Override
    public void renderDeferred(Entity entity, float partialTicks) {
        EntityBubble bubble = (EntityBubble) entity;
        boolean dark = bubble.isDarkOrb();
        float diameter = diameter(bubble, partialTicks, true);
        if (diameter <= 0) return;

        int previous = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_POLYGON_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                entity.lastTickPosX + (entity.posX - entity.lastTickPosX) * partialTicks - RenderManager.renderPosX,
                entity.lastTickPosY + (entity.posY - entity.lastTickPosY) * partialTicks
                    - RenderManager.renderPosY
                    + bubble.getVisualCenterYOffset(),
                entity.lastTickPosZ + (entity.posZ - entity.lastTickPosZ) * partialTicks - RenderManager.renderPosZ);
            float radius = diameter * 0.5F;
            GL11.glScalef(radius, radius, radius);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glFrontFace(GL11.GL_CCW);
            SURFACE.bind(SoftProjectileRenderPass.INSTANCE.animationSeconds(), GreyPulse.FADE);
            SURFACE.uniform("dispel", GreyPulse.amount());
            SURFACE.uniform("dark", dark ? 1 : 0);
            // Draw the far side first. Scene depth keeps it behind the captive, even when the camera is inside.
            for (int side = 0; side < 2; side++) {
                GL11.glCullFace(side == 0 ? GL11.GL_FRONT : GL11.GL_BACK);
                Tessellator tess = Tessellator.instance;
                tess.startDrawingQuads();
                for (int i = 0; i < SPHERE.length; i += 3) tess.addVertex(SPHERE[i], SPHERE[i + 1], SPHERE[i + 2]);
                tess.draw();
            }
        } finally {
            GL20.glUseProgram(previous);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    static float diameter(EntityBubble bubble, float partialTicks, boolean sphere) {
        if (bubble.isDarkOrb()) return entrapmentScale(bubble, partialTicks);
        float age = Math.max(0, Math.min(1, (bubble.ticksExisted + partialTicks) / 10));
        float width = bubble.getVisualWidth(), height = bubble.getVisualHeight();
        float captiveDiameter = Math.max(width, height);
        float diameter = Math.max(
            MINIMUM_DIAMETER,
            captiveDiameter * SIZE_PADDING + ADDITIONAL_PADDING
                + Math.min(
                    MAXIMUM_LARGE_CAPTIVE_PADDING,
                    Math.max(0, captiveDiameter - LARGE_CAPTIVE_THRESHOLD) * LARGE_CAPTIVE_PADDING));
        if (sphere) {
            // Enclose the corners of the hitbox, with room for heads and feet extending past it.
            float diagonal = (float) Math.sqrt(2 * width * width + height * height);
            diameter = Math.max(diameter, diagonal + 0.75F);
        }
        return diameter * (float) Math.pow(age, 0.4);
    }

    /** Exact ten-tick grow/shrink curve used by the original Entrapment renderer. */
    static float entrapmentScale(EntityBubble bubble, float partialTicks) {
        float age = bubble.ticksExisted + partialTicks;
        float fraction = age < ENTRAPMENT_FADE_TICKS || bubble.getLifetime() < 0 ? age / ENTRAPMENT_FADE_TICKS
            : (bubble.getLifetime() - age) / ENTRAPMENT_FADE_TICKS;
        fraction = Math.max(0, Math.min(1, fraction));
        return ENTRAPMENT_DIAMETER * (float) Math.pow(fraction, 0.4);
    }

    private static void drawBubble(int brightness, boolean darkOrb) {
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        tessellator.setBrightness(brightness);
        if (darkOrb) {
            tessellator.addVertexWithUV(-0.5, -0.5, 0, 0, 1);
            tessellator.addVertexWithUV(0.5, -0.5, 0, 1, 1);
            tessellator.addVertexWithUV(0.5, 0.5, 0, 1, 0);
            tessellator.addVertexWithUV(-0.5, 0.5, 0, 0, 0);
        } else {
            tessellator.addVertexWithUV(-0.5, -0.5, 0, PIXEL_WIDTH, PIXEL_WIDTH * 24);
            tessellator.addVertexWithUV(0.5, -0.5, 0, PIXEL_WIDTH * 8, PIXEL_WIDTH * 24);
            tessellator.addVertexWithUV(0.5, 0.5, 0, PIXEL_WIDTH * 8, PIXEL_WIDTH * 17);
            tessellator.addVertexWithUV(-0.5, 0.5, 0, PIXEL_WIDTH, PIXEL_WIDTH * 17);
        }
        tessellator.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof EntityBubble bubble && bubble.isDarkOrb() ? ENTRAPMENT_TEXTURE : PARTICLE_TEXTURES;
    }

}
