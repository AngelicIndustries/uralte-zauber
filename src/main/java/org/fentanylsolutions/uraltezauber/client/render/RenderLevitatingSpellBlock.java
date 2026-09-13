package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.common.entity.EntityLevitatingSpellBlock;
import org.lwjgl.opengl.GL11;

public final class RenderLevitatingSpellBlock extends Render {

    private final RenderBlocks blocks = new RenderBlocks() {

        @Override
        public boolean renderStandardBlock(Block block, int x, int y, int z) {
            // Keep the world renderer's bounds and UV rotations, but don't sample terrain AO for a detached block.
            renderCube(block, x, y, z, Tessellator.instance);
            return true;
        }
    };

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationBlocksTexture;
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partial) {
        var block = (EntityLevitatingSpellBlock) entity;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        try (var shader = HeldBlockShaderScope.enter(block.getBlock(), block.getMetadata())) {
            GL11.glTranslated(x, y + .49, z);
            bindTexture(TextureMap.locationBlocksTexture);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
            GL11.glColor4f(1, 1, 1, 1);
            int blockX = MathHelper.floor_double(block.posX);
            int blockY = MathHelper.floor_double(block.posY);
            int blockZ = MathHelper.floor_double(block.posZ);
            boolean oldRenderAllFaces = blocks.renderAllFaces;
            var oldBlockAccess = blocks.blockAccess;
            var tessellator = Tessellator.instance;
            try {
                blocks.blockAccess = new CarrierBlockAccess(
                    block.worldObj,
                    blockX,
                    blockY,
                    blockZ,
                    block.getBlock(),
                    block.getMetadata(),
                    block.getBrightnessForRender(partial));
                blocks.renderAllFaces = true;
                tessellator.setTranslation(-blockX - .5, -blockY - .5, -blockZ - .5);
                tessellator.startDrawingQuads();
                tessellator.setBrightness(block.getBrightnessForRender(partial));
                tessellator.setColorOpaque_F(1, 1, 1);
                try {
                    // Inventory rendering rotates cubes 90 degrees and discards orientation for several models.
                    // World rendering preserves the stored stair/slab/log metadata and texture orientation.
                    blocks.renderBlockByRenderType(block.getBlock(), blockX, blockY, blockZ);
                } finally {
                    tessellator.draw();
                }
            } finally {
                tessellator.setTranslation(0, 0, 0);
                blocks.renderAllFaces = oldRenderAllFaces;
                blocks.blockAccess = oldBlockAccess;
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private void renderCube(Block block, int x, int y, int z, Tessellator tessellator) {
        int tint = block.colorMultiplier(blocks.blockAccess, x, y, z);
        float red = (tint >> 16 & 255) / 255.0F;
        float green = (tint >> 8 & 255) / 255.0F;
        float blue = (tint & 255) / 255.0F;
        boolean grass = block == Blocks.grass;

        // Each face is submitted explicitly: renderStandardBlock would sample absent neighbours
        // for AO, which makes a detached grass block excessively dark.
        face(
            block,
            0,
            block.getIcon(blocks.blockAccess, x, y, z, 0),
            .5F,
            .5F,
            .5F,
            tessellator,
            x,
            y,
            z,
            grass ? 1 : red,
            grass ? 1 : green,
            grass ? 1 : blue);
        face(
            block,
            1,
            block.getIcon(blocks.blockAccess, x, y, z, 1),
            1F,
            1F,
            1F,
            tessellator,
            x,
            y,
            z,
            red,
            green,
            blue);
        for (int side = 2; side <= 5; side++) {
            face(
                block,
                side,
                block.getIcon(blocks.blockAccess, x, y, z, side),
                side < 4 ? .8F : .6F,
                side < 4 ? .8F : .6F,
                side < 4 ? .8F : .6F,
                tessellator,
                x,
                y,
                z,
                grass ? 1 : red,
                grass ? 1 : green,
                grass ? 1 : blue);
        }
        if (block == Blocks.grass) {
            tessellator.setColorOpaque_F(red, green, blue);
            for (int side = 2; side <= 5; side++) {
                face(
                    block,
                    side,
                    Blocks.grass.getIconSideOverlay(),
                    side < 4 ? .8F : .6F,
                    side < 4 ? .8F : .6F,
                    side < 4 ? .8F : .6F,
                    tessellator,
                    x,
                    y,
                    z,
                    red,
                    green,
                    blue);
            }
        }
        tessellator.setColorOpaque_F(1F, 1F, 1F);
    }

    private void face(Block block, int side, net.minecraft.util.IIcon icon, float shadeRed, float shadeGreen,
        float shadeBlue, Tessellator tessellator, int x, int y, int z, float tintRed, float tintGreen, float tintBlue) {
        tessellator.setColorOpaque_F(shadeRed * tintRed, shadeGreen * tintGreen, shadeBlue * tintBlue);
        switch (side) {
            case 0:
                tessellator.setNormal(0, -1, 0);
                blocks.renderFaceYNeg(block, x, y, z, icon);
                break;
            case 1:
                tessellator.setNormal(0, 1, 0);
                blocks.renderFaceYPos(block, x, y, z, icon);
                break;
            case 2:
                tessellator.setNormal(0, 0, -1);
                blocks.renderFaceZNeg(block, x, y, z, icon);
                break;
            case 3:
                tessellator.setNormal(0, 0, 1);
                blocks.renderFaceZPos(block, x, y, z, icon);
                break;
            case 4:
                tessellator.setNormal(-1, 0, 0);
                blocks.renderFaceXNeg(block, x, y, z, icon);
                break;
            default:
                tessellator.setNormal(1, 0, 0);
                blocks.renderFaceXPos(block, x, y, z, icon);
                break;
        }
    }

    private static final class CarrierBlockAccess implements IBlockAccess {

        private final IBlockAccess delegate;
        private final int x, y, z, metadata, brightness;
        private final Block carriedBlock;

        CarrierBlockAccess(IBlockAccess delegate, int x, int y, int z, Block carriedBlock, int metadata,
            int brightness) {
            this.delegate = delegate;
            this.x = x;
            this.y = y;
            this.z = z;
            this.metadata = metadata;
            this.carriedBlock = carriedBlock;
            this.brightness = brightness;
        }

        public Block getBlock(int x, int y, int z) {
            return x == this.x && y == this.y && z == this.z ? carriedBlock : delegate.getBlock(x, y, z);
        }

        public TileEntity getTileEntity(int x, int y, int z) {
            return delegate.getTileEntity(x, y, z);
        }

        public int getLightBrightnessForSkyBlocks(int x, int y, int z, int min) {
            return (brightness & 0xFFFF0000) | Math.max(brightness & 0xFFFF, min << 4);
        }

        public int getBlockMetadata(int x, int y, int z) {
            return x == this.x && y == this.y && z == this.z ? metadata : delegate.getBlockMetadata(x, y, z);
        }

        public int isBlockProvidingPowerTo(int x, int y, int z, int side) {
            return delegate.isBlockProvidingPowerTo(x, y, z, side);
        }

        public boolean isAirBlock(int x, int y, int z) {
            return x == this.x && y == this.y && z == this.z ? false : delegate.isAirBlock(x, y, z);
        }

        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return delegate.getBiomeGenForCoords(x, z);
        }

        public int getHeight() {
            return delegate.getHeight();
        }

        public boolean extendedLevelsInChunkCache() {
            return delegate.extendedLevelsInChunkCache();
        }

        public boolean isSideSolid(int x, int y, int z, ForgeDirection side, boolean def) {
            return delegate.isSideSolid(x, y, z, side, def);
        }
    }
}
