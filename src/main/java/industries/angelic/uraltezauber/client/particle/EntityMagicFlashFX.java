package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;

@SideOnly(Side.CLIENT)
final class EntityMagicFlashFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation PARTICLE_TEXTURE = new ResourceLocation("textures/particle/particles.png");

    private final float initialRed;
    private final float initialGreen;
    private final float initialBlue;
    private final float fadeRed;
    private final float fadeGreen;
    private final float fadeBlue;
    private final boolean additive;
    private final boolean unlit;

    // Capture the exact particle camera basis, including third-person/front-view handling.
    // Primitive fields and the shared submission pool avoid geometry allocations every frame.
    private float viewRotationX;
    private float viewRotationZ;
    private float viewRotationYZ;
    private float viewRotationXY;
    private float viewRotationXZ;

    static EntityMagicFlashFX unlit(World world, double x, double y, double z, float red, float green, float blue,
        float fadeRed, float fadeGreen, float fadeBlue) {
        return unlit(world, x, y, z, red, green, blue, fadeRed, fadeGreen, fadeBlue, .6F);
    }

    static EntityMagicFlashFX unlit(World world, double x, double y, double z, float red, float green, float blue,
        float fadeRed, float fadeGreen, float fadeBlue, float scale) {
        return new EntityMagicFlashFX(
            world,
            x,
            y,
            z,
            red,
            green,
            blue,
            fadeRed,
            fadeGreen,
            fadeBlue,
            scale,
            false,
            true);
    }

    EntityMagicFlashFX(World world, double x, double y, double z, float red, float green, float blue, float fadeRed,
        float fadeGreen, float fadeBlue) {
        this(world, x, y, z, red, green, blue, fadeRed, fadeGreen, fadeBlue, 0.6F);
    }

    EntityMagicFlashFX(World world, double x, double y, double z, float red, float green, float blue, float fadeRed,
        float fadeGreen, float fadeBlue, float scale) {
        this(world, x, y, z, red, green, blue, fadeRed, fadeGreen, fadeBlue, scale, false);
    }

    EntityMagicFlashFX(World world, double x, double y, double z, float red, float green, float blue, float fadeRed,
        float fadeGreen, float fadeBlue, float scale, boolean additive) {
        this(world, x, y, z, red, green, blue, fadeRed, fadeGreen, fadeBlue, scale, additive, false);
    }

    private EntityMagicFlashFX(World world, double x, double y, double z, float red, float green, float blue,
        float fadeRed, float fadeGreen, float fadeBlue, float scale, boolean additive, boolean unlit) {
        super(world, x, y, z);
        initialRed = red;
        initialGreen = green;
        initialBlue = blue;
        this.fadeRed = fadeRed;
        this.fadeGreen = fadeGreen;
        this.fadeBlue = fadeBlue;
        this.additive = additive;
        this.unlit = unlit;
        particleScale = scale;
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
        if (usesUnlitRendering()) {
            viewRotationX = rotationX;
            viewRotationZ = rotationZ;
            viewRotationYZ = rotationYZ;
            viewRotationXY = rotationXY;
            viewRotationXZ = rotationXZ;
            SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
            return;
        }
        float scale = renderScale(partialTicks);
        particleAlpha = renderAlpha(partialTicks);
        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - interpPosZ);
        if (additive) {
            renderAdditive(tessellator, scale, x, y, z, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
            return;
        }
        appendQuad(tessellator, scale, x, y, z, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
    }

    @Override
    public void renderDeferred(Entity entity, float partialTicks) {
        // The common pass supplies unlit, depth-tested alpha blending after the shader composite.
        // Retain the vanilla firework artwork/UVs, with neither additive brightening nor an alpha cutoff.
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(PARTICLE_TEXTURE);
        float x = (float) (prevPosX + (posX - prevPosX) * partialTicks - RenderManager.renderPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * partialTicks - RenderManager.renderPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * partialTicks - RenderManager.renderPosZ);
        particleAlpha = renderAlpha(partialTicks);
        Tessellator tessellator = Tessellator.instance;
        tessellator.startDrawingQuads();
        appendQuad(
            tessellator,
            renderScale(partialTicks),
            x,
            y,
            z,
            viewRotationX,
            viewRotationZ,
            viewRotationYZ,
            viewRotationXY,
            viewRotationXZ);
        tessellator.draw();
    }

    boolean usesUnlitRendering() {
        return unlit;
    }

    float renderScale(float partialTicks) {
        return particleScale * MathHelper.sin((particleAge + partialTicks - 1) / particleMaxAge * (float) Math.PI);
    }

    float renderAlpha(float partialTicks) {
        return 0.6F - (particleAge + partialTicks - 1) / particleMaxAge * 0.5F;
    }

    private void renderAdditive(Tessellator tessellator, float scale, float x, float y, float z, float rotationX,
        float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
        boolean blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean lightingEnabled = GL11.glIsEnabled(GL11.GL_LIGHTING);
        boolean depthWritesEnabled = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        int blendSource = GL11.glGetInteger(GL11.GL_BLEND_SRC);
        int blendDestination = GL11.glGetInteger(GL11.GL_BLEND_DST);
        int boundTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);

        GL11.glDepthMask(false);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(PARTICLE_TEXTURE);
        tessellator.startDrawingQuads();
        tessellator.setBrightness(getBrightnessForRender(0));
        appendQuad(tessellator, scale, x, y, z, rotationX, rotationZ, rotationYZ, rotationXY, rotationXZ);
        tessellator.draw();

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, boundTexture);
        GL11.glBlendFunc(blendSource, blendDestination);
        if (!blendEnabled) {
            GL11.glDisable(GL11.GL_BLEND);
        }
        if (lightingEnabled) {
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        GL11.glDepthMask(depthWritesEnabled);
        GL11.glColor4f(1, 1, 1, 1);
    }

    private void appendQuad(Tessellator tessellator, float scale, float x, float y, float z, float rotationX,
        float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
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
    public int getFXLayer() {
        return additive ? 3 : 0;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return 15728880;
    }

    private static float mix(float first, float second, float proportion) {
        return first + (second - first) * proportion;
    }
}
