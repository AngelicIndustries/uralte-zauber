package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityLargeExplodeFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Vanilla's large explosion animation without its translucent depth occlusion. */
@SideOnly(Side.CLIENT)
final class EntityDepthSafeLargeExplodeFX extends EntityLargeExplodeFX {

    private final boolean additive;

    EntityDepthSafeLargeExplodeFX(TextureManager textureManager, World world, double x, double y, double z,
        boolean additive) {
        this(textureManager, world, x, y, z, 0, additive);
    }

    EntityDepthSafeLargeExplodeFX(TextureManager textureManager, World world, double x, double y, double z,
        double scalePhase, boolean additive) {
        super(textureManager, world, x, y, z, scalePhase, 0, 0);
        this.additive = additive;
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean depthWritesEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);

        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, additive ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA);
        super.renderParticle(tessellator, partialTicks, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);

        GL11.glBlendFunc(blendSource, blendDestination);
        if (!blendEnabled) {
            GL11.glDisable(GL11.GL_BLEND);
        }
        GL11.glDepthMask(depthWritesEnabled);
    }
}
