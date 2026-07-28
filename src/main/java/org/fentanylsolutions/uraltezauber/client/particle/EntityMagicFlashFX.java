package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class EntityMagicFlashFX extends EntityFX {

    private final float initialRed;
    private final float initialGreen;
    private final float initialBlue;
    private final float fadeRed;
    private final float fadeGreen;
    private final float fadeBlue;

    EntityMagicFlashFX(World world, double x, double y, double z, float red, float green, float blue, float fadeRed,
        float fadeGreen, float fadeBlue) {
        super(world, x, y, z);
        initialRed = red;
        initialGreen = green;
        initialBlue = blue;
        this.fadeRed = fadeRed;
        this.fadeGreen = fadeGreen;
        this.fadeBlue = fadeBlue;
        particleScale = 0.6f;
        particleMaxAge = 6;
        noClip = true;
        setRBGColorF(red, green, blue);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        float age = Math.min(1, (float) particleAge / particleMaxAge);
        particleRed = mix(initialRed, fadeRed, age);
        particleGreen = mix(initialGreen, fadeGreen, age);
        particleBlue = mix(initialBlue, fadeBlue, age);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        float scale = particleScale
            * MathHelper.sin((particleAge + partialTicks - 1) / particleMaxAge * (float) Math.PI);
        particleAlpha = 0.6f - (particleAge + partialTicks - 1) / particleMaxAge * 0.5f;
        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - interpPosZ);
        tessellator.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
        tessellator.addVertexWithUV(
            x - rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z - rotationYZ * scale - rotationXZ * scale,
            0.5,
            0.375);
        tessellator.addVertexWithUV(
            x - rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z - rotationYZ * scale + rotationXZ * scale,
            0.5,
            0.125);
        tessellator.addVertexWithUV(
            x + rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z + rotationYZ * scale + rotationXZ * scale,
            0.25,
            0.125);
        tessellator.addVertexWithUV(
            x + rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z + rotationYZ * scale - rotationXZ * scale,
            0.25,
            0.375);
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 15728880;
    }

    private static float mix(float first, float second, float proportion) {
        return first + (second - first) * proportion;
    }
}
