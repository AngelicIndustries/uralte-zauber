package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.client.particle.ReadySpellParticles.Palette;
import org.fentanylsolutions.uraltezauber.client.render.SoftProjectileRenderPass;
import org.fentanylsolutions.uraltezauber.common.block.BlockRitual;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityImbuementAltar;
import org.fentanylsolutions.uraltezauber.common.tile.TileEntityReceptacle;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Ritual light uses the established depth-tested, shader-independent soft-effect pass. */
@SideOnly(Side.CLIENT)
public final class ImbuementEffects {

    private static final ResourceLocation SPARKLE = new ResourceLocation(
        "uraltezauber",
        "textures/blocks/particle/sparkle_2.png");
    private static final ResourceLocation RUNE = new ResourceLocation(
        "uraltezauber",
        "textures/entity/arcane_workbench_rune.png");

    public static void start(TileEntityImbuementAltar altar) {
        Minecraft.getMinecraft().effectRenderer.addEffect(new Ritual(altar));
    }

    public static void receptacle(World world, double x, double y, double z, SpellElement element) {
        for (int i = 0; i < 3; i++) Minecraft.getMinecraft().effectRenderer.addEffect(
            new Mote(
                world,
                x + (world.rand.nextDouble() - .5) * .2,
                y,
                z + (world.rand.nextDouble() - .5) * .2,
                element));
    }

    private static void billboard(Tessellator t, double x, double y, double z, double size) {
        double yaw = Math.toRadians(RenderManager.instance.playerViewY);
        double pitch = Math.toRadians(RenderManager.instance.playerViewX);
        double rx = Math.cos(yaw) * size, rz = Math.sin(yaw) * size;
        double ux = -Math.sin(yaw) * Math.sin(pitch) * size, uy = Math.cos(pitch) * size,
            uz = Math.cos(yaw) * Math.sin(pitch) * size;
        t.addVertexWithUV(x - rx - ux, y - uy, z - rz - uz, 0, 1);
        t.addVertexWithUV(x - rx + ux, y + uy, z - rz + uz, 0, 0);
        t.addVertexWithUV(x + rx + ux, y + uy, z + rz + uz, 1, 0);
        t.addVertexWithUV(x + rx - ux, y - uy, z + rz - uz, 1, 1);
    }

    private abstract static class LightParticle extends EntityFX implements SoftProjectileRenderPass.Renderer {

        LightParticle(World world, double x, double y, double z) {
            super(world, x, y, z);
            noClip = true;
            motionX = motionY = motionZ = 0;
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
        public final void renderDeferred(Entity entity, float partial) {
            GL11.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
            GL11.glPushMatrix();
            try {
                GL11.glTranslated(
                    posX - RenderManager.renderPosX,
                    posY - RenderManager.renderPosY,
                    posZ - RenderManager.renderPosZ);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                draw(partial);
            } finally {
                GL11.glPopMatrix();
                GL11.glPopAttrib();
            }
        }

        abstract void draw(float partial);
    }

    private static final class Mote extends LightParticle {

        private final Palette palette;

        Mote(World world, double x, double y, double z, SpellElement element) {
            super(world, x, y, z);
            palette = ReadySpellParticles.palette(element);
            particleMaxAge = 24 + world.rand.nextInt(12);
        }

        @Override
        public void onUpdate() {
            if (++particleAge >= particleMaxAge) setDead();
        }

        @Override
        void draw(float partial) {
            float age = (particleAge + partial) / particleMaxAge;
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(SPARKLE);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setColorRGBA_F(palette.red(), palette.green(), palette.blue(), (float) Math.sin(age * Math.PI) * .75F);
            billboard(t, 0, age * .45, 0, .07 * (1 - age * .5));
            t.draw();
        }
    }

    private static final class Ritual extends LightParticle {

        private final TileEntityImbuementAltar altar;
        private final long ritualId;

        Ritual(TileEntityImbuementAltar altar) {
            super(altar.getWorldObj(), altar.xCoord + .5, altar.yCoord, altar.zCoord + .5);
            this.altar = altar;
            ritualId = altar.getRitualId();
            boundingBox.setBounds(posX - 1.5, posY, posZ - 1.5, posX + 1.5, posY + 3, posZ + 1.5);
        }

        @Override
        public void onUpdate() {
            if (altar.isInvalid() || !altar.isActive()
                || altar.getRitualId() != ritualId
                || worldObj.getTileEntity(altar.xCoord, altar.yCoord, altar.zCoord) != altar) setDead();
        }

