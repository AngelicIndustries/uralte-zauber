package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import industries.angelic.uraltezauber.client.particle.CrystalFlowerEffects;
import industries.angelic.uraltezauber.client.particle.MagicMissileEffects;
import industries.angelic.uraltezauber.common.tile.TileEntityArcaneWorkbench;
import industries.angelic.uraltezauber.common.tile.WandAssembly;
import industries.angelic.uraltezauber.common.wand.WandMaterial;

final class WandAssemblyRenderer {

    private static final float SCALE = .72F;

    private WandAssemblyRenderer() {}

    static void draw(TileEntityArcaneWorkbench tile, double x, double y, double z, float partial) {
        WandAssembly work = tile.assembly;
        float time = tile.getRenderTicks() + partial;
        float progress = work.progress(partial), settle = work.settling(partial);
        float lift = work.lift(partial);
        float gather = work.item(WandAssembly.RESULT) == null ? work.gather(partial) : 1;
        float end = .33F - .08F * gather;
        float height = .792F + lift * (.29F + .016F * (float) Math.sin(time * .22));
        float oldX = OpenGlHelper.lastBrightnessX, oldY = OpenGlHelper.lastBrightnessY;
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_TEXTURE_BIT);
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(x + .5, y, z + .5);
            if (lift > 0) TileEntityArcaneWorkbenchRenderer.renderRune(3 * time, .758F, lift);
            GL11.glPushMatrix();
            try {
                GL11.glRotatef(180 - work.facing() * 90, 0, 1, 0);
                GL11.glTranslatef(0, height, 0);
                GL11.glRotatef(-90, 1, 0, 0);
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                GL11.glColor4f(1, 1, 1, 1);
                Minecraft.getMinecraft()
                    .getTextureManager()
                    .bindTexture(TextureMap.locationItemsTexture);
                for (int i = 0; i <= WandAssembly.RESULT; i++) {
                    ItemStack piece = work.item(i);
                    if (piece == null) continue;
                    // Show exactly what was set down, including the vanilla blaze rod, until the server fuses it.
                    IIcon icon = piece.getIconIndex();
                    if (icon == null) continue;
                    float scale = switch (i) {
                        case 0 -> .41F - .095F * gather;
                        case 1 -> WandAssembly.ROD_SCALE + (.47F - WandAssembly.ROD_SCALE) * gather;
                        case 2 -> .33F - .04F * gather;
                        default -> SCALE;
                    };
                    float centre = switch (i) {
                        case 0 -> -end;
                        case 1 -> WandAssembly.ROD_CENTRE * (1 - gather);
                        case 2 -> end - .04F * gather;
                        default -> 0;
                    };
                    GL11.glPushMatrix();
                    GL11.glTranslatef(centre, centre, i == 1 ? 0 : .003F);
                    // Shards, rods and pommels already point up-right. Turn upright crystals around their own centres.
                    if (i == 2 && WandMaterial.of(piece) != WandMaterial.SHARD) GL11.glRotatef(-45, 0, 0, 1);
                    GL11.glScalef(scale, scale, scale);
                    GL11.glTranslatef(-.5F, -.5F, 0);
                    ItemRenderer.renderItemIn2D(
                        Tessellator.instance,
                        icon.getMinU(),
                        icon.getMinV(),
                        icon.getMaxU(),
                        icon.getMaxV(),
                        icon.getIconWidth(),
                        icon.getIconHeight(),
                        .032F / scale);
                    GL11.glPopMatrix();
                }
            } finally {
                GL11.glPopMatrix();
            }
            if (work.working() || settle > 0) stream(tile, height - .014, end, progress, settle, time);
        } finally {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, oldX, oldY);
            GL11.glPopMatrix();
            GL11.glPopAttrib();
        }
    }

    private static float ease(float t) {
        float f = Math.max(0, Math.min(1, t));
        return f * f * (3 - 2 * f);
    }

    /** Sample a single moving strand each frame, so both ends follow their moving targets without a trail. */
    private static void stream(TileEntityArcaneWorkbench tile, double height, float end, float progress, float settle,
        float time) {
        WandAssembly work = tile.assembly;
        Minecraft mc = Minecraft.getMinecraft();
        IIcon[] frames = MagicMissileEffects.sparkleIcons();
        if (frames[0] == null) return;
        int dx = work.right(), dz = work.forward();
        double px = -end * dx, pz = -end * dz;
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glAlphaFunc(GL11.GL_GREATER, .005F);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        mc.getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setBrightness(15728880);
        if (work.working() && tile.getWorldObj()
            .getEntityByID(work.caster()) instanceof EntityPlayer mage) {
            Vec3 tip = CrystalFlowerEffects.tip(mc, mage);
            double x = tip.xCoord - tile.xCoord - .5, y = tip.yCoord - tile.yCoord, z = tip.zCoord - tile.zCoord - .5;
            double length = Math.sqrt((px - x) * (px - x) + (height - y) * (height - y) + (pz - z) * (pz - z));
            int count = Math.min(100, 10 + (int) (length * 19));
            for (int i = 0; i < count; i++) {
                double step = (i + time * 2.5) % count / count;
                // Perspective stretches the first few inches at the player's hand.
                double u = step * (.36 + .64 * step);
                if (u > progress * 7) continue;
                double bow = Math.sin(Math.PI * u);
                mote(t, frames, i, time, x + (px - x) * u, y + (height - y) * u - bow * .075, z + (pz - z) * u, 1);
            }
        }
        float close = work.working() ? 1 : ease(settle);
        for (int i = 0; i < 84; i++) {
            double u = (i + time * 2.6) % 84 / 84;
            if (work.working() && u > (progress - .12) * 4) continue;
            double angle = u * Math.PI * 5 - time * .18;
            double radius = .105 * close * Math.sin(Math.PI * Math.pow(u, .6));
            double axis = (2 * u - 1) * end;
            double side = Math.cos(angle) * radius / Math.sqrt(2);
            float alpha = (1 - ease(((float) u - .68F) / .32F)) * ease(close * 3);
            mote(
                t,
                frames,
                i,
                time,
                dx * axis - dz * side,
                height + radius * Math.sin(angle),
                dz * axis + dx * side,
                alpha);
        }
        t.draw();
    }

    private static void mote(Tessellator t, IIcon[] frames, int i, float time, double x, double y, double z,
        float alpha) {
        IIcon icon = frames[((int) (time * .75) + i * 7) % frames.length];
        float phase = .5F + .5F * (float) Math.sin(i * 47 + time * .42);
        float s = .016F + .018F * phase;
        t.setColorRGBA_F(.38F + phase * .46F, .67F + phase * .25F, 1, (.48F + .4F * phase) * alpha);
        float rx = ActiveRenderInfo.rotationX * s, rz = ActiveRenderInfo.rotationZ * s;
        float ux = ActiveRenderInfo.rotationYZ * s, uy = ActiveRenderInfo.rotationXZ * s,
            uz = ActiveRenderInfo.rotationXY * s;
        t.addVertexWithUV(x - rx - ux, y - uy, z - rz - uz, icon.getMaxU(), icon.getMaxV());
        t.addVertexWithUV(x - rx + ux, y + uy, z - rz + uz, icon.getMaxU(), icon.getMinV());
        t.addVertexWithUV(x + rx + ux, y + uy, z + rz + uz, icon.getMinU(), icon.getMinV());
        t.addVertexWithUV(x + rx - ux, y - uy, z + rz - uz, icon.getMinU(), icon.getMaxV());
    }
}
