package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;

/** An outward rush of cold across the surface. The server still freezes the area on the cast tick. */
@SideOnly(Side.CLIENT)
public final class IceAgeEffects {

    public static void spawn(World world, double x, double y, double z, double radius) {
        if (world == null || !Double.isFinite(radius) || radius <= 0 || radius > 32) return;
        Minecraft.getMinecraft().effectRenderer.addEffect(new Front(world, x, y, z, radius));
    }

    static int samples(double radius, int setting) {
        return Math.max(48, (int) Math.min(720, 3 * radius * radius + 10 * radius) >> setting);
    }

    static double arrival(double distance, double radius) {
        return (6 + Math.min(radius, 14) * .42) * distance / radius;
    }

    private static final class Front extends EntityFX implements SoftProjectileRenderPass.Renderer {

        private final Flurry[] flurries;
        private final double strength;
        private float rx, rz, ryz, rxy, rxz;

        Front(World world, double x, double y, double z, double radius) {
            super(world, x, y, z);
            particleMaxAge = 40;
            ignoreFrustumCheck = true;
            boundingBox.setBounds(x - radius, y - radius, z - radius, x + radius, y + radius + 4, z + radius);
            strength = Math.min(1, radius / 14);
            flurries = new Flurry[samples(radius, Minecraft.getMinecraft().gameSettings.particleSetting)];
            double phase = rand.nextDouble() * Math.PI * 2;
            for (int i = 0; i < flurries.length; i++) {
                double angle = phase + i * 2.399963 + rand.nextGaussian() * .04;
                double distance = radius * Math.sqrt((i + 1.0) / flurries.length);
                double dx = Math.cos(angle), dz = Math.sin(angle);
                double px = x + dx * distance, pz = z + dz * distance;
                double surface = surface(
                    world,
                    px,
                    y,
                    pz,
                    (int) Math.sqrt(Math.max(0, radius * radius - distance * distance)));
                flurries[i] = new Flurry(
                    px,
                    surface,
                    pz,
                    dx,
                    dz,
                    arrival(distance, radius),
                    rand.nextDouble(),
                    SmokeBombEffects.randomCloudIcon(world),
                    FrostRayEffects.randomSnowIcon(world));
            }
        }

        // Follow the nearest exposed surface above or below the caster, including water about to freeze.
        private static double surface(World world, double x, double y, double z, int bound) {
            int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
            if (!world.blockExists(bx, by, bz)) return y;
            for (int i = 0; i <= bound * 2; i++) {
                int row = by + (i % 2 == 0 ? i / 2 : -(i + 1) / 2);
                if (row < 1 || row >= world.getHeight()) continue;
                var block = world.getBlock(bx, row - 1, bz);
                var material = block.getMaterial();
                if ((!material.blocksMovement() && !material.isLiquid()) || !world.getBlock(bx, row, bz)
                    .isReplaceable(world, bx, row, bz)) continue;
                block.setBlockBoundsBasedOnState(world, bx, row - 1, bz);
                var bounds = block.getCollisionBoundingBoxFromPool(world, bx, row - 1, bz);
                return bounds == null ? row : bounds.maxY;
            }
            return y;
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
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            var t = Tessellator.instance;
            t.startDrawingQuads();
            for (var f : flurries) {
                double age = particleAge + partial - f.start;
                if (age <= 0 || age >= 28) continue;
                double x = f.x - RenderManager.renderPosX, y = f.y - RenderManager.renderPosY,
                    z = f.z - RenderManager.renderPosZ;
                double scale = (.45 + strength * .65) * (.65 + .65 * f.seed);
                float near = (float) Math.min(1, (x * x + z * z) * .22);
                double crest = Math.min(1, age / 1.5) * Math.max(0, 1 - age / 7);
                if (crest > 0) {
                    float edge = (float) Math.max(0, 1 - age / 7);
                    t.setColorRGBA_F(.84F - edge * .32F, .87F, 1, (float) crest * .68F * near);
                    sprite(t, f.cloud, x, y + .18 + scale * (.59 + age * .078), z, scale * (.55 + crest * .55));
                }
                double lift = Math.sin(Math.PI * age / 28);
                double swirl = scale * age * .085;
                t.setColorRGBA_F(.92F, .98F, 1, near * (float) Math.min(1, (28 - age) / 9));
                sprite(
                    t,
                    f.snow,
                    x - f.dz * swirl,
                    y + .22 + scale * lift * (.94 + f.seed * 2.8),
                    z + f.dx * swirl,
                    .135 * scale);
            }
            t.draw();
        }

        private void sprite(Tessellator t, IIcon icon, double x, double y, double z, double size) {
            if (icon == null) return;
            for (int corner = 0; corner < 4; corner++) {
                double side = corner == 0 || corner == 3 ? -size : size, up = corner < 2 ? -size : size;
                t.addVertexWithUV(
                    x + rx * side + rxy * up,
                    y + rz * up,
                    z + ryz * side + rxz * up,
                    side < 0 ? icon.getMaxU() : icon.getMinU(),
                    up < 0 ? icon.getMaxV() : icon.getMinV());
            }
        }
    }

    @com.github.bsideup.jabel.Desugar
    private record Flurry(double x, double y, double z, double dx, double dz, double start, double seed, IIcon cloud,
        IIcon snow) {}

    private IceAgeEffects() {}
}
