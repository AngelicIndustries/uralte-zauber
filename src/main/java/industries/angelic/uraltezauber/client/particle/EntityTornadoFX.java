package industries.angelic.uraltezauber.client.particle;

import net.minecraft.block.Block;
import net.minecraft.client.particle.EntityDiggingFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.MathHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntityTornado;

/** Terrain fragment orbiting and translating with a Tornado construct. */
@SideOnly(Side.CLIENT)
final class EntityTornadoFX extends EntityDiggingFX {

    private final EntityTornado tornado;
    private final double widthFactor;
    private final double heightFactor;
    private final double startHeight;
    private final float spinSpeed;
    private final boolean fullBrightness;
    private float angle;

    EntityTornadoFX(EntityTornado tornado, double widen, Block block, int metadata, int blockX, int blockY,
        int blockZ) {
        super(tornado.worldObj, tornado.posX, tornado.posY, tornado.posZ, 0, 0, 0, block, metadata);
        this.tornado = tornado;
        double strength = Math.min(1.5, widen - 1);
        widthFactor = widen * (.78 + rand.nextDouble() * .27);
        heightFactor = EntityTornado.HEIGHT * (1 + .35 * strength);
        particleScale *= (float) (1.25 + .85 * strength);
        particleMaxAge = 52 + rand.nextInt(16);
        // Seed the column at cast time. Fresh debris then enters mostly at the foot.
        startHeight = rand.nextDouble() * (tornado.ticksExisted < 12 ? .9 : .16);
        angle = rand.nextFloat() * (float) Math.PI * 2;
        spinSpeed = (float) (.24 + rand.nextDouble() * .07 + .06 * strength);
        orbit(startHeight);
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        noClip = true;
        applyColourMultiplier(blockX, blockY, blockZ);
        fullBrightness = block.getLightValue(worldObj, blockX, blockY, blockZ) > 0;
        if (!fullBrightness) {
            particleRed *= 0.75F;
            particleGreen *= 0.75F;
            particleBlue *= 0.75F;
        }
    }

    private void orbit(double progress) {
        double radius = (.48 + progress * (1.1 + 1.7 * progress)) * widthFactor;
        setPosition(
            tornado.posX - MathHelper.cos(angle) * radius,
            tornado.posY + progress * heightFactor,
            tornado.posZ + MathHelper.sin(angle) * radius);
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (tornado.isDead || ++particleAge >= particleMaxAge) {
            setDead();
            return;
        }
        double progress = startHeight + (1 - startHeight) * particleAge / particleMaxAge;
        angle += spinSpeed * (1 - .42 * progress);
        orbit(progress);
        particleAlpha = Math.min(1, (particleMaxAge - particleAge) / 10F);
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return fullBrightness ? 15728880 : super.getBrightnessForRender(partialTicks);
    }

    @Override
    public void renderParticle(Tessellator tessellator, float partialTicks, float rotationX, float rotationZ,
        float rotationYZ, float rotationXY, float rotationXZ) {
        float minU = (particleTextureIndexX + particleTextureJitterX / 4) / 16;
        float maxU = minU + 0.015609375F;
        float minV = (particleTextureIndexY + particleTextureJitterY / 4) / 16;
        float maxV = minV + 0.015609375F;
        if (particleIcon != null) {
            minU = particleIcon.getInterpolatedU(particleTextureJitterX / 4 * 16);
            maxU = particleIcon.getInterpolatedU((particleTextureJitterX + 1) / 4 * 16);
            minV = particleIcon.getInterpolatedV(particleTextureJitterY / 4 * 16);
            maxV = particleIcon.getInterpolatedV((particleTextureJitterY + 1) / 4 * 16);
        }

        float scale = 0.1F * particleScale;
        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - interpPosZ);
        tessellator.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
        tessellator.addVertexWithUV(
            x - rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z - rotationYZ * scale - rotationXZ * scale,
            maxU,
            maxV);
        tessellator.addVertexWithUV(
            x - rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z - rotationYZ * scale + rotationXZ * scale,
            maxU,
            minV);
        tessellator.addVertexWithUV(
            x + rotationX * scale + rotationXY * scale,
            y + rotationZ * scale,
            z + rotationYZ * scale + rotationXZ * scale,
            minU,
            minV);
        tessellator.addVertexWithUV(
            x + rotationX * scale - rotationXY * scale,
            y - rotationZ * scale,
            z + rotationYZ * scale - rotationXZ * scale,
            minU,
            maxV);
    }
}
