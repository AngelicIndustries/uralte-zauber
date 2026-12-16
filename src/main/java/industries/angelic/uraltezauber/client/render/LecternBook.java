package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.shader.Framebuffer;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

/** An open binding in page coordinates. Each board, page block and moving leaf has its own thickness. */
final class LecternBook {

    private static final int GOLD = 0xD7A447, EDGE = 0xD1AE7D, PAPER = 0xFFEFCA;
    private static final int[] RIBBONS = { 0xAB453C, 0x438077, 0x785D9B, 0x455E89 };
    final LecternPages pages = new LecternPages();

    void draw(TileEntityLectern tile, float angle, float flutter, boolean detail) {
        boolean diary = tile.hasJournal();
        boolean shadow = ShaderPackCompatibility.isShadowPass();
        boolean bake = !shadow && detail
            && ShaderPackCompatibility.isShaderPackActive()
            && OpenGlHelper.isFramebufferEnabled();
        Framebuffer paper = bake ? pages.request(tile) : null;
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glScalef(1, 1, -1);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        int leather = diary ? 0x412840 : 0x61291F;
        Tessellator.instance.startDrawingQuads();
        box(-6, -90, 0, 6, 90, 12, leather);
        Tessellator.instance.draw();
        for (int side = -1; side <= 1; side += 2) {
            GL11.glPushMatrix();
            try {
                GL11.glRotatef(-side * angle, 0, 1, 0);
                GL11.glDisable(GL11.GL_TEXTURE_2D);
                GL11.glDisable(GL11.GL_BLEND);
                GL11.glDepthMask(true);
                Tessellator.instance.startDrawingQuads();
                binding(side, leather, diary, detail);
                Tessellator.instance.draw();
                // The printed face moves with its leaf. Its underside always clears the bound sheets.
                GL11.glTranslatef(0, 0, 15);
                GL11.glRotatef(-side * Math.max(0, side * flutter), 0, 1, 0);
                Tessellator.instance.startDrawingQuads();
                box(side * 3, -82, 0, side * 136, 82, 1, PAPER);
                Tessellator.instance.draw();
                GL11.glTranslatef(side < 0 ? -144 : 0, -90, 1.3F);
                GL11.glEnable(GL11.GL_TEXTURE_2D);
                GL11.glColor4f(1, 1, 1, 1);
                if (shadow) continue;
                if (paper != null) {
                    LecternPages.drawLeaf(paper, side > 0);
                } else {
                    // While the first spread is being printed, show the illustrated paper without loose glyphs.
                    GL11.glDepthMask(false);
                    pages.printLeaf(tile, side > 0, detail && !bake);
                }
            } finally {
                GL11.glPopMatrix();
            }
        }
    }

    private static void binding(int s, int leather, boolean diary, boolean detail) {
        box(0, -90, 0, s * 144, 90, 5, leather);
        if (detail) {
            for (int corner : new int[] { -1, 1 }) {
                box(s * 129, corner * 84, -.4F, s * 145, corner * 91, 6, GOLD);
                box(s * 139, corner * 74, -.4F, s * 145, corner * 84, 6, GOLD);
            }
            if (diary && s > 0) {
                for (int i = 0; i < RIBBONS.length; i++) {
                    box(132, -67 + i * 24, 9, 158, -50 + i * 24, 10, RIBBONS[i]);
                }
            }
        }
        box(s * 3, -82, 5, s * 135, 82, 14, EDGE);
        if (detail) {
            for (int z = 6; z < 14; z += 3) {
                box(s * 4, -82.5F, z, s * 135.5F, 82.5F, z + 1, 0xF3DBAA);
            }
        }
    }

    private static void box(float x, float y, float z, float X, float Y, float Z, int colour) {
        Tessellator t = Tessellator.instance;
        t.setColorOpaque_I(colour);
        t.addVertex(x, y, Z);
        t.addVertex(X, y, Z);
        t.addVertex(X, Y, Z);
        t.addVertex(x, Y, Z);
        tint(t, colour, .83F);
        t.addVertex(x, y, z);
        t.addVertex(x, y, Z);
        t.addVertex(X, y, Z);
        t.addVertex(X, y, z);
        t.addVertex(x, Y, z);
        t.addVertex(x, Y, Z);
        t.addVertex(X, Y, Z);
        t.addVertex(X, Y, z);
        tint(t, colour, .72F);
        t.addVertex(x, y, z);
        t.addVertex(x, y, Z);
        t.addVertex(x, Y, Z);
        t.addVertex(x, Y, z);
        t.addVertex(X, y, z);
        t.addVertex(X, y, Z);
        t.addVertex(X, Y, Z);
        t.addVertex(X, Y, z);
        t.addVertex(x, y, z);
        t.addVertex(X, y, z);
        t.addVertex(X, Y, z);
        t.addVertex(x, Y, z);
    }

    private static void tint(Tessellator t, int rgb, float scale) {
        t.setColorOpaque_F((rgb >> 16 & 255) * scale / 255, (rgb >> 8 & 255) * scale / 255, (rgb & 255) * scale / 255);
    }
}
