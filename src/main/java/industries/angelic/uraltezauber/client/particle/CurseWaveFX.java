package industries.angelic.uraltezauber.client.particle;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.common.block.ModBlocks;

/** A single batch for the whole cast. The moving crest is visual only; both curses hit immediately. */
final class CurseWaveFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private final boolean forest;
    private final double power;
    private final List<Patch> patches = new ArrayList<>();
    private float rx, rz, ryz, rxy, rxz;

    CurseWaveFX(World world, double x, double y, double z, double radius, boolean forest) {
        super(world, x, y, z);
        this.forest = forest;
        power = Math.min(1, radius / 16);
        particleMaxAge = 32;
        noClip = true;
        ignoreFrustumCheck = true;
        boundingBox.setBounds(x - radius, y - 3, z - radius, x + radius, y + 6, z + radius);
        int count = samples(radius, Minecraft.getMinecraft().gameSettings.particleSetting);
        double phase = rand.nextDouble() * Math.PI * 2;
        int arms = 5 + (int) (power * 6);
        var leaves = SnareEffects.leafIcons();
        for (int i = 0; i < count; i++) {
            double fraction = Math.sqrt((i + 1.0) / count);
            // Plague curls like the spiral in its icon. Break up the arms with drifting outliers.
            double scatter = rand.nextGaussian() * (i % 4 == 0 ? .35 : .06);
            double angle = phase + scatter + (forest ? i * 2.399963 : i * Math.PI * 2 / arms + fraction * 2.4);
            double distance = radius * (.14 + .86 * fraction);
            double dx = Math.cos(angle), dz = Math.sin(angle);
            double px = x + distance * dx, pz = z + distance * dz;
            double ground = ground(world, px, y, pz);
            IIcon icon = forest ? leaves[rand.nextInt(leaves.length)] : SmokeBombEffects.randomCloudIcon(world);
            double arrival = arrival(radius, fraction) * (.92 + rand.nextDouble() * .08);
            patches.add(new Patch(px, ground, pz, dx, dz, arrival, rand.nextDouble(), icon));
        }
    }

    static int samples(double radius, int setting) {
        return Math.max(32, (int) Math.min(560, 2.3 * radius * radius + 12 * radius) >> setting);
    }

    static double arrival(double radius, double fraction) {
        return (4 + 6 * Math.min(1, radius / 16)) * fraction;
    }

    private static double ground(World world, double x, double y, double z) {
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        if (!world.blockExists(bx, by, bz)) return Double.NaN;
        for (int row = by + 1; row >= by - 3; row--) {
            var block = world.getBlock(bx, row, bz);
            if (!block.getMaterial()
                .blocksMovement()) continue;
            block.setBlockBoundsBasedOnState(world, bx, row, bz);
            var bounds = block.getCollisionBoundingBoxFromPool(world, bx, row, bz);
            if (bounds != null && x >= bounds.minX && x <= bounds.maxX && z >= bounds.minZ && z <= bounds.maxZ)
                return bounds.maxY;
        }
        return Double.NaN;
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
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (var p : patches) {
            double age = particleAge + partial - p.arrival;
            if (age <= 0 || age >= 22) continue;
            double x = p.x - RenderManager.renderPosX, z = p.z - RenderManager.renderPosZ;
            double y = (Double.isNaN(p.ground) ? posY : p.ground) - RenderManager.renderPosY;
            // Keep the foreground readable as the crest passes the camera.
            float fade = (float) (Math.min(1, (22 - age) / 9) * Math.min(1, (x * x + z * z) * .33));
            if (forest) thorns(t, p, x, y, z, age, fade);
            else shadow(t, p, x, y, z, age, fade);
        }
        t.draw();
    }

    private void thorns(Tessellator t, Patch p, double x, double y, double z, double age, float fade) {
        double scale = (.45 + power * .55) * (.68 + .6 * p.seed);
        double burst = Math.min(1, age / 3);
        double height = scale * (.52 + p.seed * .71) * Math.min(burst, Math.max(0, (17 - age) / 9));
        double lean = (.19 + p.seed * .3) * height;
        if (!Double.isNaN(p.ground) && age < 17) {
            int stage = (int) (7 * Math.min(1, age / 2));
            float light = (float) Math.max(0, 1 - age / 6);
            for (int half = 0; half < 2; half++) {
                var icon = ModBlocks.THORNS.getIcon(0, stage + half * 8);
                t.setColorRGBA_F(.64F + light * .36F, .7F + light * .3F, .52F, fade);
                for (int corner = 0; corner < 4; corner++) {
                    double side = (corner == 0 || corner == 3 ? -.5 : .5) * scale;
                    int up = corner < 2 ? 0 : 1;
                    t.addVertexWithUV(
                        x + rx * side + p.dx * lean * (up + half),
                        y + height * (up + half),
                        z + ryz * side + p.dz * lean * (up + half),
                        side < 0 ? icon.getMinU() : icon.getMaxU(),
                        up == 0 ? icon.getMaxV() : icon.getMinV());
                }
            }
        }
        double lift = Math.sin(Math.PI * age / 22);
        double drift = scale * Math.sin(age * .36 + p.seed * 6);
        t.setColorRGBA_F(.32F + .62F * (float) p.seed, .74F + .26F * (float) p.seed, .09F, fade);
        sprite(
            t,
            p.icon,
            x + p.dx * lean - p.dz * drift,
            y + scale * (burst + 1.9 * lift),
            z + p.dz * lean + p.dx * drift,
            .18 * scale);
    }

    private void shadow(Tessellator t, Patch p, double x, double y, double z, double age, float fade) {
        double lift = Math.min(1, age / 3);
        double scale = (.48 + power * .65) * (.65 + .65 * p.seed);
        double swirl = scale * age * .085;
        x -= p.dz * swirl;
        z += p.dx * swirl;
        // Lift the smoke out of the floor as it opens, so the ground never slices through its middle.
        y += scale * (.75 * lift + p.seed * age * .046);
        double size = scale * lift * (1.15 - age * .022);
        fade *= Math.min(1, (22 - age) / 19);
        float red = (float) (.4 * Math.max(0, 1 - age / 6));
        t.setColorRGBA_F(.045F + red, .01F, .085F + red * .55F, .73F * fade);
        sprite(t, p.icon, x, y, z, size);
        if (p.seed < .7) return;
        t.setColorRGBA_F(.84F, .25F, .65F, .5F * fade);
        sprite(t, p.icon, x + p.dx * size * .57, y + size * .45, z + p.dz * size * .57, size * .15);
    }

    private void sprite(Tessellator t, IIcon icon, double x, double y, double z, double size) {
        if (icon == null || x * x + y * y + z * z < size * size) return;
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

    @com.github.bsideup.jabel.Desugar
    private record Patch(double x, double ground, double z, double dx, double dz, double arrival, double seed,
        IIcon icon) {}
}
