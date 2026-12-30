package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;

/** Brief expanding pressure shell, depth-tested after water/clouds with no depth writes. */
final class EntityExpandingSphereFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private static final float[] MESH = mesh();
    private final float radius, red, green, blue;
    private final boolean pressure;

    static EntityExpandingSphereFX pressure(World world, double x, double y, double z, float radius) {
        return new EntityExpandingSphereFX(world, x, y + .08, z, radius, .66F, .87F, 1, true);
    }

    EntityExpandingSphereFX(World world, double x, double y, double z, float radius, float red, float green,
        float blue) {
        this(world, x, y, z, radius, red, green, blue, false);
    }

    private EntityExpandingSphereFX(World world, double x, double y, double z, float radius, float red, float green,
        float blue, boolean pressure) {
        super(world, x, y, z);
        this.pressure = pressure;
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
        double scale = radius * (pressure ? pressureFront(life) : 1 - Math.pow(1 - life, 3));
        float opacity = pressure ? Math.min(1, 3 * (1 - life)) : 1 - life;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_POLYGON_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                posX - RenderManager.renderPosX,
                posY - RenderManager.renderPosY,
                posZ - RenderManager.renderPosZ);
            GL11.glScaled(scale, scale, scale);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            if (pressure) drawFront(opacity);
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
                    t.setColorRGBA_F(
                        red,
                        green,
                        blue,
                        (0.015F + (pressure ? .72F : .35F) * rim) * opacity * (pass == 0 ? 0.5F : 1));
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

    // Arrive while the crest is still visible. Its last three ticks dissipate in place.
    static double pressureFront(double life) {
        double remaining = Math.max(0, 1 - life / .75);
        return 1 - remaining * remaining;
    }

    private static void drawFront(float opacity) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int i = 0; i < 96; i++) {
            double a = i * Math.PI / 48, b = (i + 1) * Math.PI / 48;
            double ax = Math.cos(a), az = Math.sin(a), bx = Math.cos(b), bz = Math.sin(b);
            // A thin white leading edge curling into a translucent blue wake.
            t.setColorRGBA_F(.87F, .97F, 1, .96F * opacity);
            t.addVertex(ax, 0, az);
            t.addVertex(bx, 0, bz);
            t.addVertex(.975 * bx, .014, .975 * bz);
            t.addVertex(.975 * ax, .014, .975 * az);
            t.setColorRGBA_F(.58F, .84F, 1, .72F * opacity);
            t.addVertex(.975 * ax, .014, .975 * az);
            t.addVertex(.975 * bx, .014, .975 * bz);
            t.setColorRGBA_F(.35F, .69F, 1, 0);
            t.addVertex(.82 * bx, .035, .82 * bz);
            t.addVertex(.82 * ax, .035, .82 * az);
        }
        t.draw();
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
