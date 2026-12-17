package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IItemRenderer;
import net.minecraftforge.client.MinecraftForgeClient;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

public final class LecternRenderer extends TileEntitySpecialRenderer implements IItemRenderer {

    private final CuboidModel model = new CuboidModel(
        new ResourceLocation("minecraft_" + EtFuturumAssets.LECTERN_VERSION, "models/block/lectern.json"));
    private final boolean hasAssets = Loader.isModLoaded(EtFuturumAssets.MOD_ID);
    private final LecternBook book = new LecternBook();
    private final RenderBlocks fallback = new RenderBlocks();

    public static void register() {
        LecternRenderer renderer = new LecternRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLectern.class, renderer);
        FMLCommonHandler.instance()
            .bus()
            .register(renderer.book.pages);
        MinecraftForgeClient.registerItemRenderer(Item.getItemFromBlock(ModBlocks.LECTERN), renderer);
        ((IReloadableResourceManager) Minecraft.getMinecraft()
            .getResourceManager()).registerReloadListener(renderer.model);
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        render((TileEntityLectern) tile, x, y, z, partialTicks);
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
    public void renderItem(ItemRenderType type, ItemStack item, Object... data) {
        double offset = type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY ? -.5 : 0;
        render(null, offset, offset, offset, 0);
    }

    private void render(TileEntityLectern tile, double x, double y, double z, float partialTicks) {
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + .5, y, z + .5);
            GL11.glRotatef(tile == null ? 180 : -90 * (tile.getBlockMetadata() & 3), 0, 1, 0);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthMask(true);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glCullFace(GL11.GL_BACK);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glTranslatef(-.5F, 0, -.5F);
            if (!hasAssets || !model.draw()) renderWood();
            if (tile == null || !tile.hasBook()) return;

            float time = tile.getWorldObj()
                .getTotalWorldTime() % 3600 + partialTicks;
            float lift = tile.lift(partialTicks), hover = tile.hover(partialTicks);
            // The desk is rotated about the block centre. The circle stays flat on it as the spine rises.
            GL11.glTranslatef(.5F, 1F, .395F);
            GL11.glRotatef(-22.5F, 1, 0, 0);
            float rune = tile.runeAlpha(partialTicks);
            if (rune > 0) TileEntityArcaneWorkbenchRenderer.renderRune(time * 2, .009F, rune);
            float height = .006F + .037F * hover * (1 - lift)
                + lift * .211F
                + (.003F * hover + .009F * lift) * (float) Math.sin(time * Math.PI / 30);
            GL11.glTranslatef(0, height, 0);
            GL11.glRotatef(-2 * hover - 16 * lift, 1, 0, 0);
            GL11.glRotatef(180, 0, 1, 0);
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glScalef(.00328F, .00328F, .00328F);
            book.draw(tile, 6 + 2 * hover + 3 * lift, tile.flutter(partialTicks), x * x + y * y + z * z < 36);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    // Keep the lectern usable in installations without Et Futurum or without the optional client download.
    private void renderWood() {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        plank(.0625F, .5F, 1, .125F, 1, 0);
        plank(.5F, .5F, .5F, .75F, .5F, 0);
        plank(.94F, .42F, 1, .125F, .85F, -22.5F);
    }

    private void plank(float y, float z, float width, float height, float depth, float tilt) {
        GL11.glPushMatrix();
        GL11.glTranslatef(.5F, y, z);
        GL11.glRotatef(tilt, 1, 0, 0);
        GL11.glScalef(width, height, depth);
        fallback.renderBlockAsItem(Blocks.planks, 0, 1);
        GL11.glPopMatrix();
    }
}
