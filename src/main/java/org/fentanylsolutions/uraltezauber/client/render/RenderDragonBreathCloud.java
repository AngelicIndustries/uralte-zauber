package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.entity.EntityDragonBreathCloud;
import org.lwjgl.opengl.GL11;

/** One bounded, allocation-free batch of drifting breath motes; never hundreds of deferred draw calls. */
public final class RenderDragonBreathCloud extends Render implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation TEXTURE = new ResourceLocation("textures/particle/particles.png");

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        var cloud = (EntityDragonBreathCloud) entity;
        double age = cloud.age(partial), radius = cloud.activeRadius(partial);
        int count = cloud.active() ? Math.min(512, (int) Math.ceil(Math.PI * radius * radius * 4)) : 2;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                cloud.posX - RenderManager.renderPosX,
                cloud.posY - RenderManager.renderPosY,
                cloud.posZ - RenderManager.renderPosZ);
            bindTexture(TEXTURE);
            double yaw = Math.toRadians(renderManager.playerViewY);
            double pitch = Math.toRadians(
                (Minecraft.getMinecraft().gameSettings.thirdPersonView == 2 ? -1 : 1) * renderManager.playerViewX);
            double rx = Math.cos(yaw), rz = Math.sin(yaw), ux = -Math.sin(yaw) * Math.sin(pitch), uy = Math.cos(pitch),
                uz = Math.cos(yaw) * Math.sin(pitch);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int i = 0; i < count; i++) {
                double particleAge = (age + i * 7) % 50;
                if (particleAge > age) continue;
                int seed = i * 73471 + (int) Math.floor((age + i * 7) / 50) * 9127 + entity.getEntityId() * 31;
                double angle = random(seed) * Math.PI * 2,
                    distance = Math.sqrt(random(seed + 1)) * (cloud.active() ? radius : .2);
                double x = Math.cos(angle) * distance + (random(seed + 2) - .5) * particleAge * .025;
                double z = Math.sin(angle) * distance + (random(seed + 3) - .5) * particleAge * .025;
                double y = .03 + random(seed + 4) * .06 + particleAge * .006;
                double size = .12 * Math.min(1, particleAge / 2) * Math.min(1, (50 - particleAge) / 10);
                float alpha = (float) (.7 * Math.min(1, cloud.remaining(partial) / 20));
                float red = (float) (.718 + random(seed + 5) * .157), blue = (float) (.824 + random(seed + 6) * .153);
                t.setColorRGBA_F(red, 0, blue, alpha);
                int tile = 5 + (int) (particleAge * 3 / 50);
                double u0 = tile / 16.0, v0 = 0, u1 = u0 + .0624375, v1 = .0624375;
                for (int c = 0; c < 4; c++) {
                    double side = c == 0 || c == 3 ? -size : size, up = c < 2 ? -size : size;
                    t.addVertexWithUV(
                        x + side * rx + up * ux,
                        y + up * uy,
                        z + side * rz + up * uz,
                        c == 0 || c == 3 ? u0 : u1,
                        c < 2 ? v1 : v0);
                }
            }
            t.draw();
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static double random(int seed) {
        int value = seed;
        value ^= value >>> 16;
        value *= 0x7feb352d;
        value ^= value >>> 15;
        value *= 0x846ca68b;
        value ^= value >>> 16;
        return (value & 0x7fffffff) / (double) Integer.MAX_VALUE;
    }
}
