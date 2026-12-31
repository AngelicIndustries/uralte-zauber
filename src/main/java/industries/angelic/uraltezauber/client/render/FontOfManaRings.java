package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.entity.EntitySpellTotem;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** The ring of a Font of Mana on the ground around its totem, where allies take in mana from its harm. */
@SideOnly(Side.CLIENT)
public final class FontOfManaRings {

    private static final FontOfManaRings INSTANCE = new FontOfManaRings();
    private static final double LIFT = 0.04, SEEN = 64;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        World world = minecraft.theWorld;
        if (world == null || minecraft.renderViewEntity == null || ShaderPackCompatibility.isShadowPass()) return;
        boolean any = false;
        for (Object entity : world.loadedEntityList)
            if (entity instanceof EntitySpellTotem totem && totem.hasFont()) any = true;
        if (!any) return;
        float time = SoftProjectileRenderPass.INSTANCE.animationSeconds();
        float[] colour = SpellColours.colour(SpellIds.FONT_OF_MANA);
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_POLYGON_BIT
                | GL11.GL_LIGHTING_BIT);
        GL11.glPushMatrix();
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-1, -4);
            GL11.glTranslated(-RenderManager.renderPosX, -RenderManager.renderPosY, -RenderManager.renderPosZ);
            for (Object entity : world.loadedEntityList) {
                if (!(entity instanceof EntitySpellTotem totem) || !totem.hasFont()
                    || totem.getDistanceSqToEntity(minecraft.renderViewEntity) > SEEN * SEEN) continue;
                double ground = ChannelWorldOverlay.ground(world, totem.posX, totem.posY + 0.5, totem.posZ);
                double y = (Double.isNaN(ground) ? totem.posY : ground) + LIFT;
                // A ring a sneaking click would let go pulses grey with its totem
                float pulse = DispelPreview.pulse(totem);
                if (pulse > 0) GreyPulse.begin(pulse);
                try {
                    ChannelWorldOverlay
                        .groundRing(totem.posX, y, totem.posZ, totem.getFontRadius(), 0.12, time, 0.7F, colour);
                } finally {
                    if (pulse > 0) GreyPulse.end();
                }
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private FontOfManaRings() {}
}
