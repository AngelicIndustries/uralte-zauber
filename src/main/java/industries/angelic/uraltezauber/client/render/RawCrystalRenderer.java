package industries.angelic.uraltezauber.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.client.registry.ClientRegistry;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;

public final class RawCrystalRenderer extends TileEntitySpecialRenderer {

    private final RenderBlocks blocks = new RenderBlocks();

    public static void register() {
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityRawCrystal.class, new RawCrystalRenderer());
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        Block block = tile.getBlockType();
        if (block == ModBlocks.CRYSTAL_FLOWER) return;
        int stage = ((TileEntityRawCrystal) tile).stage();
        boolean loose = block == ModBlocks.RAW_CRYSTAL;
        if (!loose && stage < 0) return;
        GL11.glPushMatrix();
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT
                | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_POLYGON_BIT);
        try {
            GL11.glColor4f(1, 1, 1, 1);
            if (loose) {
                bindTexture(TextureMap.locationItemsTexture);
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                GL11.glTranslated(x + .5, y - .04, z + .5);
                GL11.glRotatef(35, 0, 1, 0);
                GL11.glScalef(.72F, .72F, .72F);
                GL11.glTranslatef(-.5F, 0, .09F);
                renderIcon(ModItems.MAGIC_CRYSTAL.getIconFromDamage(tile.getBlockMetadata() & 7));
            }
            if (stage < 0) return;
            // Draw from saved depletion, independent of the player's temporary mining overlay.
            bindTexture(TextureMap.locationBlocksTexture);
            IIcon cracks = Minecraft.getMinecraft()
                .getTextureMapBlocks()
                .getAtlasSprite("destroy_stage_" + stage);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            if (loose) {
                // The cracks must stop at the edges of transparent sprites.
                GL11.glDepthFunc(GL11.GL_EQUAL);
            } else {
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-3, -3);
            }
            if (loose) renderIcon(cracks);
            else {
                Tessellator tess = Tessellator.instance;
                blocks.blockAccess = tile.getWorldObj();
                tess.startDrawingQuads();
                tess.setTranslation(x - tile.xCoord, y - tile.yCoord, z - tile.zCoord);
                tess.disableColor();
                try {
                    blocks.renderBlockUsingTexture(block, tile.xCoord, tile.yCoord, tile.zCoord, cracks);
                } finally {
                    tess.draw();
                    tess.setTranslation(0, 0, 0);
                    blocks.blockAccess = null;
                }
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void renderIcon(IIcon icon) {
        ItemRenderer.renderItemIn2D(
            Tessellator.instance,
            icon.getMaxU(),
            icon.getMinV(),
            icon.getMinU(),
            icon.getMaxV(),
            icon.getIconWidth(),
            icon.getIconHeight(),
            .18F);
    }
}
