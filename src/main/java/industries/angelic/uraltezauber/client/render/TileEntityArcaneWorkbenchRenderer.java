package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.workbench.ArcaneWorkbenchItem;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;

@SideOnly(Side.CLIENT)
public final class TileEntityArcaneWorkbenchRenderer extends TileEntitySpecialRenderer {

    private static final float BOOK_ORBIT_RADIUS = 0.58f;
    private static final float BOOK_SCALE = 0.32f;
    private static final ResourceLocation RUNE_TEXTURE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/arcane_workbench_rune.png");
    private static final ResourceLocation ITEM_GLINT_TEXTURE = new ResourceLocation(
        "textures/misc/enchanted_item_glint.png");

    @Override
    public void renderTileEntityAt(TileEntity tileEntity, double x, double y, double z, float partialTicks) {
        TileEntityArcaneWorkbench workbench = (TileEntityArcaneWorkbench) tileEntity;
        if (!workbench.assembly.empty()) {
            WandAssemblyRenderer.draw(workbench, x, y, z, partialTicks);
            return;
        }
        ItemStack centre = workbench.getStackInSlot(TileEntityArcaneWorkbench.CENTER_SLOT);
        if (centre == null || !(centre.getItem() instanceof ArcaneWorkbenchItem)) {
            return;
        }

        GL11.glPushMatrix();
        try {
            GL11.glTranslatef((float) x + 0.5f, (float) y + 1.5f, (float) z + 0.5f);
            GL11.glRotatef(180, 0, 0, 1);
            renderRune(workbench.getRenderTicks() + partialTicks, .65F, 1);
            renderFloatingItems(workbench, centre, x, z, partialTicks);
        } finally {
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    static void renderRune(float angle, float height, float alpha) {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        float previousLightX = OpenGlHelper.lastBrightnessX;
        float previousLightY = OpenGlHelper.lastBrightnessY;

        GL11.glPushMatrix();
        try {
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
            GL11.glRotatef(angle, 0, 1, 0);
            GL11.glTranslatef(0, height, 0);
            GL11.glColor4f(1, 1, 1, alpha);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(RUNE_TEXTURE);

            Tessellator tessellator = Tessellator.instance;
            tessellator.startDrawingQuads();
            tessellator.addVertexWithUV(-0.5, 0, -0.5, 0, 0);
            tessellator.addVertexWithUV(0.5, 0, -0.5, 1, 0);
            tessellator.addVertexWithUV(0.5, 0, 0.5, 1, 1);
            tessellator.addVertexWithUV(-0.5, 0, 0.5, 0, 1);
            tessellator.draw();
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, previousLightX, previousLightY);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            GL11.glBlendFunc(blendSource, blendDestination);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private void renderFloatingItems(TileEntityArcaneWorkbench workbench, ItemStack centre, double x, double z,
        float partialTicks) {
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean culling = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean rescaleNormal = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        double viewAngle = Math.toDegrees(Math.atan2(z + 0.5, x + 0.5));

        GL11.glPushMatrix();
        try {
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            renderCentreItem(workbench, centre, partialTicks);
            renderOrbitingBooks(workbench, viewAngle, partialTicks);
        } finally {
            setEnabled(GL11.GL_BLEND, blending);
            setEnabled(GL11.GL_CULL_FACE, culling);
            setEnabled(GL12.GL_RESCALE_NORMAL, rescaleNormal);
            GL11.glBlendFunc(blendSource, blendDestination);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
    }

    private void renderCentreItem(TileEntityArcaneWorkbench workbench, ItemStack centre, float partialTicks) {
        GL11.glPushMatrix();
        try {
            GL11.glRotatef(90, 1, 0, 0);
            GL11.glRotatef(180, 0, 1, 0);
            float bob = 0.56f + 0.05f * (float) Math.sin((workbench.getRenderTicks() + partialTicks) / 15.0);
            GL11.glTranslatef(0, 0, bob);
            GL11.glScalef(0.75f, 0.75f, 0.75f);
            renderItemIcon(centre);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private void renderOrbitingBooks(TileEntityArcaneWorkbench workbench, double viewAngle, float partialTicks) {
        int bookCount = 0;
        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            if (workbench.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot) != null) {
                bookCount++;
            }
        }
        if (bookCount == 0) {
            return;
        }

        float animationTime = workbench.getRenderTicks() + partialTicks;
        int bookIndex = 0;
        for (int slot = 0; slot < TileEntityArcaneWorkbench.BOOK_SLOT_COUNT; slot++) {
            ItemStack book = workbench.getStackInSlot(TileEntityArcaneWorkbench.FIRST_BOOK_SLOT + slot);
            if (book == null) {
                continue;
            }

            float phase = 360.0f * bookIndex / bookCount;
            float orbitAngle = animationTime * 1.5f + phase;
            double orbitRadians = Math.toRadians(orbitAngle);
            float bob = 0.15f - 0.025f * (float) Math.sin(animationTime / 10.0f + Math.toRadians(phase));

            GL11.glPushMatrix();
            try {
                GL11.glTranslatef(
                    BOOK_ORBIT_RADIUS * (float) Math.cos(orbitRadians),
                    bob,
                    BOOK_ORBIT_RADIUS * (float) Math.sin(orbitRadians));
                GL11.glRotatef((float) viewAngle + 90, 0, 1, 0);
                GL11.glRotatef(180, 0, 0, 1);
                GL11.glScalef(BOOK_SCALE, BOOK_SCALE, BOOK_SCALE);
                renderItemIcon(book);
            } finally {
                GL11.glPopMatrix();
            }
            bookIndex++;
        }
    }

    private void renderItemIcon(ItemStack stack) {
        GL11.glTranslatef(-0.5f, -0.5f, 0);
        bindTexture(TextureMap.locationItemsTexture);
        int passes = stack.getItem()
            .getRenderPasses(stack.getItemDamage());
        for (int pass = 0; pass < passes; pass++) {
            IIcon icon = stack.getItem()
                .getIcon(stack, pass);
            if (icon == null) {
                continue;
            }
            int colour = stack.getItem()
                .getColorFromItemStack(stack, pass);
            GL11.glColor4f((colour >> 16 & 255) / 255.0f, (colour >> 8 & 255) / 255.0f, (colour & 255) / 255.0f, 1);
            ItemRenderer.renderItemIn2D(
                Tessellator.instance,
                icon.getMaxU(),
                icon.getMinV(),
                icon.getMinU(),
                icon.getMaxV(),
                icon.getIconWidth(),
                icon.getIconHeight(),
                0.0625f);
            if (stack.hasEffect(pass)) {
                renderEnchantmentGlint();
                bindTexture(TextureMap.locationItemsTexture);
            }
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void renderEnchantmentGlint() {
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean blending = GL11.glIsEnabled(GL11.GL_BLEND);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int depthFunction = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);

        try {
            GL11.glDepthFunc(GL11.GL_EQUAL);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_COLOR, GL11.GL_ONE);
            bindTexture(ITEM_GLINT_TEXTURE);

            float brightness = 0.76f;
            GL11.glColor4f(0.5f * brightness, 0.25f * brightness, 0.8f * brightness, 1);
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            renderGlintLayer(3000, 1, -50);
            renderGlintLayer(4873, -1, 10);
        } finally {
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glDepthFunc(depthFunction);
            setEnabled(GL11.GL_LIGHTING, lighting);
            setEnabled(GL11.GL_BLEND, blending);
            GL11.glBlendFunc(blendSource, blendDestination);
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static void renderGlintLayer(long period, int direction, float rotation) {
        GL11.glPushMatrix();
        try {
            GL11.glScalef(0.125f, 0.125f, 0.125f);
            float offset = (float) (Minecraft.getSystemTime() % period) / period * 8;
            GL11.glTranslatef(direction * offset, 0, 0);
            GL11.glRotatef(rotation, 0, 0, 1);
            ItemRenderer.renderItemIn2D(Tessellator.instance, 0, 0, 1, 1, 256, 256, 0.0625f);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void setEnabled(int capability, boolean enabled) {
        if (enabled) {
            GL11.glEnable(capability);
        } else {
            GL11.glDisable(capability);
        }
    }
}
