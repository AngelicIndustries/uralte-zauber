package industries.angelic.uraltezauber.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.client.registry.ClientRegistry;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.tile.TileEntityManaWell;

/** Vanilla renders the masonry. Two slices of the same gem meet at the current waterline. */
public final class ManaWellRenderer extends TileEntitySpecialRenderer
    implements IItemRenderer, IResourceManagerReloadListener {

    private static final ResourceLocation SAPPHIRE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/well/block_gem_sapphire_2.png");
    private static final ResourceLocation GEM = new ResourceLocation(UralteZauber.MODID, "dynamic/mana_well");
    private static final int FRAMES = 32;
    private final RenderBlocks blocks = new RenderBlocks();
    private boolean loaded;

    public static void register() {
        ManaWellRenderer renderer = new ManaWellRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityManaWell.class, renderer);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.MANA_WELL), renderer);
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(renderer);
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        Minecraft mc = Minecraft.getMinecraft();
        if (loaded) mc.getTextureManager()
            .deleteTexture(GEM);
        loaded = false;
        try (InputStream in = resources.getResource(SAPPHIRE)
            .getInputStream()) {
            BufferedImage source = ImageIO.read(in);
            if (source == null) return;
            int n = source.getWidth();
            if (source.getHeight() != n) return;
            DynamicTexture sheet = new DynamicTexture(n, n * FRAMES);
            int[] pixels = sheet.getTextureData();
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                int argb = source.getRGB(x, y);
                // Malcolm Riley's blue facets stand apart from the neutral stone surround.
                if ((argb & 255) - (argb >> 16 & 255) < 20 || (argb >>> 24) == 0) continue;
                double u = (x + .5) / n, v = (y + .5) / n;
                double light = (argb >> 8 & 255) / 255.0;
                int pink = 0xf593c6, gold = 0xffd57f, blue = 0xa68bff, mint = 0x72ffe3;
                int colour = mix(mix(pink, blue, u), mix(gold, mint, u), v);
                colour = mix(colour, u + v < 1 ? (u > v ? pink : gold) : (u > v ? blue : mint), .68);
                int facet = mix(0x302244, colour, .22 + .78 * light);
                facet = mix(facet, 0xffffff, .82 * light * light);
                // Frame zero is the unlit, motionless crystal. The rest carry a soft diagonal glint.
                pixels[y * n + x] = mix(0x171526, 0x575068, light);
                for (int frame = 1; frame < FRAMES; frame++) {
                    double d = u + .6 * v + .45 - frame * .081;
                    double glint = Math.max(0, 1 - Math.abs(d) * 5);
                    pixels[frame * n * n + y * n + x] = mix(facet, 0xfffaff, .75 * glint * glint);
                }
            }
            sheet.updateDynamicTexture();
            loaded = mc.getTextureManager()
                .loadTexture(GEM, sheet);
        } catch (IOException e) {
            UralteZauber.LOG.warn("Cannot load the mana well gemstone", e);
        }
    }

    private static int mix(int a, int b, double t) {
        int rgb = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            rgb |= (int) ((a >> shift & 255) * (1 - t) + (b >> shift & 255) * t) << shift;
        }
        return rgb;
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        TileEntityManaWell well = (TileEntityManaWell) tile;
        int frame = 1 + (int) (well.getWorldObj()
            .getTotalWorldTime() % (FRAMES - 1));
        draw(x + .5, y + .5, z + .5, well.fraction(), frame, false);
    }

    @Override
    public boolean handleRenderType(ItemStack item, ItemRenderType type) {
        return true;
    }

    @Override
    public boolean shouldUseRenderHelper(ItemRenderType type, ItemStack item, ItemRendererHelper helper) {
        return true;
    }

    @Override
    public void renderItem(ItemRenderType type, ItemStack stack, Object... data) {
        double centre = type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY ? 0 : .5;
        draw(centre, centre, centre, 1, 1, true);
    }

    private void draw(double x, double y, double z, double fill, int frame, boolean item) {
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_TEXTURE_BIT);
        try {
            GL11.glTranslated(x, y, z);
            GL11.glColor4f(1, 1, 1, 1);
            if (item) {
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(TextureMap.locationBlocksTexture);
                blocks.renderBlockAsItem(Blocks.stonebrick, 0, 1);
            }
            if (!loaded) return;
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(GEM);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            Tessellator tess = Tessellator.instance;
            tess.startDrawingQuads();
            for (int side = 0; side < 4; side++) {
                if (fill < 1) face(tess, side, fill, 1, 0);
                if (fill > 0) face(tess, side, 0, fill, frame);
            }
            tess.draw();
        } finally {
            GL11.glPopAttrib();
            GL11.glPopMatrix();
        }
    }

    private static void face(Tessellator t, int side, double low, double high, int frame) {
        int dx = side == 1 ? 1 : side == 3 ? -1 : 0;
        int dz = side == 0 ? 1 : side == 2 ? -1 : 0;
        double x = dx * .501, z = dz * .501;
        double bottom = (frame + 1 - low) / FRAMES, top = (frame + 1 - high) / FRAMES;
        t.setBrightness(frame == 0 ? 0x800080 : 0xf000f0);
        t.addVertexWithUV(x - dz * .5, low - .5, z + dx * .5, 0, bottom);
        t.addVertexWithUV(x + dz * .5, low - .5, z - dx * .5, 1, bottom);
        t.addVertexWithUV(x + dz * .5, high - .5, z - dx * .5, 1, top);
        t.addVertexWithUV(x - dz * .5, high - .5, z + dx * .5, 0, top);
    }
}
