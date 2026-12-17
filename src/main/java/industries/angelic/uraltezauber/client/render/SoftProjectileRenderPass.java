package industries.angelic.uraltezauber.client.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Shared post-composite, unlit pass: opaque cutouts first, then depth-tested soft projectiles without depth writes. */
@SideOnly(Side.CLIENT)
public final class SoftProjectileRenderPass {

    public static final SoftProjectileRenderPass INSTANCE = new SoftProjectileRenderPass();
    private static final Comparator<Submission> DRAW_ORDER = (first, second) -> compareDrawOrder(
        first.renderer.writesDepth(),
        first.entity.getDistanceSq(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ),
        second.renderer.writesDepth(),
        second.entity.getDistanceSq(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ));

    // Reuse submissions up to the largest visible batch; release entity/renderer references after every pass.
    private final List<Submission> submissions = new ArrayList<>();
    private int count;
    private final SpellAnimationClock animationClock = new SpellAnimationClock();

    public float animationSeconds() {
        return animationClock.seconds();
    }

    private SoftProjectileRenderPass() {}

    public interface Renderer {

        void renderDeferred(Entity entity, float partialTicks);

        /** Depth-writing renderers must restore all temporary cutout state before returning. */
        default boolean writesDepth() {
            return false;
        }
    }

    /** Submit from an entity/particle render callback; the normal renderer still owns visibility and lifetime. */
    public void enqueue(Entity entity, Renderer renderer) {
        if (entity.isDead || ShaderPackCompatibility.isShadowPass()) {
            return;
        }
        for (int index = 0; index < count; index++) {
            if (submissions.get(index).entity == entity) {
                return;
            }
        }
        if (count == submissions.size()) {
            submissions.add(new Submission());
        }
        Submission entry = submissions.get(count++);
        entry.entity = entity;
        entry.renderer = renderer;
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            Minecraft minecraft = Minecraft.getMinecraft();
            animationClock.frame(System.nanoTime(), minecraft.theWorld == null || minecraft.isGamePaused());
            clear();
        }
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (count == 0 && MagicLightSurface.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.theWorld == null) {
            clear();
            return;
        }
        // Establish cutout depth before any translucent effect, then sort all soft types together.
        // Only entities/particles submitted by the normal render callbacks enter this queue.
        List<Submission> active = submissions.subList(0, count);
        active.sort(DRAW_ORDER);

        // Angelica finalizes its composite and unbinds the shader program before dispatchRenderLast.
        // The main framebuffer retains scene depth, so foreground terrain/entities still occlude the effect.
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_TEXTURE_BIT
                | GL11.GL_LIGHTING_BIT);
        try {
            OpenGlHelper.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_FOG);
            GL11.glDisable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glDepthFunc(GL11.GL_LEQUAL);
            GL11.glDepthMask(false);
            GL11.glEnable(GL11.GL_BLEND);
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ZERO, GL11.GL_ONE);
            GL11.glShadeModel(GL11.GL_SMOOTH);
            for (Submission entry : active) {
                if (!entry.entity.isDead && entry.entity.worldObj == minecraft.theWorld) {
                    // Drawn here rather than in its entity pass, so what a sneaking click would let go pulses here
                    float pulse = DispelPreview.pulse(entry.entity);
                    if (pulse > 0) GreyPulse.begin(pulse);
                    try {
                        entry.renderer.renderDeferred(entry.entity, event.partialTicks);
                    } finally {
                        if (pulse > 0) GreyPulse.end();
                    }
                }
            }
            MagicLightSurface.draw(animationSeconds());
        } finally {
            clear();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private void clear() {
        MagicLightSurface.clear();
        for (int index = 0; index < count; index++) {
            Submission entry = submissions.get(index);
            entry.entity = null;
            entry.renderer = null;
        }
        count = 0;
    }

    static int compareDrawOrder(boolean firstWritesDepth, double firstDistanceSq, boolean secondWritesDepth,
        double secondDistanceSq) {
        int materialOrder = Boolean.compare(secondWritesDepth, firstWritesDepth);
        return materialOrder != 0 ? materialOrder : Double.compare(secondDistanceSq, firstDistanceSq);
    }

    private static final class Submission {

        private Entity entity;
        private Renderer renderer;
    }
}
