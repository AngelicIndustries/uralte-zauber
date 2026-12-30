package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.entity.EntityLightningArcFX;
import industries.angelic.uraltezauber.client.render.FirebombShockwaves;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** The trap's edge closes on the creature that broke the seal. */
@SideOnly(Side.CLIENT)
public final class SigilEffects {

    static void strike(World world, ResourceLocation spell, Vec3 centre, Vec3 hit, float radius) {
        Minecraft mc = Minecraft.getMinecraft();
        if (SpellIds.LIGHTNING_SIGIL.equals(spell)) {
            int count = Math.round(2.5F * radius);
            double start = world.rand.nextDouble() * 2 * Math.PI;
            for (int i = 0; i < count; i++) {
                double a = start + i * 2 * Math.PI / count;
                Vec3 foot = centre.addVector(.92 * radius * Math.cos(a), .07, .92 * radius * Math.sin(a));
                var bolt = new EntityLightningArcFX(world, foot, hit, null, null, foot.distanceTo(hit), spell);
                bolt.widthScale = .65F + radius * .42F;
                world.spawnEntityInWorld(bolt);
                var sparks = MagicMissileEffects.randomLightningAnimation(world.rand);
                if (sparks[0] != null) mc.effectRenderer.addEffect(
                    new EntityMagicSparkFX(world, foot.xCoord, foot.yCoord, foot.zCoord, sparks)
                        .scale(1 + .5F * radius));
            }
        } else {
            mc.effectRenderer
                .addEffect(new ClosingSeal(world, centre, hit, radius, SpellIds.FROST_SIGIL.equals(spell)));
        }
    }

    /** Combustion alone pushes outward. Keep the ordinary explosion and scatter embers across its smoke. */
    public static void blast(World world, double x, double y, double z, double strength) {
        if (world == null || !(strength > 0)) return;
        float size = (float) Math.min(strength, 6);
        FirebombShockwaves.spawn(world, x, y + .18, z, size / 2);
        Minecraft mc = Minecraft.getMinecraft();
        int count = Math.max(6, (int) (12 * size) >> mc.gameSettings.particleSetting);
        for (int i = 0; i < count; i++) {
            double angle = i * 2.399963;
            double speed = size * (.13 + .13 * world.rand.nextFloat());
            var fire = FlameRayEffects.randomFlameAnimation(world);
            if (fire == null) break;
            mc.effectRenderer.addEffect(
                new EntityMagicFlameFX(
                    world,
                    x + Math.cos(angle) * size * .38,
                    y + .25,
                    z + Math.sin(angle) * size * .38,
                    Math.cos(angle) * speed,
                    .085 + world.rand.nextFloat() * size * .165,
                    Math.sin(angle) * speed,
                    fire,
                    8 + world.rand.nextInt(6),
                    1.5F + size * .52F,
                    false));
        }
    }

    private static final class ClosingSeal extends EntityFX {

        private final double radius, phase, dx, dy, dz;
        private final boolean frost;
        private final int count;

        ClosingSeal(World world, Vec3 centre, Vec3 hit, float radius, boolean frost) {
            super(world, centre.xCoord, centre.yCoord, centre.zCoord);
            this.frost = frost;
            this.radius = radius;
            dx = hit.xCoord - posX;
            dy = hit.yCoord - posY;
            dz = hit.zCoord - posZ;
            phase = rand.nextDouble() * 2 * Math.PI;
            count = Math
                .max(8, Math.round(radius * (frost ? 9 : 23)) >> Minecraft.getMinecraft().gameSettings.particleSetting);
            particleMaxAge = 13;
            boundingBox.setBounds(posX - radius, posY, posZ - radius, posX + radius, posY + dy + 2, posZ + radius);
        }

        @Override
        public int getFXLayer() {
            return 1;
        }

        @Override
        public void onUpdate() {
            if (++particleAge >= particleMaxAge) setDead();
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
            double age = particleAge + partial;
            double x = posX - interpPosX, y = posY - interpPosY + .06, z = posZ - interpPosZ;
            t.setBrightness(0xf000f0);
            for (int i = 0; i < count; i++) {
                double seed = (phase + i * .618034) % 1;
                double life = Math.max(0, (age - seed * 2) / (particleMaxAge - seed * 2));
                double advance = Math.min(1, life * (1.35 + .45 * seed));
                double close = advance * advance * (3 - 2 * advance);
                // Keep the tips apart as they rise. Beyond the crest the frost splinters away.
                if (frost) close *= .52 + .42 * seed;
                double a = phase + 2 * Math.PI * i / count + (frost ? 0 : close * 1.28);
                double ox = Math.cos(a) * radius * (.8 + .18 * seed), oz = Math.sin(a) * radius * (.8 + .18 * seed);
                double px = x + ox + (dx - ox) * close, pz = z + oz + (dz - oz) * close;
                double height = Math.sin(life * Math.PI) * (.28 + .52 * seed) * radius;
                double py = y + dy * close + height;
                float alpha = (float) Math.min(1, (1 - life) * 3);
                double size = (.10 + .08 * radius) * (.7 + seed * .65);
                IIcon icon;
                if (frost) {
                    double foot = .56 * close;
                    shard(
                        t,
                        x + ox + (dx - ox) * foot,
                        y,
                        z + oz + (dz - oz) * foot,
                        px,
                        py,
                        pz,
                        size * (1 - life) * 1.25,
                        rx,
                        ryz,
                        alpha);
                    icon = ReadySpellParticles.snowIcon(i);
                    double drift = Math.max(0, life - .42);
                    px += drift * ox;
                    pz += drift * oz;
                    py += drift * seed;
                    size *= .61;
                } else {
                    icon = ReadySpellParticles.flameIcon(i, (int) (life * ReadySpellParticles.flameFrameCount()));
                    size *= 1.6;
                    py += life * life * (.5 + seed);
                }
                if (icon == null) continue;
                t.setColorRGBA_F(1, 1, 1, alpha);
                for (int corner = 0; corner < 4; corner++) {
                    double side = corner < 2 ? -size : size, up = corner == 0 || corner == 3 ? -size : size;
                    t.addVertexWithUV(
                        px + rx * side + rxy * up,
                        py + rz * up,
                        pz + ryz * side + rxz * up,
                        side < 0 ? icon.getMaxU() : icon.getMinU(),
                        up < 0 ? icon.getMaxV() : icon.getMinV());
                }
            }
        }

        private static void shard(Tessellator t, double x, double y, double z, double tx, double ty, double tz,
            double width, float rx, float ryz, float alpha) {
            var white = Blocks.snow.getIcon(1, 0);
            double u = white.getInterpolatedU(8), v = white.getInterpolatedV(8);
            double mx = x + (tx - x) * .32, my = y + (ty - y) * .32, mz = z + (tz - z) * .32;
            t.setColorRGBA_F(.08F, .34F, .87F, alpha * .34F);
            t.addVertexWithUV(x, y, z, u, v);
            t.setColorRGBA_F(.21F, .77F, 1, alpha);
            t.addVertexWithUV(mx - rx * width, my, mz - ryz * width, u, v);
            t.setColorRGBA_F(.88F, 1, 1, alpha);
            t.addVertexWithUV(tx, ty, tz, u, v);
            t.setColorRGBA_F(.18F, .5F, 1, alpha);
            t.addVertexWithUV(mx + rx * width, my, mz + ryz * width, u, v);
        }
    }

    private SigilEffects() {}
}
