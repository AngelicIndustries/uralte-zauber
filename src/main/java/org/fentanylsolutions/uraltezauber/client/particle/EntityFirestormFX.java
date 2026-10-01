package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Arrays;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.client.render.SoftProjectileRenderPass;

/** Original 100 flame + 60 smoke vortex motif, sorted in one shader-safe draw batch. */
final class EntityFirestormFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private final Mote[] motes = new Mote[160];
    private float rx, rz, ryz, rxy, rxz;

    EntityFirestormFX(World world, double x, double y, double z, double radius) {
        super(world, x, y, z);
        particleMaxAge = 60;
        noClip = true;
        ignoreFrustumCheck = true;
        boundingBox.setBounds(x - radius - 1, y - 1, z - radius - 1, x + radius + 1, y + 4, z + radius + 1);
        for (int i = 0; i < motes.length; i++) {
            boolean flame = i < 100;
            double r = rand.nextDouble();
            IIcon[] icons = flame ? FlameRayEffects.randomFlameAnimation(world)
                : new IIcon[] { SmokeBombEffects.randomCloudIcon(world) };
            motes[i] = new Mote(
                icons,
                flame,
                .5 + r * Math.max(0, radius - .5),
                rand.nextDouble() * (flame ? 3 : 2.5),
                rand.nextDouble() * Math.PI * 2,
                Math.min(.35, .02 / Math.max(.08, r) * (1 + rand.nextDouble())),
                40 + rand.nextInt(10),
                r);
        }
    }

    @Override
    public void onUpdate() {
        if (++particleAge >= particleMaxAge) setDead();
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float a, float b, float c, float d, float e) {
        rx = a;
        rz = b;
        ryz = c;
        rxy = d;
        rxz = e;
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        double age = particleAge + partial;
        for (var mote : motes) {
            double angle = mote.angle + age * mote.speed;
            mote.x = posX + Math.cos(angle) * mote.radius - RenderManager.renderPosX;
            mote.y = posY + mote.height - RenderManager.renderPosY;
            mote.z = posZ + Math.sin(angle) * mote.radius - RenderManager.renderPosZ;
            mote.distance = mote.x * mote.x + mote.y * mote.y + mote.z * mote.z;
        }
        Arrays.sort(motes, (a, b) -> Double.compare(b.distance, a.distance));
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        var t = Tessellator.instance;
        t.startDrawingQuads();
        for (var m : motes) {
            if (m.icons == null || m.icons[0] == null || age >= m.lifetime) continue;
            IIcon icon = m.icons[Math.min(m.icons.length - 1, (int) (age * m.icons.length / m.lifetime))];
            float alpha = (float) (Math.min(1, age / 4) * Math.min(1, (m.lifetime - age) / 12));
            float size = m.flame ? .4F : .65F;
            float red = m.flame ? 1 : (float) (m.hue < .6 ? 1 : 1 - (m.hue - .6) / .4 * .87);
            float green = m.flame ? 1 : (float) (m.hue < .6 ? .75 - m.hue / .6 * .54 : .21 - (m.hue - .6) / .4 * .08);
            float blue = m.flame ? 1 : (float) Math.max(0, (m.hue - .6) / .4 * .13);
            t.setColorRGBA_F(red, green, blue, alpha * (m.flame ? 1 : .65F));
            for (int corner = 0; corner < 4; corner++) {
                double side = corner == 0 || corner == 3 ? -size : size, up = corner < 2 ? -size : size;
                t.addVertexWithUV(
                    m.x + rx * side + rxy * up,
                    m.y + rz * up,
                    m.z + ryz * side + rxz * up,
                    side < 0 ? icon.getMaxU() : icon.getMinU(),
                    up < 0 ? icon.getMaxV() : icon.getMinV());
            }
        }
        t.draw();
    }

    private static final class Mote {

        final IIcon[] icons;
        final boolean flame;
        final double radius, height, angle, speed, hue;
        final int lifetime;
        double x, y, z, distance;

        Mote(IIcon[] icons, boolean flame, double radius, double height, double angle, double speed, int lifetime,
            double hue) {
            this.icons = icons;
            this.flame = flame;
            this.radius = radius;
            this.height = height;
            this.angle = angle;
            this.speed = speed;
            this.lifetime = lifetime;
            this.hue = hue;
        }
    }
}
