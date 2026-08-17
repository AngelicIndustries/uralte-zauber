package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Tick lifecycle and late-render geometry for the horizontal Lightning Pulse animation. */
@SideOnly(Side.CLIENT)
final class EntityLightningPulseFX extends EntityFX {

    private static final float OFFICIAL_HALF_SIZE_PER_RADIUS = 32F / 30F;

    private final IIcon[] frames;
    private final float halfSize;

    EntityLightningPulseFX(World world, double x, double y, double z, double effectRadius, IIcon[] frames) {
        super(world, x, y, z);
        this.frames = frames;
        halfSize = (float) effectRadius * OFFICIAL_HALF_SIZE_PER_RADIUS;
        particleMaxAge = 7;
        noClip = true;
        ignoreFrustumCheck = true;
        setSize(halfSize * 2, 0.01F);
        setPosition(x, y, z);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {}

    void appendLateQuad(Tessellator tessellator, float partialTicks) {
        int frame = Math.min(particleAge * frames.length / particleMaxAge, frames.length - 1);
        IIcon icon = frames[frame];
        if (icon == null) {
            return;
        }

        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - RenderManager.renderPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - RenderManager.renderPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - RenderManager.renderPosZ);
        tessellator.setColorRGBA_F(1, 1, 1, 1);
        tessellator.addVertexWithUV(x - halfSize, y, z - halfSize, icon.getMaxU(), icon.getMaxV());
        tessellator.addVertexWithUV(x - halfSize, y, z + halfSize, icon.getMaxU(), icon.getMinV());
        tessellator.addVertexWithUV(x + halfSize, y, z + halfSize, icon.getMinU(), icon.getMinV());
        tessellator.addVertexWithUV(x + halfSize, y, z - halfSize, icon.getMinU(), icon.getMaxV());
    }

    @Override
    public int getFXLayer() {
        return 3;
    }

}
