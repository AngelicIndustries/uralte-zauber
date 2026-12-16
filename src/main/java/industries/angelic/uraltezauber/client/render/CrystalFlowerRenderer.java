package industries.angelic.uraltezauber.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/** Bend the two crossed planes of the flower itself, leaving the root planted. */
public final class CrystalFlowerRenderer {

    private static final double STEM = 6 / 16.0;

    private CrystalFlowerRenderer() {}

    public static void render(IBlockAccess world, int x, int y, int z, Block block, float wilt) {
        Tessellator tess = Tessellator.instance;
        tess.setBrightness(block.getMixedBrightnessForBlock(world, x, y, z));
        tess.setColorOpaque_F(1 - .22F * wilt, 1 - .56F * wilt, 1 - .73F * wilt);
        IIcon icon = block.getIcon(0, 0);
        // The stem bows a little, then the blossom tips past horizontal as the last mana leaves.
        double angle = 1.87 * wilt;
        double sin = Math.sin(angle), cos = Math.cos(angle);
        double dx = ((x * 31 + z) & 1) == 0 ? .8 : -.8;
        double dz = ((z * 17 - x) & 2) == 0 ? .6 : -.6;
        double scale = 1 - .35 * wilt;
        double length = (1 - STEM) * (1 - .3 * wilt);
        double midV = icon.getInterpolatedV((1 - STEM) * 16);
        double neckX = x + .5 + dx * .11 * wilt;
        double neckY = y + STEM - .08 * wilt;
        double neckZ = z + .5 + dz * .11 * wilt;
        double topX = neckX + dx * sin * length;
        double topY = neckY + cos * length;
        double topZ = neckZ + dz * sin * length;
        double left = icon.getMinU(), right = icon.getMaxU();
        for (int face = 0; face < 4; face++) {
            double u = face < 2 ? -.45 : .45;
            double v = face % 2 == 0 ? -.45 : .45;
            double along = (dx * u + dz * v) * scale;
            double across = (dx * v - dz * u) * scale;
            double offsetX = dx * along * cos - dz * across;
            double offsetZ = dz * along * cos + dx * across;
            double offsetY = -along * sin;
            // Keep the lower leaves upright. The bloom pivots just above the last pixel of the stem.
            tess.addVertexWithUV(neckX + u, neckY, neckZ + v, left, midV);
            tess.addVertexWithUV(x + .5 + u, y, z + .5 + v, left, icon.getMaxV());
            tess.addVertexWithUV(x + .5 - u, y, z + .5 - v, right, icon.getMaxV());
            tess.addVertexWithUV(neckX - u, neckY, neckZ - v, right, midV);

            tess.addVertexWithUV(topX + offsetX, topY + offsetY, topZ + offsetZ, left, icon.getMinV());
            tess.addVertexWithUV(neckX + offsetX, neckY + offsetY, neckZ + offsetZ, left, midV);
            tess.addVertexWithUV(neckX - offsetX, neckY - offsetY, neckZ - offsetZ, right, midV);
            tess.addVertexWithUV(topX - offsetX, topY - offsetY, topZ - offsetZ, right, icon.getMinV());
        }
    }
}
