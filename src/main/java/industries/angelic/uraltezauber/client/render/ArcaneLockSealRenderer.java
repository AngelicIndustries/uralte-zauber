package industries.angelic.uraltezauber.client.render;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.protection.ArcaneLocks;
import industries.angelic.uraltezauber.common.protection.MobileArcaneLocks;

/** A fine-lined, luminous ward attached to the actual chest latch, drawn against finished scene depth. */
public final class ArcaneLockSealRenderer {

    public static final ArcaneLockSealRenderer INSTANCE = new ArcaneLockSealRenderer();
    private final List<TileEntityChest> visible = new ArrayList<>();
    private final Map<TileEntityChest, Animation> animations = new WeakHashMap<>();
    private final Map<Entity, Animation> mobileAnimations = new WeakHashMap<>();
    private final Map<Entity, FloatBuffer> mobileMatrices = new WeakHashMap<>();
    private final List<Entity> visibleMobile = new ArrayList<>();
    private Entity mobileRenderContext;
    private static final double TAU = Math.PI * 2;
    private static final ResourceLocation GLYPHS = new ResourceLocation("minecraft", "textures/font/ascii_sga.png");
    private static final String RUNES = "arcanese";
    private static final int ASSEMBLED_TICK = 20;
    private static final int SHATTER_TICK = 20;

    private ArcaneLockSealRenderer() {}

    public void enqueue(TileEntityChest chest) {
        if (mobileRenderContext != null) {
            enqueueMobile(chest);
            return;
        }
        if (!chest.hasWorldObj() || ShaderPackCompatibility.isShadowPass()
            || chest.adjacentChestXNeg != null
            || chest.adjacentChestZNeg != null) return;
        long now = chest.getWorldObj()
            .getTotalWorldTime();
        Animation animation = animations.get(chest);
        // Unlocking removes the real lock immediately, but its visual release must be allowed to finish.
        if (!locked(chest) && (animation == null || animation.kind != Kind.UNLOCKING || animation.finished(now))) {
            animations.remove(chest);
            return;
        }
        if (animation == null) {
            animation = new Animation();
            animations.put(chest, animation);
        }
        int motion = Float.compare(chest.lidAngle, chest.prevLidAngle);
        if (motion != 0 && motion != animation.lidMotion && (animation.kind == Kind.PULSE || animation.finished(now)))
            animation.start(now, Kind.PULSE);
        animation.lidMotion = motion;
        if (!animation.finished(now) && !visible.contains(chest)) visible.add(chest);
    }

    /** Scoped by the vehicle's contents renderer, including nested inventory-style chest rendering. */
    public Entity swapMobileContext(Entity vehicle) {
        Entity previous = mobileRenderContext;
        mobileRenderContext = vehicle;
        return previous;
    }

    public boolean needsMobileCapture(Entity vehicle) {
        Animation animation = mobileAnimations.get(vehicle);
        return animation != null && !animation.finished(vehicle.worldObj.getTotalWorldTime())
            && (MobileArcaneLocks.isLocked(vehicle) || animation.kind == Kind.UNLOCKING);
    }

