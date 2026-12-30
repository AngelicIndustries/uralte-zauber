package industries.angelic.uraltezauber.client.particle;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import industries.angelic.uraltezauber.api.scroll.SpellScrollItem;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.client.audio.ContinuousSpellSounds;
import industries.angelic.uraltezauber.client.render.SoftProjectileRenderPass;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** One refreshed beam per channel. No stack of stationary beam fragments accumulating at the wand. */
public final class ChannelBeamEffects {

    public static final ChannelBeamEffects INSTANCE = new ChannelBeamEffects();
    private static final Map<Long, Beam> ACTIVE = new HashMap<>();

    @cpw.mods.fml.common.eventhandler.SubscribeEvent
    public void unload(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.world.isRemote) ACTIVE.values()
            .removeIf(beam -> beam.worldObj == event.world);
    }

    public static void spawn(boolean guardian, EntityLivingBase caster, Entity target, Vec3 start, Vec3 end,
        float scale) {
        var world = Minecraft.getMinecraft().theWorld;
        if (world == null) return;
        // Do not resurrect a released local beam from packets already in flight.
        if (caster != null && caster == Minecraft.getMinecraft().thePlayer && !localChannelActive(guardian)) return;
        long key = caster == null ? Long.MIN_VALUE : (((long) caster.getEntityId() << 1) | (guardian ? 1 : 0));
        ACTIVE.values()
            .removeIf(beam -> beam.isDead || beam.worldObj != world);
        Beam beam = key == Long.MIN_VALUE ? null : ACTIVE.get(key);
        if (beam == null) {
            beam = new Beam(world, guardian, caster, key, start, end);
            if (key != Long.MIN_VALUE) ACTIVE.put(key, beam);
            Minecraft.getMinecraft().effectRenderer.addEffect(beam);
        }
        beam.scale = scale;
        beam.refresh(target, start, end);
        if (guardian) {
            double along = world.rand.nextDouble();
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicBubbleFX(
                    world,
                    start.xCoord + (end.xCoord - start.xCoord) * along,
                    start.yCoord + (end.yCoord - start.yCoord) * along,
                    start.zCoord + (end.zCoord - start.zCoord) * along));
        }
    }

    private static boolean localChannelActive(boolean guardian) {
        var mc = Minecraft.getMinecraft();
        var player = mc.thePlayer;
        if (player == null || mc.currentScreen != null || !mc.gameSettings.keyBindUseItem.getIsKeyPressed())
            return false;
        var held = PlayerHandCompat.getItem(player, PlayerHandCompat.getActiveHand(player));
        if (held == null) return false;
        ResourceLocation expected = guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION;
        if (held.getItem() instanceof WandItem wand)
            return expected.equals(WandData.getSelectedSpell(held, wand.getSpellSlotCount(held)));
        return held.getItem() instanceof SpellScrollItem scroll && expected.equals(scroll.getSpellId(held));
    }

    private static final class Beam extends EntityFX implements SoftProjectileRenderPass.Renderer {

        private static final ResourceLocation TEXTURE = new ResourceLocation(
            "uraltezauber:textures/entity/guardian_beam.png");
        private final boolean guardian;
        private final EntityLivingBase caster;
        private final long key;
        private Entity target;
        private Vec3 start, end;
        private int stale;
        private float scale;
        private boolean confirmedChannel;

        Beam(World world, boolean guardian, EntityLivingBase caster, long key, Vec3 start, Vec3 end) {
            super(world, start.xCoord, start.yCoord, start.zCoord);
            this.guardian = guardian;
            this.caster = caster;
            this.key = key;
            this.start = start;
            this.end = end;
            noClip = true;
            ignoreFrustumCheck = true;
        }

        void refresh(Entity target, Vec3 start, Vec3 end) {
            this.target = target;
            this.start = start;
            this.end = end;
            stale = 0;
            boundingBox.setBounds(
                Math.min(start.xCoord, end.xCoord) - .4,
                Math.min(start.yCoord, end.yCoord) - .4,
                Math.min(start.zCoord, end.zCoord) - .4,
                Math.max(start.xCoord, end.xCoord) + .4,
                Math.max(start.yCoord, end.yCoord) + .4,
                Math.max(start.zCoord, end.zCoord) + .4);
        }

        @Override
        public void onUpdate() {
            particleAge++;
            if (++stale > 3 || channelEnded()) {
                setDead();
                ACTIVE.remove(key, this);
            }
        }

        private boolean channelEnded() {
            if (caster == null) return false; // Positional beams retain the packet timeout.
            if (caster.isDead) return true;
            if (caster == Minecraft.getMinecraft().thePlayer && !localChannelActive(guardian)) return true;
            boolean casting = ContinuousSpellSounds.INSTANCE
                .isCasting(caster.getEntityId(), guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION);
            // First beam packet precedes the initial cast-state packet on the server.
            if (casting) confirmedChannel = true;
            return confirmedChannel && !casting;
        }

        @Override
        public int getFXLayer() {
            return 0;
        }

        @Override
        public void renderParticle(Tessellator t, float partial, float a, float b, float c, float d, float e) {
            if (channelEnded()) return;
            SoftProjectileRenderPass.INSTANCE.enqueue(this, this);
        }

        @Override
        public void renderDeferred(Entity entity, float partial) {
            if (channelEnded()) return;
            Vec3 from = start, to = end;
            if (caster == Minecraft.getMinecraft().thePlayer) {
                var tip = WandCastingDiagnostics.latestRenderedTip(
                    Minecraft.getMinecraft().thePlayer,
                    guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION,
                    PlayerHandCompat.getActiveHand(Minecraft.getMinecraft().thePlayer));
                if (tip != null) from = tip;
            }
            if (target != null && !target.isDead) to = Vec3.createVectorHelper(
                target.prevPosX + (target.posX - target.prevPosX) * partial,
                target.prevPosY + (target.posY - target.prevPosY) * partial
                    + target.height * .5
                    + target.boundingBox.minY
                    - target.posY,
                target.prevPosZ + (target.posZ - target.prevPosZ) * partial);
            double dx = to.xCoord - from.xCoord, dy = to.yCoord - from.yCoord, dz = to.zCoord - from.zCoord,
                length = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (length < .001) return;
            double time = particleAge + partial;
            float fade = (float) Math.max(0, Math.min(1, (4 - stale - partial) / 2));
            GL11.glPushAttrib(
                GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_TEXTURE_BIT);
            GL11.glPushMatrix();
            try {
                GL11.glTranslated(
                    from.xCoord - RenderManager.renderPosX,
                    from.yCoord - RenderManager.renderPosY,
                    from.zCoord - RenderManager.renderPosZ);
                GL11.glRotated(Math.toDegrees(Math.atan2(dx, dz)), 0, 1, 0);
                GL11.glRotated(-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))), 1, 0, 0);
                var t = Tessellator.instance;
                if (guardian) {
                    Minecraft.getMinecraft()
                        .getTextureManager()
                        .bindTexture(TEXTURE);
                    GL11.glRotated(time, 0, 0, 1);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                    float charge = (float) ((time % 50) / 50);
                    charge *= charge;
                    // Keep the blue end of the charge visible against the night sky.
                    float glow = .18F + .12F * (scale - 1);
                    charge += glow * (1 - charge);
                    t.startDrawingQuads();
                    t.setColorRGBA_F(
                        (64 + 191 * charge) / 255,
                        (32 + 191 * charge) / 255,
                        (162 - 98 * charge) / 255,
                        fade);
                    for (int plane = 0; plane < 2; plane++) for (int corner = 0; corner < 4; corner++) {
                        double side = (corner == 0 || corner == 3 ? -.15 : .15) * scale, z = corner < 2 ? 0 : length;
                        t.addVertexWithUV(
                            plane == 0 ? side : 0,
                            plane == 1 ? side : 0,
                            z,
                            side < 0 ? 0 : .5,
                            time * .3 + z * 2);
                    }
                    t.draw();
                } else {
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
                    double width = (.14 + Math.sin(time * .2) * .01) * scale;
                    t.startDrawingQuads();
                    for (int plane = 0; plane < 2; plane++)
                        for (int strip = 0; strip < 32; strip++) for (int corner = 0; corner < 4; corner++) {
                            double n = (strip + (corner == 1 || corner == 2 ? 1 : 0)) / 16.0 - 1;
                            float alpha = (float) (Math.exp(-n * n * 7) * (1 - Math.abs(n))) * fade;
                            float core = (float) Math.exp(-n * n * 90) * .75F;
                            t.setColorRGBA_F(1, .7F + .3F * core, .2F + .8F * core, alpha);
                            t.addVertex(
                                plane == 0 ? n * width : 0,
                                plane == 1 ? n * width : 0,
                                corner < 2 ? 0 : length);
                        }
                    t.draw();
                }
            } finally {
                GL11.glPopMatrix();
                GL11.glPopAttrib();
            }
        }
    }

    private ChannelBeamEffects() {}
}
