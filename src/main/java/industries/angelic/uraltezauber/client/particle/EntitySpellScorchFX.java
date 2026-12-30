package industries.angelic.uraltezauber.client.particle;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;

/** Ground decal clipped to actual supporting collision tops, cached once, removed when supports break. */
final class EntitySpellScorchFX extends EntityFX implements SoftProjectileRenderPass.Renderer {

    private static final ResourceLocation[] TEXTURES = new ResourceLocation[8];
    static {
        for (int i = 0; i < 8; i++)
            TEXTURES[i] = new ResourceLocation("uraltezauber:textures/particles/scorch_" + i + ".png");
    }
    private static ResourceLocation glow;
    private final List<Footprint> cells = new ArrayList<>();
    private final ResourceLocation texture;
    private final double radius;

    EntitySpellScorchFX(World world, double x, double y, double z, double radius) {
        super(world, x, y, z);
        this.radius = radius;
        texture = TEXTURES[world.rand.nextInt(8)];
        particleMaxAge = 100 + world.rand.nextInt(40);
        noClip = true;
        ignoreFrustumCheck = true;
        motionX = motionY = motionZ = 0;
        setSize((float) radius * 2, .1F);
        setPosition(x, y, z);
        int by = MathHelper.floor_double(y - .03);
        for (int bx = MathHelper.floor_double(x - radius); bx <= MathHelper.floor_double(x + radius); bx++)
            for (int bz = MathHelper.floor_double(z - radius); bz <= MathHelper.floor_double(z + radius); bz++) {
                if (!world.blockExists(bx, by, bz)) continue;
                Block block = world.getBlock(bx, by, bz);
                block.setBlockBoundsBasedOnState(world, bx, by, bz);
                var bounds = block.getCollisionBoundingBoxFromPool(world, bx, by, bz);
                if (bounds == null || Math.abs(bounds.maxY - (y - .015)) > .02) continue;
                cells.add(
                    new Footprint(
                        bx,
                        by,
                        bz,
                        block,
                        Math.max(x - radius, bounds.minX),
                        Math.min(x + radius, bounds.maxX),
                        Math.max(z - radius, bounds.minZ),
                        Math.min(z + radius, bounds.maxZ)));
            }
    }

    @Override
    public void onUpdate() {
        if (particleAge++ >= particleMaxAge) {
            setDead();
            return;
        }
        cells.removeIf(c -> worldObj.getBlock(c.x, c.y, c.z) != c.block);
        if (cells.isEmpty()) setDead();
    }

    @Override
    public int getFXLayer() {
        return 0;
    }

    @Override
    public void renderParticle(Tessellator t, float partial, float rx, float rz, float ryz, float rxy, float rxz) {
        SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
    }

    @Override
    public void renderDeferred(Entity ignored, float partial) {
        float age = particleAge + partial;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_POLYGON_BIT);
        try {
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            // Use the same clipped footprint for both passes. The light cannot hang over a ledge.
            if (age < CelestialSmiteFX.LIFETIME) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glPolygonOffset(-1, -1);
                float fade = Math.min(1, 2 * (1 - age / CelestialSmiteFX.LIFETIME));
                draw(glowTexture(), 1, 1, 1, fade);
                GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            }
            if (age > 5) {
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                float heat = Math.max(0, 1 - (age - 5) / 12);
                float alpha = Math.min(1, Math.min((age - 5) / 5, 2 * (1 - age / particleMaxAge)));
                draw(texture, heat, heat * heat * .63F, heat * heat * .14F, Math.max(0, alpha));
            }
        } finally {
            GL11.glPopAttrib();
        }
    }

    private void draw(ResourceLocation image, float red, float green, float blue, float alpha) {
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(image);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(red, green, blue, alpha);
        for (Footprint c : cells) for (int i = 0; i < 4; i++) {
            double x = i == 1 || i == 2 ? c.maxX : c.minX, z = i >= 2 ? c.maxZ : c.minZ;
            t.addVertexWithUV(
                x - RenderManager.renderPosX,
                posY - RenderManager.renderPosY,
                z - RenderManager.renderPosZ,
                .5 + (x - posX) / (radius * 2),
                .5 + (z - posZ) / (radius * 2));
        }
        t.draw();
    }

    private static ResourceLocation glowTexture() {
        if (glow != null) return glow;
        int size = 128;
        DynamicTexture image = new DynamicTexture(size, size);
        int[] pixels = image.getTextureData();
        for (int z = 0; z < size; z++) for (int x = 0; x < size; x++) {
            double u = (x + .5) * 2 / size - 1, v = (z + .5) * 2 / size - 1;
            float light = CelestialSmiteFX.intensity(u * u + v * v);
            pixels[z * size + x] = Math.round(255 * light) << 24 | 0xff0000
                | Math.round(158 + 90 * light) << 8
                | Math.round(200 * light);
        }
        image.updateDynamicTexture();
        glow = Minecraft.getMinecraft()
            .getTextureManager()
            .getDynamicTextureLocation("uraltezauber_smite", image);
        return glow;
    }

    @com.github.bsideup.jabel.Desugar
    private record Footprint(int x, int y, int z, Block block, double minX, double maxX, double minZ, double maxZ) {}
}