    private void enqueueMobile(TileEntityChest displayChest) {
        Entity vehicle = mobileRenderContext;
        if (vehicle.isDead || ShaderPackCompatibility.isShadowPass()) return;
        Animation animation = mobileAnimations.get(vehicle);
        if (animation == null || animation.finished(vehicle.worldObj.getTotalWorldTime())
            || !MobileArcaneLocks.isLocked(vehicle) && animation.kind != Kind.UNLOCKING) return;
        if (visibleMobile.contains(vehicle)) return; // EFR also renders contents in its water-mask pass.
        FloatBuffer matrix = mobileMatrices.computeIfAbsent(vehicle, ignored -> BufferUtils.createFloatBuffer(16));
        GL11.glPushMatrix();
        try {
            // A worldless display chest faces +Z; its parent matrix already includes vehicle rocking,
            // minecart rail pitch, display-block rotation/scale, and EFR's boat/raft chest offsets.
            GL11.glTranslated(.5, .5625, 1.015625);
            matrix.clear();
            GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, matrix);
            visibleMobile.add(vehicle);
        } finally {
            GL11.glPopMatrix();
        }
    }

    public void transition(Entity vehicle, boolean locked) {
        animateMobile(vehicle, locked ? Kind.LOCKING : Kind.UNLOCKING);
    }

    public void pulse(Entity vehicle) {
        animateMobile(vehicle, Kind.PULSE);
    }

    private void animateMobile(Entity vehicle, Kind kind) {
        Animation animation = mobileAnimations.computeIfAbsent(vehicle, ignored -> new Animation());
        long now = vehicle.worldObj.getTotalWorldTime();
        if (kind == Kind.PULSE && animation.kind != Kind.PULSE && !animation.finished(now)) return;
        animation.start(now, kind);
    }

    /** Called on the client thread only, after the server denies an opening attempt. */
    public void pulse(World world, int x, int y, int z) {
        animate(world, x, y, z, Kind.PULSE);
    }

    public void transition(World world, int x, int y, int z, boolean locked) {
        animate(world, x, y, z, locked ? Kind.LOCKING : Kind.UNLOCKING);
    }

    private void animate(World world, int x, int y, int z, Kind kind) {
        if (!(world.getTileEntity(x, y, z) instanceof TileEntityChest chest)) return;
        chest.checkForAdjacentChests();
        if (chest.adjacentChestXNeg != null) chest = chest.adjacentChestXNeg;
        else if (chest.adjacentChestZNeg != null) chest = chest.adjacentChestZNeg;
        Animation animation = animations.computeIfAbsent(chest, ignored -> new Animation());
        long now = world.getTotalWorldTime();
        // A denied click during assembly must not replace the transition and swallow its timed sound.
        if (kind == Kind.PULSE && animation.kind != Kind.PULSE && !animation.finished(now)) return;
        animation.start(now, kind);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) {
            animations.clear();
            visible.clear();
            mobileAnimations.clear();
            mobileMatrices.clear();
            visibleMobile.clear();
            mobileRenderContext = null;
        }
    }

    private static boolean locked(TileEntityChest chest) {
        return ArcaneLocks.isClientLocked(chest) || ArcaneLocks.isClientLocked(chest.adjacentChestXPos)
            || ArcaneLocks.isClientLocked(chest.adjacentChestZPos);
    }

    @SubscribeEvent
    public void beginFrame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            visible.clear();
            visibleMobile.clear();
        }
    }

    @SubscribeEvent
    public void tickSounds(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var world = Minecraft.getMinecraft().theWorld;
        if (world == null) return;
        for (var entry : animations.entrySet()) {
            TileEntityChest chest = entry.getKey();
            Animation animation = entry.getValue();
            if (animation.soundPlayed || chest.isInvalid() || chest.getWorldObj() != world) continue;
            long age = world.getTotalWorldTime() - animation.started;
            int soundTick = animation.kind == Kind.LOCKING ? ASSEMBLED_TICK : SHATTER_TICK;
            if (age < soundTick) continue;
            animation.soundPlayed = true;
            if (animation.finished(world.getTotalWorldTime()) || animation.kind == Kind.LOCKING && !locked(chest))
                continue;
            // Tick-owned, not render-owned: once per cast, including when the chest is off-screen.
            world.playSound(
                chest.xCoord + .5 + (chest.adjacentChestXPos != null ? .5 : 0),
                chest.yCoord + .5625,
                chest.zCoord + .5 + (chest.adjacentChestZPos != null ? .5 : 0),
                EtFuturumAssets.soundOrFallback("entity.ender_eye.death", "uraltezauber:spell.arcane_lock"),
                1,
                1,
                false);
        }
        for (var entry : mobileAnimations.entrySet()) {
            Entity vehicle = entry.getKey();
            Animation animation = entry.getValue();
            if (animation.soundPlayed || vehicle.isDead || vehicle.worldObj != world) continue;
            int soundTick = animation.kind == Kind.LOCKING ? ASSEMBLED_TICK : SHATTER_TICK;
            if (world.getTotalWorldTime() - animation.started < soundTick) continue;
            animation.soundPlayed = true;
            if (animation.finished(world.getTotalWorldTime())
                || animation.kind == Kind.LOCKING && !MobileArcaneLocks.isLocked(vehicle)) continue;
            world.playSound(
                vehicle.posX,
                vehicle.posY,
                vehicle.posZ,
                EtFuturumAssets.soundOrFallback("entity.ender_eye.death", "uraltezauber:spell.arcane_lock"),
                1,
                1,
                false);
        }
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        if (visible.isEmpty() && visibleMobile.isEmpty()) return;
        var world = Minecraft.getMinecraft().theWorld;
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
            for (var chest : visible) {
                if (chest.getWorldObj() != world || chest.isInvalid()) continue;
                double distance = chest
                    .getDistanceFrom(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ);
                if (distance > 32 * 32) continue;
                float fade = (float) Math.min(1, (32 - Math.sqrt(distance)) / 8);
                Animation animation = animations.get(chest);
                if (animation == null) continue;
                if (!locked(chest) && animation.kind != Kind.UNLOCKING) continue;
                double age = world.getTotalWorldTime() - animation.started + event.partialTicks;
                float envelope = smooth((float) (age / (animation.kind == Kind.UNLOCKING ? 2 : 4)))
                    * smooth((float) ((animation.kind.duration - age) / 10));
                if (envelope > .001F) renderSeal(chest, event.partialTicks, fade * envelope, age, animation.kind);
            }
            for (Entity vehicle : visibleMobile) {
                if (vehicle.isDead || vehicle.worldObj != world) continue;
                Animation animation = mobileAnimations.get(vehicle);
                FloatBuffer matrix = mobileMatrices.get(vehicle);
                if (animation == null || matrix == null
                    || !MobileArcaneLocks.isLocked(vehicle) && animation.kind != Kind.UNLOCKING) continue;
                double distance = vehicle
                    .getDistance(RenderManager.renderPosX, RenderManager.renderPosY, RenderManager.renderPosZ);
                if (distance > 32) continue;
                double age = world.getTotalWorldTime() - animation.started + event.partialTicks;
                float fade = (float) Math.min(1, (32 - distance) / 8)
                    * smooth((float) (age / (animation.kind == Kind.UNLOCKING ? 2 : 4)))
                    * smooth((float) ((animation.kind.duration - age) / 10));
                if (fade <= .001F) continue;
                GL11.glPushMatrix();
                try {
                    matrix.rewind();
                    GL11.glLoadMatrix(matrix);
                    renderSealGeometry(world.getTotalWorldTime() + event.partialTicks, fade, age, animation.kind);
                } finally {
                    GL11.glPopMatrix();
                }
            }
        } finally {
            visible.clear();
            visibleMobile.clear();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
    }

    private static float smooth(float value) {
        value = Math.max(0, Math.min(1, value));
        return value * value * (3 - 2 * value);
    }

    private static void renderSeal(TileEntityChest chest, float partial, float fade, double age, Kind kind) {
        int facing = chest.getBlockMetadata();
        double nx = facing == 4 ? -1 : facing == 5 ? 1 : 0;
        double nz = facing == 2 ? -1 : facing == 3 ? 1 : 0;
        if (nx == 0 && nz == 0) return;
        double cx = chest.xCoord + .5 + (chest.adjacentChestXPos != null ? .5 : 0);
        double cz = chest.zCoord + .5 + (chest.adjacentChestZPos != null ? .5 : 0);
        float lid = chest.prevLidAngle + (chest.lidAngle - chest.prevLidAngle) * partial;
        lid = 1 - (1 - lid) * (1 - lid) * (1 - lid);
        double angle = lid * Math.PI / 2;
        // ModelChest's hinge sits 1/16 from the back; the latch rotates with its lid.
        double forward = .953125 * Math.cos(angle) - .4375;
        double cy = chest.yCoord + .5625 + .953125 * Math.sin(angle);
        double time = chest.getWorldObj()
            .getTotalWorldTime() + partial;
        GL11.glPushMatrix();
        try {
            GL11.glTranslated(
                cx + nx * forward - RenderManager.renderPosX,
                cy - RenderManager.renderPosY,
                cz + nz * forward - RenderManager.renderPosZ);
            GL11.glRotated(Math.toDegrees(Math.atan2(nx, nz)), 0, 1, 0);
            GL11.glRotated(-Math.toDegrees(angle), 1, 0, 0);
            renderSealGeometry(time, fade, age, kind);
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void renderSealGeometry(double time, float fade, double age, Kind kind) {
        // Ease into alignment, keep turning slowly, then rotate away as the seal fades.
        // Opposite signs separate the inner arcs from the outer circle and its glyphs; radii stay fixed.
        double revealTurn = (smooth((float) (age / 7)) - 1 + smooth((float) ((age - 14) / 10))) * Math.PI * .65;
        // The seal is visible for only 24 ticks: use roughly 90/60 degrees per second so
        // the base counter-rotation remains legible between its entry and exit turns.
        double innerRotation = -time * .08 - revealTurn;
        double outerRotation = time * .055 + revealTurn;
        if (kind == Kind.LOCKING) {
            double progress = Math.max(0, Math.min(1, age / ASSEMBLED_TICK));
            // Zero extra angular velocity AND acceleration at the handoff. Assembly turns in the
            // same direction as the base spin instead of slowing through zero and reversing near the end.
            double completion = progress * progress * progress * (progress * (progress * 6 - 15) + 10);
            double seatTurn = (1 - completion) * Math.PI;
            innerRotation = -time * .08 + seatTurn;
            outerRotation = time * .055 - seatTurn;
        } else if (kind == Kind.UNLOCKING) {
            // Let the intact plate spin before release, then freeze its parent orientation for independent debris.
            double plateTime = time - age + Math.min(age, SHATTER_TICK);
            innerRotation = -plateTime * .08;
            outerRotation = plateTime * .055;
        }
        if (kind != Kind.PULSE) {
            renderFragments(age, kind, fade, innerRotation, outerRotation, 0xff0000, 1);
            return;
        }
        runes(innerRotation, outerRotation, fade, 0xff0000, 1);
    }

    /** Unit-diameter, persistent seal. The caller controls its orientation and the release envelope. */
    public static void drawWard(double time, int rgb, double age, double release, float fade) {
        GL11.glPushMatrix();
        try {
            double inner = -time * .026, outer = time * .016;
            GL11.glScaled(2, 2, 2);
            if (release >= 0) {
                // Start at the shatter frame so a doorway opens visibly as soon as collision stops.
                renderFragments(
                    SHATTER_TICK + release,
                    Kind.UNLOCKING,
                    fade,
                    inner + release * .026,
                    outer - release * .016,
                    rgb,
                    2.5);
            } else if (age < ASSEMBLED_TICK) {
                double progress = smooth((float) (age / ASSEMBLED_TICK));
                double turn = (1 - progress) * Math.PI;
                // Keep the incoming fragments near a door-sized opening.
                double scale = 1 / (1 + 2.5 * (1 - progress));
                GL11.glScaled(scale, scale, scale);
                renderFragments(
                    age,
                    Kind.LOCKING,
                    fade * smooth((float) (age / 4)),
                    inner + turn,
                    outer - turn,
                    rgb,
                    2.5);
            } else {
                runes(inner, outer, fade, rgb, 2.5);
            }
        } finally {
            GL11.glPopMatrix();
        }
    }

    private static void runes(double innerRotation, double outerRotation, float fade, int rgb, double thickness) {
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        var t = Tessellator.instance;
        t.startDrawingQuads();
        for (int pass = 0; pass < 2; pass++) {
            double width = (pass == 0 ? .016 : .0045) * thickness;
            float alpha = fade * (pass == 0 ? .12F : .85F);
            t.setColorRGBA_F(r, g, b, alpha);
            ring(t, .145, width, innerRotation, innerRotation + TAU, 64);
            for (int i = 0; i < 4; i++) {
                double rotation = innerRotation + i * TAU / 4;
                ring(t, .174, width, rotation, rotation + TAU * .14, 12);
            }
            for (int i = 0; i < 8; i++) {
                double rotation = outerRotation + i * TAU / 8;
                ring(t, .245, width, rotation + .10, rotation + .59, 8);
            }
        }
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(GLYPHS);
        // Sample the same Standard Galactic Alphabet atlas used by the vanilla enchanting GUI.
        t.startDrawingQuads();
        for (int i = 0; i < RUNES.length(); i++) {
            t.setColorRGBA_F(r, g, b, fade * .9F);
            glyph(t, outerRotation + i * TAU / RUNES.length(), RUNES.charAt(i));
        }
        t.draw();
    }

    private static void renderFragments(double age, Kind kind, float fade, double inner, double outer, int rgb,
        double thickness) {
        float r = (rgb >> 16 & 255) / 255F, g = (rgb >> 8 & 255) / 255F, b = (rgb & 255) / 255F;
        var t = Tessellator.instance;
        // One reusable transform for this draw; no particle entities, per-vertex allocations, or random flicker.
        var pose = new FragmentPose();
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        t.startDrawingQuads();
        for (int pass = 0; pass < 2; pass++) {
            double width = (pass == 0 ? .016 : .0045) * thickness;
            t.setColorRGBA_F(r, g, b, fade * (pass == 0 ? .12F : .85F));
            for (int i = 0; i < 16; i++) {
                double start = inner + i * TAU / 16;
                fragmentArc(t, pose, .145, width, start, start + TAU / 16, 4, i, age, kind);
            }
            for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
                double start = inner + i * TAU / 4 + j * TAU * .14 / 3;
                fragmentArc(t, pose, .174, width, start, start + TAU * .14 / 3, 4, 16 + i * 3 + j, age, kind);
            }
            for (int i = 0; i < 8; i++) for (int j = 0; j < 2; j++) {
                double start = outer + i * TAU / 8 + .10 + j * .245;
                fragmentArc(t, pose, .245, width, start, start + .245, 4, 28 + i * 2 + j, age, kind);
            }
        }
        t.draw();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(GLYPHS);
        t.startDrawingQuads();
        t.setColorRGBA_F(r, g, b, fade * .9F);
        for (int i = 0; i < RUNES.length(); i++) {
            double angle = outer + i * TAU / RUNES.length(), c = Math.cos(angle), s = Math.sin(angle);
            char letter = RUNES.charAt(i);
            // Two triangles retain the original glyph UVs, then separate into independent shards on release.
            for (int half = 0; half < 2; half++) {
                pose.set(-s * .209, c * .209, 44 + i * 2 + (kind == Kind.UNLOCKING ? half : 0), age, kind);
                for (int vertex = 0; vertex < 4; vertex++) {
                    int corner = half == 0 ? Math.min(vertex, 2) : vertex == 0 ? 0 : vertex == 1 ? 2 : 3;
                    boolean right = corner == 1 || corner == 2, top = corner >= 2;
                    double x = right ? .023 : -.023, y = .209 + (top ? .023 : -.023);
                    pose.vertex(
                        t,
                        c * x - s * y,
                        s * x + c * y,
                        (letter % 16) / 16.0 + (right ? 7.99 : .01) / 128.0,
                        (letter / 16) / 16.0 + (top ? .01 : 7.99) / 128.0);
                }
            }
        }
        t.draw();
    }

    private static void fragmentArc(Tessellator t, FragmentPose pose, double radius, double width, double start,
        double end, int steps, int id, double age, Kind kind) {
        double midpoint = (start + end) / 2;
        pose.set(Math.cos(midpoint) * radius, Math.sin(midpoint) * radius, id, age, kind);
        for (int i = 0; i < steps; i++) {
            double a = start + (end - start) * i / steps, b = start + (end - start) * (i + 1) / steps;
            pose.vertex(t, Math.cos(a) * (radius - width / 2), Math.sin(a) * (radius - width / 2), 0, 0);
            pose.vertex(t, Math.cos(b) * (radius - width / 2), Math.sin(b) * (radius - width / 2), 0, 0);
            pose.vertex(t, Math.cos(b) * (radius + width / 2), Math.sin(b) * (radius + width / 2), 0, 0);
            pose.vertex(t, Math.cos(a) * (radius + width / 2), Math.sin(a) * (radius + width / 2), 0, 0);
        }
    }

    private static final class FragmentPose {

        private double cx, cy, tx, ty, tz, spinCos, spinSin, tiltCos, tiltSin;

        private void set(double x, double y, int id, double age, Kind kind) {
            cx = x;
            cy = y;
            double variation = ((id * 37 + 11) % 101) / 100.0;
            double sign = (id & 1) == 0 ? 1 : -1;
            double spin, tilt;
            if (kind == Kind.LOCKING) {
                double spread = 1 - smooth((float) ((age - variation * 3) / (ASSEMBLED_TICK - 3)));
                // Centroids begin on a plate about 3.5 times wider, retaining each piece's original size.
                tx = x * 2.5 * spread;
                ty = y * 2.5 * spread;
                tz = (.10 + variation * .12) * spread;
                spin = sign * spread * (1 + variation) * Math.PI / 2;
                tilt = sign * spread * .55;
            } else {
                double flight = Math.max(0, age - SHATTER_TICK - variation * 1.5) / 20;
                double radial = flight * (2.1 + variation * 2.4), sideways = sign * flight * .48;
                tx = x * radial - y * sideways;
                ty = y * radial + x * sideways - .32 * flight * flight;
                // Keep debris outside the chest face while giving fragments depth and tumbling motion.
                tz = flight * (.10 + variation * .35);
                spin = sign * flight * (2 + variation * 5);
                tilt = sign * flight * (1 + variation * 3);
            }
            spinCos = Math.cos(spin);
            spinSin = Math.sin(spin);
            tiltCos = Math.cos(tilt);
            tiltSin = Math.sin(tilt);
        }

        private void vertex(Tessellator t, double x, double y, double u, double v) {
            double dx = x - cx, dy = y - cy;
            double rx = dx * spinCos - dy * spinSin, ry = dx * spinSin + dy * spinCos;
            t.addVertexWithUV(cx + tx + rx, cy + ty + ry * tiltCos, tz + ry * tiltSin, u, v);
        }
    }

    private static void ring(Tessellator t, double radius, double width, double start, double end, int steps) {
        for (int i = 0; i < steps; i++) {
            double a = start + (end - start) * i / steps, b = start + (end - start) * (i + 1) / steps;
            stroke(t, Math.cos(a) * radius, Math.sin(a) * radius, Math.cos(b) * radius, Math.sin(b) * radius, width);
        }
    }

    private static void glyph(Tessellator t, double angle, char letter) {
        double u = (letter % 16) / 16.0, v = (letter / 16) / 16.0;
        double c = Math.cos(angle), s = Math.sin(angle);
        for (int corner = 0; corner < 4; corner++) {
            boolean right = corner == 1 || corner == 2, top = corner >= 2;
            double x = right ? .023 : -.023, y = .209 + (top ? .023 : -.023);
            t.addVertexWithUV(
                c * x - s * y,
                s * x + c * y,
                0,
                u + (right ? 7.99 : .01) / 128.0,
                v + (top ? .01 : 7.99) / 128.0);
        }
    }

    private static final class Animation {

        private long started = Long.MIN_VALUE / 2;
        private int lidMotion;
        private Kind kind = Kind.PULSE;
        private boolean soundPlayed = true;

        private void start(long time, Kind kind) {
            started = time;
            this.kind = kind;
            soundPlayed = kind == Kind.PULSE;
        }

        private boolean finished(long time) {
            return time - started >= kind.duration;
        }
    }

    private enum Kind {

        PULSE(24),
        LOCKING(50),
        UNLOCKING(45);

        private final int duration;

        Kind(int duration) {
            this.duration = duration;
        }
    }

    private static void stroke(Tessellator t, double x1, double y1, double x2, double y2, double width) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        if (length < 1e-6) return;
        double dx = -(y2 - y1) / length * width / 2, dy = (x2 - x1) / length * width / 2;
        t.addVertex(x1 - dx, y1 - dy, 0);
        t.addVertex(x2 - dx, y2 - dy, 0);
        t.addVertex(x2 + dx, y2 + dy, 0);
        t.addVertex(x1 + dx, y1 + dy, 0);
    }
}
