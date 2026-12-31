package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityForcefield;
import industries.angelic.uraltezauber.common.entity.EntityTimedArea;
import industries.angelic.uraltezauber.common.spell.TimeDilation;

/** Unlit, depth-tested late presentation; never writes translucent silhouettes into shader depth. */
@SideOnly(Side.CLIENT)
public final class RenderTimedArea extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation HEALING = new ResourceLocation(
        "uraltezauber:textures/entity/healing_aura.png");

    public RenderTimedArea() {
        shadowSize = 0;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        EntityTimedArea area = (EntityTimedArea) entity;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_POLYGON_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                entity.posX - RenderManager.renderPosX,
                entity.posY - RenderManager.renderPosY,
                entity.posZ - RenderManager.renderPosZ);
            float fade = area.appearance(partial), age = entity.ticksExisted + partial;
            if (entity instanceof industries.angelic.uraltezauber.common.entity.EntityTimeBubble bubble) {
                float formationAge = area.formationAge(partial);
                float formation = BubbleFormation.progress(formationAge);
                fade = BubbleFormation.opacity(formationAge, area.remaining(partial));
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_CULL_FACE);
                GL11.glFrontFace(GL11.GL_CCW);
                double radius = area.getRadius() * Math.max(.001, BubbleFormation.radius(formation));
                GL11.glScaled(radius, radius, radius);
                // Let the mist and orbiting stars show the rate without changing the formation animation.
                float rate = bubble.accelerated() ? (1 + bubble.extraTicks()) / 2F
                    : bubble.interval() == TimeDilation.FROZEN ? 0 : 6F / bubble.interval();
                TimeBubbleSurface.draw(fade, bubble.accelerated(), formation, rate);
            } else if (entity instanceof EntityForcefield field) {
                float formationAge = area.formationAge(partial);
                float formation = BubbleFormation.progress(formationAge);
                fade = BubbleFormation.opacity(formationAge, area.remaining(partial));
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glEnable(GL11.GL_CULL_FACE);
                GL11.glFrontFace(GL11.GL_CCW);
                double radius = area.getRadius() * Math.max(.001, BubbleFormation.radius(formation))
                    * Math.max(.001, Math.min(1, area.remaining(partial) / 10F));
                GL11.glScaled(radius, radius, radius);
                ForcefieldSurface.draw(age, fade, field.impactFlash(partial), BubbleFormation.glow(formation));
            } else {
                bindTexture(HEALING);
                GL11.glTranslated(0, 0.03 + 0.015 * Math.sin(age * Math.PI / 40), 0);
                GL11.glRotatef(age * 0.35F, 0, 1, 0);
                double radius = area.getRadius() * fade;
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                t.setColorRGBA_F(1, 1, 1, fade);
                t.addVertexWithUV(-radius, 0, -radius, 0, 0);
                t.addVertexWithUV(-radius, 0, radius, 0, 1);
                t.addVertexWithUV(radius, 0, radius, 1, 1);
                t.addVertexWithUV(radius, 0, -radius, 1, 0);
                t.draw();
                healingLight(t, radius, age, fade);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    /** A warm pool under the glyph, with short veils of light drifting around its inside edge. */
    private static void healingLight(Tessellator t, double radius, float age, float fade) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        int steps = 96;
        double edge = radius * .87;
        double height = Math.min(1.5, radius * .25);
        t.startDrawingQuads();
        double x = edge, z = 0, beam = crest(0, age);
        for (int i = 1; i <= steps; i++) {
            double a = i * Math.PI * 2 / steps;
            double nx = edge * Math.cos(a), nz = edge * Math.sin(a), next = crest(a, age);
            t.setColorRGBA_F(1, .75F, .22F, fade * .055F);
            t.addVertex(0, 0, 0);
            t.setColorRGBA_F(1, .82F, .24F, fade * (float) (.16 + .28 * beam));
            t.addVertex(x, 0, z);
            t.setColorRGBA_F(1, .82F, .24F, fade * (float) (.16 + .28 * next));
            t.addVertex(nx, 0, nz);
            t.setColorRGBA_F(1, .75F, .22F, fade * .055F);
            t.addVertex(0, 0, 0);
            t.setColorRGBA_F(1, .88F, .38F, fade * (float) (.12 + .36 * beam));
            t.addVertex(x, 0, z);
            t.setColorRGBA_F(1, .88F, .38F, 0);
            t.addVertex(x * .96, height * (.24 + beam * beam), z * .96);
            t.addVertex(nx * .96, height * (.24 + next * next), nz * .96);
            t.setColorRGBA_F(1, .88F, .38F, fade * (float) (.12 + .36 * next));
            t.addVertex(nx, 0, nz);
            x = nx;
            z = nz;
            beam = next;
        }
        t.draw();
    }

    private static double crest(double angle, float age) {
        return .5 + .29 * Math.sin(5 * angle - age * .095) + .21 * Math.cos(9 * angle + age * .12);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return HEALING;
    }
}
