package industries.angelic.uraltezauber.client.particle;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Chips of the surface tossed up by the moving edge, even when terrain damage is disabled. */
final class EntityQuakeDebrisFX extends EntityDiggingFX {

    private static final int[][] FACES = { { 0, 4, 6, 2 }, { 5, 1, 3, 7 }, { 0, 1, 5, 4 }, { 6, 7, 3, 2 },
        { 1, 0, 2, 3 }, { 4, 5, 7, 6 } };

    private final double size, spin;

    static void emit(World world, double cx, double cy, double cz, double radius, double range) {
        var mc = Minecraft.getMinecraft();
        int by = MathHelper.floor_double(cy - .5);
        double strength = Math.min(1, range / 20);
        int count = samples(radius, mc.gameSettings.particleSetting);
        double phase = world.rand.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double angle = phase + (i + world.rand.nextDouble() * .8) * Math.PI * 2 / count;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            // When the server has already lifted this block, sample the next one along the wave.
            for (int step = 0; step < 2; step++) {
                double x = cx + dx * (radius + step * .8);
                double z = cz + dz * (radius + step * .8);
                int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z);
                if (!world.blockExists(bx, by, bz)) break;
                Block block = world.getBlock(bx, by, bz);
                if (block.isAir(world, bx, by, bz)) continue;
                if (!block.isNormalCube() || world.getBlock(bx, by + 1, bz)
                    .isNormalCube()) break;
                mc.effectRenderer.addEffect(new EntityQuakeDebrisFX(world, strength, block, bx, by, bz, x, z, dx, dz));
                break;
            }
        }
    }

    static int samples(double radius, int setting) {
        int full = Math.min(48, Math.max(8, (int) Math.ceil(radius * 2.4)));
        return full >> Math.min(2, Math.max(0, setting));
    }

    private EntityQuakeDebrisFX(World world, double strength, Block block, int bx, int by, int bz, double x, double z,
        double dx, double dz) {
        super(world, x, by + 1.05, z, 0, 0, 0, block, world.getBlockMetadata(bx, by, bz));
        applyColourMultiplier(bx, by, bz);
        double speed = .06 + rand.nextDouble() * .14;
        motionX = dx * speed;
        motionZ = dz * speed;
        motionY = (.18 + .22 * rand.nextDouble()) * (.85 + .45 * strength);
        size = (.06 + .19 * rand.nextDouble()) * (.85 + .35 * strength);
        spin = (rand.nextBoolean() ? 1 : -1) * (.15 + .32 * rand.nextDouble());
        particleGravity = 1.4F;
        particleMaxAge = 18;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (onGround) setDead();
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
        if (particleIcon == null) return;
        double x = prevPosX + (posX - prevPosX) * partial - interpPosX;
        double y = prevPosY + (posY - prevPosY) * partial - interpPosY;
        double z = prevPosZ + (posZ - prevPosZ) * partial - interpPosZ;
        double angle = (particleAge + partial) * spin, c = Math.cos(angle), s = Math.sin(angle);
        double half = size * Math.min(1, Math.max(0, (particleMaxAge - particleAge - partial) / 4));
        double u = particleTextureJitterX * 4, v = particleTextureJitterY * 4;
        for (int face = 0; face < FACES.length; face++) {
            double normalY = face < 2 ? 0 : face < 4 ? c : -s;
            float light = (float) (.9 + .38 * (face % 2 == 0 ? -normalY : normalY));
            t.setColorOpaque_F(light * particleRed, light * particleGreen, light * particleBlue);
            for (int i = 0; i < 4; i++) {
                int vertex = FACES[face][i];
                double a = (vertex & 1) == 0 ? -half : half;
                double b = ((vertex & 2) == 0 ? -.7 : .7) * half;
                double d = (vertex & 4) == 0 ? -half : half;
                t.addVertexWithUV(
                    x + a,
                    y + b * c - d * s,
                    z + b * s + d * c,
                    particleIcon.getInterpolatedU(u + (i == 1 || i == 2 ? 4 : 0)),
                    particleIcon.getInterpolatedV(v + (i >= 2 ? 4 : 0)));
            }
        }
    }
}
