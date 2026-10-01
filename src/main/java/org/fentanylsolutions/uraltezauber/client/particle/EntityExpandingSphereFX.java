package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.SoftProjectileRenderPass;
import org.lwjgl.opengl.GL11;

/** Brief expanding pressure shell, depth-tested after water/clouds with no depth writes. */
final class EntityExpandingSphereFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private static final float[] MESH = mesh();
    private final float radius, red, green, blue;

    EntityExpandingSphereFX(World world, double x, double y, double z, float radius, float red, float green,
        float blue) {
        super(world, x, y, z);
        this.radius = radius;
        this.red = red;
        this.green = green;
        this.blue = blue;
        particleMaxAge = 12;
        noClip = true;
        ignoreFrustumCheck = true;
        motionX = motionY = motionZ = 0;
        setSize(radius * 2, radius * 2);
        setPosition(x, y, z);
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        float life = Math.min(1, (particleAge + partial) / particleMaxAge);
        double scale = radius * (1 - Math.pow(1 - life, 3));
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_POLYGON_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                posX - RenderManager.renderPosX,
                posY - RenderManager.renderPosY,
                posZ - RenderManager.renderPosZ);
            GL11.glScaled(scale, scale, scale);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glFrontFace(GL11.GL_CCW);
            double vx = RenderManager.renderPosX - posX, vy = RenderManager.renderPosY - posY,
                vz = RenderManager.renderPosZ - posZ;
            double length = Math.max(0.001, Math.sqrt(vx * vx + vy * vy + vz * vz));
            vx /= length;
            vy /= length;
            vz /= length;
            for (int pass = 0; pass < 2; pass++) {
                GL11.glCullFace(pass == 0 ? GL11.GL_FRONT : GL11.GL_BACK);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                for (int i = 0; i < MESH.length; i += 3) {
                    float x = MESH[i], y = MESH[i + 1], z = MESH[i + 2];
                    float rim = (float) Math.pow(1 - Math.abs(x * vx + y * vy + z * vz), 3);
                    t.setColorRGBA_F(red, green, blue, (0.015F + 0.35F * rim) * (1 - life) * (pass == 0 ? 0.5F : 1));
                    t.addVertex(x, y, z);
                }
                t.draw();
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    private static float[] mesh() {
        float[] vertices = new float[24 * 48 * 12];
        int index = 0;
        for (int row = 0; row < 24; row++)
            for (int col = 0; col < 48; col++) for (int corner = 0; corner < 4; corner++) {
                double lat = -Math.PI / 2 + Math.PI * (row + (corner == 1 || corner == 2 ? 1 : 0)) / 24;
                double lon = Math.PI * 2 * (col + (corner >= 2 ? 1 : 0)) / 48;
                vertices[index++] = (float) (Math.cos(lat) * Math.cos(lon));
                vertices[index++] = (float) Math.sin(lat);
                vertices[index++] = (float) (Math.cos(lat) * Math.sin(lon));
            }
        return vertices;
    }
}
