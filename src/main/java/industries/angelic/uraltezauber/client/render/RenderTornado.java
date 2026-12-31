package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.particle.ReadySpellParticles;
import industries.angelic.uraltezauber.client.particle.SmokeBombEffects;
import industries.angelic.uraltezauber.client.particle.TornadoEffects;
import industries.angelic.uraltezauber.common.entity.EntityTornado;

/** Dust sweeps in across the ground, then climbs the same widening path as the debris. */
@SideOnly(Side.CLIENT)
public final class RenderTornado extends Render implements SoftProjectileRenderPass.Renderer {

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        SoftProjectileRenderPass.INSTANCE.enqueue(entity, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        EntityTornado storm = (EntityTornado) entity;
        double age = storm.ticksExisted + partial;
        double x = storm.lastTickPosX + partial * (storm.posX - storm.lastTickPosX) - RenderManager.renderPosX;
        double y = storm.lastTickPosY + partial * (storm.posY - storm.lastTickPosY) - RenderManager.renderPosY;
        double z = storm.lastTickPosZ + partial * (storm.posZ - storm.lastTickPosZ) - RenderManager.renderPosZ;
        double width = TornadoEffects.width(storm.getPullRadius());
        double height = TornadoEffects.height(width);
        double reach = Math.min(12, storm.getPullRadius());
        double spin = .24 + .05 * Math.min(1.5, width - 1);
        float fade = (float) Math.min(1, age / 8);
        if (storm.getLifetime() >= 0) fade *= Math.max(0, Math.min(1, (storm.getLifetime() - age) / 10F));
        boolean burning = storm.isBurning();
        int quality = Minecraft.getMinecraft().gameSettings.particleSetting;
        int wisps = (int) ((182 + 44 * width) / (1 + .65 * quality));
        float light = .46F + .54F * storm.getBrightness(partial);
        bindTexture(TextureMap.locationBlocksTexture);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double cloudSize = Math.pow(width, .7);
        for (int i = 0; i < wisps; i++) {
            double seed = (i * .618034) % 1;
            double p = (i * .41421356 + age / 54) % 1;
            double angle = i % 3 * 2 * Math.PI / 3 + age * spin + p * (6.8 - 3 * p) + (seed - .5) * 1.45;
            double r = width * TornadoEffects.funnel(p) * (.57 + .42 * seed);
            double size = (.38 + .63 * p) * cloudSize * (.83 + .48 * seed);
            double px = x - Math.cos(angle) * r, pz = z + Math.sin(angle) * r;
            double py = y + .12 + height * p;
            float alpha = fade * (float) Math.min(1, Math.min(p * 12, (1 - p) * 5));
            float shade = light * (float) (.39 + .28 * seed + .14 * p);
            t.setColorRGBA_F(shade * .95F, shade * .97F, shade, alpha * (.30F + .09F * quality));
            sprite(t, SmokeBombEffects.cloudIcon(i), px, py, pz, size * 1.22, size * .72);
            if (burning && i % 5 < 2) {
                t.setColorRGBA_F(1, .78F, .4F, alpha);
                sprite(t, ReadySpellParticles.flameIcon(i, (int) (age + i)), px, py, pz, size * .71, size);
            }
        }

        // A low skirt of loose dirt is drawn in from the pull radius, not the much wider crown.
        int dust = Math.max(12, wisps / 4);
        for (int i = 0; i < dust; i++) {
            double p = (i * .41421356 + age / 21) % 1;
            double angle = i * 2.399963 + age * spin * .68 + p * p;
            double r = reach * (1 - .79 * p);
            double size = .48 * Math.sqrt(width) * (.68 + p);
            float alpha = fade * (float) Math.sin(p * Math.PI);
            double px = x - Math.cos(angle) * r, py = y + .17 + size * p * p, pz = z + Math.sin(angle) * r;
            t.setColorRGBA_F(.61F * light, .52F * light, .38F * light, alpha * .42F);
            sprite(t, SmokeBombEffects.cloudIcon(i), px, py, pz, size * 1.32, size * .61);
            if (burning && (i & 1) == 0) {
                t.setColorRGBA_F(1, .86F, .5F, alpha);
                sprite(t, ReadySpellParticles.flameIcon(i, (int) (age + i)), px, py, pz, size, size);
            }
        }
        if (quality < 2) streaks(t, x, y, z, age, spin, height, width, fade, burning);
        t.draw();
    }

    /** Fleeting, tapered gusts give the turning cloud a direction even against bright sky. */
    private static void streaks(Tessellator t, double x, double y, double z, double age, double spin, double height,
        double width, float fade, boolean burning) {
        IIcon white = Blocks.snow.getIcon(1, 0);
        double u = white.getInterpolatedU(8), v = white.getInterpolatedV(8);
        for (int i = 0; i < 14; i++) {
            double p = (i * .618034 + age / 57) % 1;
            double angle = i * 2.4 + age * spin * (1 - .067 * (i % 4));
            double length = 1.2 + (i % 4) * .38;
            double weight = (.022 + .012 * (i % 3)) * Math.sqrt(width);
            float alpha = fade * (float) Math.sin(Math.PI * p);
            for (int j = 0; j < 12; j++) {
                for (int corner = 0; corner < 4; corner++) {
                    double f = (j + (corner < 2 ? 0 : 1)) / 12.;
                    double h = p + .1 * (f - .5);
                    double r = width * TornadoEffects.funnel(h);
                    double a = angle + f * length;
                    double envelope = 4 * f * (1 - f);
                    double offset = (corner == 0 || corner == 3 ? -1 : 1) * weight * envelope;
                    if (burning) t.setColorRGBA_F(1, .65F, .16F, alpha * (float) envelope * .68F);
                    else t.setColorRGBA_F(.85F, .91F, 1, alpha * (float) envelope * .44F);
                    t.addVertexWithUV(x - Math.cos(a) * r, y + height * h + offset, z + Math.sin(a) * r, u, v);
                }
            }
        }
    }

    private static void sprite(Tessellator t, IIcon icon, double x, double y, double z, double width, double height) {
        if (icon == null || x * x + y * y + z * z < .35) return;
        for (int corner = 0; corner < 4; corner++) {
            double side = corner < 2 ? -width : width, up = corner == 0 || corner == 3 ? -height : height;
            t.addVertexWithUV(
                x + ActiveRenderInfo.rotationX * side + ActiveRenderInfo.rotationYZ * up,
                y + ActiveRenderInfo.rotationXZ * up,
                z + ActiveRenderInfo.rotationZ * side + ActiveRenderInfo.rotationXY * up,
                side < 0 ? icon.getMaxU() : icon.getMinU(),
                up < 0 ? icon.getMaxV() : icon.getMinV());
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationBlocksTexture;
    }
}
