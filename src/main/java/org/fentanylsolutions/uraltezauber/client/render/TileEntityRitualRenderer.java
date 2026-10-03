package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.client.IItemRenderer;

import org.fentanylsolutions.uraltezauber.common.tile.TileEntityReceptacle;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityRitualItem;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

public final class TileEntityRitualRenderer extends TileEntitySpecialRenderer implements IItemRenderer {

    private final EntityItem display = new EntityItem(null);
    private final RenderItem itemRenderer = new RenderItem() {

        @Override
        public boolean shouldBob() {
            return false;
        }

        @Override
        public boolean shouldSpreadItems() {
            return false;
        }
    };

    public TileEntityRitualRenderer() {
        itemRenderer.setRenderManager(RenderManager.instance);
        display.hoverStart = 0;
    }

    @Override
    public void renderTileEntityAt(TileEntity tile, double x, double y, double z, float partialTicks) {
        float lightX = OpenGlHelper.lastBrightnessX, lightY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x, y, z);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            if (tile instanceof TileEntityReceptacle cup) {
                switch (cup.attachmentFace()) {
                    case NORTH, SOUTH, WEST, EAST -> {
                        float angle = switch (cup.attachmentFace()) {
                            case NORTH -> 180;
                            case EAST -> 90;
                            case WEST -> -90;
                            default -> 0;
                        };
                        GL11.glTranslatef(.5F, 0, .5F);
                        GL11.glRotatef(angle, 0, 1, 0);
                        GL11.glTranslatef(-.5F, 0, -.5F);
                        ReceptacleModel.WALL.draw();
                    }
                    default -> ReceptacleModel.INSTANCE.draw();
                }
            } else if (tile instanceof TileEntityRitualItem ritual) {
                ItemStack stack = ritual.getStack();
                if (stack == null) return;
                double time = (tile.getWorldObj()
                    .getTotalWorldTime() % 360000) + partialTicks;
                GL11.glTranslated(.5, 1.4 + .04 * Math.sin(time / 15), .5);
                GL11.glRotated(time, 0, 1, 0);
                GL11.glScalef(.85F, .85F, .85F);
                display.worldObj = tile.getWorldObj();
                display.setEntityItemStack(stack);
                itemRenderer.doRender(display, 0, 0, 0, 0, 0);
            }
        } finally {
            display.worldObj = null;
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lightX, lightY);
        }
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
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        GL11.glPushMatrix();
        try {
            if (type == ItemRenderType.INVENTORY || type == ItemRenderType.ENTITY) GL11.glTranslatef(-.5F, -.25F, -.5F);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            ReceptacleModel.INSTANCE.draw();
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }
}
