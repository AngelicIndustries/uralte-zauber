package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.audio.ContinuousSpellSounds;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;
import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class TimeSpellEffects {

    private static final TimeSpellEffects INSTANCE = new TimeSpellEffects();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    public static void dilation(Entity target) {
        if (MagicMissileEffects.sparkleIcons()[0] == null) return;
        var world = target.worldObj;
        double dx = (world.rand.nextDouble() - .5) * Math.max(.3, target.width) * 2;
        double dy = (world.rand.nextDouble() - .5) * Math.max(.3, target.height);
        double dz = (world.rand.nextDouble() - .5) * Math.max(.3, target.width) * 2;
        Minecraft.getMinecraft().effectRenderer.addEffect(
            new EntityMagicSparkleFX(
                world,
                target.posX + dx,
                target.boundingBox.minY + target.height / 2 + dy,
                target.posZ + dz,
                -dx / 15,
                -dy / 15,
                -dz / 15,
                15,
                MagicMissileEffects.sparkleIcons(),
                .36F,
                .89F,
                .73F,
                .2F,
                .5F,
                .6F));
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        var mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || mc.theWorld == null || MagicMissileEffects.sparkleIcons()[0] == null)
            return;
        for (Object object : mc.theWorld.playerEntities) if (object instanceof EntityPlayer player
            && ContinuousSpellSounds.INSTANCE.isCasting(player.getEntityId(), SpellIds.SPEED_TIME)) {
                for (int i = 0; i < 2; i++) {
                    double x = player.posX + 2 + (mc.theWorld.rand.nextDouble() - .5) * 2;
                    double y = player.boundingBox.minY + player.height / 2 + (mc.theWorld.rand.nextDouble() - .5) * 2;
                    double z = player.posZ + (mc.theWorld.rand.nextDouble() - .5) * 2;
                    mc.effectRenderer.addEffect(
                        new EntityMagicSparkleFX(
                            mc.theWorld,
                            x,
                            y,
                            z,
                            -.25,
                            0,
                            0,
                            16,
                            MagicMissileEffects.sparkleIcons(),
                            1,
                            1,
                            1,
                            .6F,
                            .8F,
                            1));
                    org.fentanylsolutions.uraltezauber.client.render.FirebombShockwaves
                        .spawnFlash(mc.theWorld, x, y, z, .6F, .85F, 1, .5F);
                }
            }
    }

    @SubscribeEvent
    public void screen(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HELMET
            || !TimeDilation.host(Minecraft.getMinecraft().thePlayer)) return;
        float width = event.resolution.getScaledWidth(), height = event.resolution.getScaledHeight();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        try {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) for (int corner = 0; corner < 4; corner++) {
                float u = (x + (corner == 1 || corner == 2 ? 1 : 0)) / 8F, v = (y + (corner >= 2 ? 1 : 0)) / 8F;
                float edge = (float) Math.pow(Math.max(Math.abs(u - .5) * 2, Math.abs(v - .5) * 2), 3);
                t.setColorRGBA_F(.12F, .25F, .48F, .035F + .2F * edge);
                t.addVertex(u * width, v * height, -90);
            }
            t.draw();
        } finally {
            GL11.glPopAttrib();
        }
    }

    private TimeSpellEffects() {}
}
