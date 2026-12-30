package industries.angelic.uraltezauber.client.particle;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.common.block.ModBlocks;

/** Frost grows up new walls or branches out over the thin layer left by Permafrost. */
final class IceFormationFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private final boolean wall;
    private final double radius;
    private final List<Cell> cells = new ArrayList<>();

    static void spawn(double x, double y, double z, double radius, boolean wall) {
        var mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || !(radius > 0 && radius <= 8)) return;
        mc.effectRenderer.addEffect(new IceFormationFX(mc.theWorld, x, y, z, radius, wall));
    }

    private IceFormationFX(World world, double x, double y, double z, double radius, boolean wall) {
        super(world, x, y, z);
        this.wall = wall;
        this.radius = radius;
        particleMaxAge = 29;
        ignoreFrustumCheck = true;
        boundingBox.setBounds(x - radius, y - radius, z - radius, x + radius, y + radius + 1, z + radius);
    }

    @Override
    public void onUpdate() {
        if (++particleAge >= particleMaxAge) setDead();
        // The effect may arrive a tick before the vanilla block updates.
        if (!cells.isEmpty() || particleAge > 5) return;
        int bound = wall ? 0 : (int) radius;
        int cx = MathHelper.floor_double(posX), cy = MathHelper.floor_double(posY), cz = MathHelper.floor_double(posZ);
        for (int dx = -bound; dx <= bound; dx++)
            for (int dz = -bound; dz <= bound; dz++) for (int dy = -bound; dy <= bound; dy++) {
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance > radius || !matches(cx + dx, cy + dy, cz + dz)) continue;
                double delay = wall && matches(cx, cy - 1, cz) ? 5 : distance;
                cells.add(new Cell(cx + dx, cy + dy, cz + dz, particleAge + delay, rand.nextDouble()));
            }
    }

    private boolean matches(int x, int y, int z) {
        return worldObj.blockExists(x, y, z)
            && worldObj.getBlock(x, y, z) == (wall ? ModBlocks.DRY_FROSTED_ICE : ModBlocks.PERMAFROST);
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public void renderDeferred(Entity entity, float partial) {
        if (cells.isEmpty()) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_POLYGON_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1, -1);
            var t = Tessellator.instance;
            t.startDrawingQuads();
            for (var cell : cells) {
                double age = particleAge + partial - cell.start;
                if (age < 0 || age > 16 || !matches(cell.x, cell.y, cell.z)) continue;
                double x = cell.x + .5 - RenderManager.renderPosX, y = cell.y - RenderManager.renderPosY,
                    z = cell.z + .5 - RenderManager.renderPosZ;
                float fade = (float) Math.min(1, (16 - age) / 7);
                if (wall) wall(t, x, y, z, age, fade, cell.seed);
                else frost(t, x, y + .022, z, age, fade, cell.seed);
            }
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private static void wall(Tessellator t, double x, double y, double z, double age, float fade, double seed) {
        for (int side = 0; side < 4; side++) {
            int dx = side == 0 ? 1 : side == 2 ? -1 : 0, dz = side == 1 ? 1 : side == 3 ? -1 : 0;
            for (int i = 0; i < 12; i++) {
                double left = i / 12.0 - .5, right = left + 1.0 / 12;
                for (int corner = 0; corner < 4; corner++) {
                    boolean top = corner >= 2;
                    double u = corner == 0 || corner == 3 ? left : right;
                    double crest = Math.max(
                        0,
                        Math.min(
                            1,
                            age / 7 + .11 * Math.sin(u * 28 + seed * 6) + .13 * Math.cos(u * 11 - seed * 8) - .06));
                    if (top) t.setColorRGBA_F(.76F, .97F, 1, .96F * fade);
                    else t.setColorRGBA_F(.13F, .43F, .87F, .22F * fade);
                    t.addVertex(x + dx * .504 - dz * u, y + (top ? crest : 0), z + dz * .504 + dx * u);
                }
            }
        }
    }

    private static void frost(Tessellator t, double x, double y, double z, double age, float fade, double seed) {
        double reach = .49 * Math.min(1, age / 7);
        for (int i = 0; i < 6; i++) {
            double angle = seed + Math.PI * i / 3;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            vein(t, x, y, z, dx, dz, reach, .038, fade);
            for (int j = 1; j <= 2; j++) {
                double r = j * .13;
                if (reach <= r) break;
                for (int sign = -1; sign <= 1; sign += 2) {
                    vein(
                        t,
                        x + dx * r,
                        y,
                        z + dz * r,
                        dx * .5 - sign * dz * .866,
                        dz * .5 + sign * dx * .866,
                        (reach - r) * .62,
                        .022,
                        fade);
                }
            }
        }
    }

    private static void vein(Tessellator t, double x, double y, double z, double dx, double dz, double length,
        double width, float fade) {
        t.setColorRGBA_F(.35F, .88F, 1, .86F * fade);
        t.addVertex(x + dz * width, y, z - dx * width);
        t.addVertex(x - dz * width, y, z + dx * width);
        t.setColorRGBA_F(.94F, 1, 1, fade);
        t.addVertex(x + dx * length - dz * .009, y, z + dz * length + dx * .009);
        t.addVertex(x + dx * length + dz * .009, y, z + dz * length - dx * .009);
    }

    @com.github.bsideup.jabel.Desugar
    private record Cell(int x, int y, int z, double start, double seed) {}
}