        @Override
        void draw(float partial) {
            if (!altar.isActive() || altar.getRitualId() != ritualId || altar.getDisplayElement() == null) return;
            double time = (worldObj.getTotalWorldTime() % 360000) + partial;
            float progress = altar.getProgress(partial);
            float fade = Math.min(1, progress * 8) * Math.min(1, (1 - progress) * 12);
            Palette central = ReadySpellParticles.palette(altar.getDisplayElement());
            Tessellator t = Tessellator.instance;
            drawSurface(t, central, fade);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(RUNE);
            GL11.glPushMatrix();
            GL11.glRotated(time * .6, 0, 1, 0);
            t.startDrawingQuads();
            t.setColorRGBA_F(central.red(), central.green(), central.blue(), fade * .65F);
            t.addVertexWithUV(-.48, .756, -.48, 0, 0);
            t.addVertexWithUV(-.48, .756, .48, 0, 1);
            t.addVertexWithUV(.48, .756, .48, 1, 1);
            t.addVertexWithUV(.48, .756, -.48, 1, 0);
            t.draw();
            GL11.glPopMatrix();

            // Continuous narrow ribbons from each cup; faint edges, bright centres, no depth writes.
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            t.startDrawingQuads();
            for (int i = 0; i < 4; i++) {
                TileEntityReceptacle vessel = altar.receptacle(i);
                if (vessel == null || vessel.getElement() == null) continue;
                Palette colour = ReadySpellParticles.palette(vessel.getElement());
                double startX = vessel.flameX() - posX, startY = vessel.flameY() - posY,
                    startZ = vessel.flameZ() - posZ;
                for (int layer = 0; layer < 3; layer++) {
                    double width = .012 + layer * .018;
                    float alpha = fade * (layer == 0 ? .65F : .13F);
                    t.setColorRGBA_F(colour.red(), colour.green(), colour.blue(), alpha);
                    for (int segment = 0; segment < 16; segment++) {
                        double a = segment / 16.0, b = (segment + 1) / 16.0;
                        ribbonVertex(t, i, startX, startY, startZ, a, -width);
                        ribbonVertex(t, i, startX, startY, startZ, b, -width);
                        ribbonVertex(t, i, startX, startY, startZ, b, width);
                        ribbonVertex(t, i, startX, startY, startZ, a, width);
                    }
                }
            }
            t.draw();
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(SPARKLE);
            t.startDrawingQuads();
            for (int i = 0; i < 4; i++) {
                TileEntityReceptacle vessel = altar.receptacle(i);
                if (vessel == null || vessel.getElement() == null) continue;
                Palette colour = ReadySpellParticles.palette(vessel.getElement());
                t.setColorRGBA_F(colour.red(), colour.green(), colour.blue(), fade * .85F);
                for (int mote = 0; mote < 8; mote++) {
                    double f = (time / 45 + mote / 8.0 + i * .13) % 1;
                    billboard(
                        t,
                        (vessel.flameX() - posX) * (1 - f),
                        height(f, vessel.flameY() - posY),
                        (vessel.flameZ() - posZ) * (1 - f),
                        .025 + .018 * f);
                }
            }
            // Smoothly orbiting rays concentrate around the rising item near completion.
            t.setColorRGBA_F(central.red(), central.green(), central.blue(), fade * progress);
            for (int mote = 0; mote < 18; mote++) {
                double angle = time * .025 + mote * Math.PI * 2 / 18;
                double radius = .35 + .09 * Math.sin(time * .03 + mote);
                billboard(
                    t,
                    Math.cos(angle) * radius,
                    1.4 + Math.sin(angle * 3 + time * .01) * .22,
                    Math.sin(angle) * radius,
                    .055);
            }
            t.draw();
        }

        private static double height(double fraction, double startY) {
            return startY + (1.4 - startY) * fraction + .24 * Math.sin(fraction * Math.PI);
        }

        private static void drawSurface(Tessellator t, Palette colour, float fade) {
            BlockRitual block = (BlockRitual) ModBlocks.IMBUEMENT_ALTAR;
            IIcon top = block.activeOverlay(true), side = block.activeOverlay(false);
            if (top == null || side == null) return;
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(TextureMap.locationBlocksTexture);
            t.startDrawingQuads();
            t.setColorRGBA_F(colour.red(), colour.green(), colour.blue(), fade * .55F);
            t.addVertexWithUV(-.5, .752, -.5, top.getMinU(), top.getMinV());
            t.addVertexWithUV(-.5, .752, .5, top.getMinU(), top.getMaxV());
            t.addVertexWithUV(.5, .752, .5, top.getMaxU(), top.getMaxV());
            t.addVertexWithUV(.5, .752, -.5, top.getMaxU(), top.getMinV());
            for (int i = 0; i < 4; i++) {
                double nx = TileEntityImbuementAltar.DX[i], nz = TileEntityImbuementAltar.DZ[i];
                double ax = nx * .502 - nz * .5, az = nz * .502 + nx * .5;
                double bx = nx * .502 + nz * .5, bz = nz * .502 - nx * .5;
                t.addVertexWithUV(ax, .75, az, side.getMinU(), side.getInterpolatedV(4));
                t.addVertexWithUV(ax, 0, az, side.getMinU(), side.getMaxV());
                t.addVertexWithUV(bx, 0, bz, side.getMaxU(), side.getMaxV());
                t.addVertexWithUV(bx, .75, bz, side.getMaxU(), side.getInterpolatedV(4));
            }
            t.draw();
        }

        private static void ribbonVertex(Tessellator t, int side, double startX, double startY, double startZ,
            double fraction, double offset) {
            t.addVertex(
                startX * (1 - fraction) + TileEntityImbuementAltar.DZ[side] * offset,
                height(fraction, startY),
                startZ * (1 - fraction) - TileEntityImbuementAltar.DX[side] * offset);
        }
    }

    private ImbuementEffects() {}
}
