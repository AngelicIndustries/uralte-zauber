package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

import industries.angelic.uraltezauber.common.entity.EntityBlackHole;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.config.ClientConfig;

/** A lensed background and a hot accretion disc seen almost edge on. */
public final class RenderBlackHole extends Render implements SoftProjectileRenderPass.Renderer {

    private static final SpellSurfaceProgram SURFACE = new SpellSurfaceProgram("black_hole");

    private static String lastColour;
    private static float[] override;

    static float[] colour(String setting) {
        if (!setting.equals(lastColour)) {
            lastColour = setting;
            String value = setting.trim();
            override = value.matches("#?[0-9a-fA-F]{6}") ? SpellColours.parse(value) : null;
        }
        return override != null ? override : SpellColours.element(MagicElement.RAUM);
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        EntityBlackHole hole = (EntityBlackHole) entity;
        float fade = hole.appearance(partial);
        if (fade <= 0) return;
        float[] tint = colour(ClientConfig.blackHoleColour);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        boolean shader = SURFACE.available();
        int previous = shader ? GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM) : 0;
        try {
            GL11.glTranslated(
                hole.posX - RenderManager.renderPosX,
                hole.posY - RenderManager.renderPosY,
                hole.posZ - RenderManager.renderPosZ);
            GL11.glRotatef(180 - renderManager.playerViewY, 0, 1, 0);
            GL11.glRotatef(
                Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? renderManager.playerViewX
                    : -renderManager.playerViewX,
                1,
                0,
                0);
            double size = hole.getRadius() * Math.max(0.001, fade);
            GL11.glScaled(size, size, size);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (shader) {
                SURFACE.bind((hole.ticksExisted + partial) / 20F, fade);
                SURFACE.colour("tint", tint);
                SURFACE.uniform("horizon", (float) (size * .4));
                // Let the shader draw the rim across the intersection. Keep hardware
                // occlusion if the scene depth could not be captured.
                if (SURFACE.bindScene()) GL11.glDisable(GL11.GL_DEPTH_TEST);
                // Give the outer lens twice the reach of the old quad. The horizon and disc keep their size.
                GL11.glScalef(2, 2, 1);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                t.setColorRGBA_F(1, 1, 1, 1);
                t.addVertexWithUV(-1, -1, 0, 0, 0);
                t.addVertexWithUV(1, -1, 0, 1, 0);
                t.addVertexWithUV(1, 1, 0, 1, 1);
                t.addVertexWithUV(-1, 1, 0, 0, 1);
                t.draw();
            } else drawFallback(fade, tint);
        } finally {
            if (shader) {
                SURFACE.releaseScene();
                GL20.glUseProgram(previous);
            }
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // Non-GLSL clients keep the silhouette and the same tilt, without bending the scene.
    private static void drawFallback(float fade, float[] tint) {
        GL11.glRotatef(18, 0, 0, 1);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        band(t, .4, .8, .19, 64, 128, tint, fade, 0);
        band(t, 0, .4, 1, 0, 128, tint, fade, -1);
        band(t, .4, .42, 1, 0, 128, tint, fade, .8F);
        band(t, .42, .45, 1, 0, 128, tint, fade * .65F, 0);
        band(t, .4, .8, .19, 0, 64, tint, fade, 0);
        band(t, .46, .56, .19, 0, 64, tint, fade, .8F);
        t.draw();
    }

    private static void band(Tessellator t, double inner, double outer, double height, int first, int last,
        float[] tint, float alpha, float white) {
        if (white < 0) t.setColorRGBA_F(0, 0, 0, alpha);
        else t.setColorRGBA_F(
            tint[0] * (1 - white) + white,
            tint[1] * (1 - white) + white,
            tint[2] * (1 - white) + white,
            alpha);
        for (int i = first; i < last; i++) for (int corner = 0; corner < 4; corner++) {
            double angle = (i + (corner >= 2 ? 1 : 0)) * Math.PI / 64;
            double r = corner == 1 || corner == 2 ? outer : inner;
            t.addVertex(Math.cos(angle) * r, Math.sin(angle) * r * height, 0);
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
