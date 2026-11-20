package org.fentanylsolutions.uraltezauber.client.render;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.client.input.ChannelControls;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.magic.TelekinesisChannel;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * A magical overlay in the world for the shown channelled spell. For a projectile: where it would strike, lit up; that
 * point dropped to the ground and marked there, with a thread between the two; and a creature it would hit, outlined
 * in a magical rim.
 * For a spell covering an area around its caster: that circle on the ground.
 */
public final class ChannelWorldOverlay {

    private static final ChannelWorldOverlay INSTANCE = new ChannelWorldOverlay();
    private static final double LIFT = 0.04;
    private static final int GROUND_SEARCH = 24;
    /** Projectiles collide with entities through a margin around their boxes, as thrown ones do. */
    private static final double ENTITY_MARGIN = 0.3;
    /**
     * The grey of a target whose hold is too strong, for its outline and the marks where the cast would strike: grey,
     * not red, which is Eldorn's colour.
     */
    private static final float[] TOO_STRONG = { 0.42F, 0.44F, 0.48F }, WHITE = { 1, 1, 1 };
    /** The colour the marks are drawn in this frame, and the shape of the strike's. */
    private static float[] mark = WHITE;
    private static MarkShape markShape = MarkShape.STAR;

    /** How a spell's strike is marked: by its element, each in its own way. */
    enum MarkShape {

        STAR,
        /** Uneven tongues of fire, flickering. */
        FLAME,
        /** Five leaves, turning. */
        LEAVES,
        /** Six branched arms, for ice. */
        SNOWFLAKE,
        /** Rings spreading as on water, for Quell's water spells. */
        RIPPLES,
        /** A long four-pointed glint. */
        SPARKLE,
        /** Two spiral arms around a glowing core. */
        GALAXY;

        static MarkShape of(MagicElement element) {
            return switch (element) {
                case ELDORN -> FLAME;
                case WALD -> LEAVES;
                // Every Quell spell is of ice so far; ripples are for its first of water
                case QUELL -> SNOWFLAKE;
                case LYS -> SPARKLE;
                case RAUM -> GALAXY;
                case NEBEL -> STAR;
            };
        }
    }

    private static final float[] FLAME_TIPS = { 1, 0.72F, 0.92F, 0.66F, 0.98F, 0.78F, 0.86F };

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onRenderWorldLast(RenderWorldLastEvent event) {
        if (!ChannelControls.displayed() || ShaderPackCompatibility.isShadowPass()) return;
        Minecraft minecraft = Minecraft.getMinecraft();
        EntityPlayer player = minecraft.thePlayer;
        ChannelProfile profile = ChannelControls.profile();
        if (player == null || profile == null || minecraft.theWorld == null) return;
        // A spell beyond the mage's outflux would strike nowhere
        if (!org.fentanylsolutions.uraltezauber.common.magic.ChanneledSpells.canForm(player, ChannelControls.spell()))
            return;
        int[] shape = ChannelControls.shape();
        double reach = profile.reach(shape), area = profile.area(shape);
        if (reach <= 0 && area <= 0) return;
        float partial = event.partialTicks;
        float time = SoftProjectileRenderPass.INSTANCE.animationSeconds();

        Strike strike = reach > 0 ? strike(player, reach, partial) : null;
        // Telekinesis marks whom it would disarm: in grey when their hold is too strong for the player
        TelekinesisChannel.AimedDisarm disarm = profile instanceof TelekinesisChannel ? disarm(player, shape) : null;
        org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition definition = org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(ChannelControls.spell());
        MagicElement element = MagicElement.of(definition == null ? null : definition.getElement());
        markShape = MarkShape.of(element);
        boolean resists = disarm != null && !disarm.within();
        mark = resists ? TOO_STRONG : SpellColours.colour(ChannelControls.spell());
        // A target that resists: the spell's own mark, grey, and nothing turns or pulses, as if the magic were dead
        if (resists) time = 0;
        int activeTexture = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL11.glPushAttrib(
            GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT
                | GL11.GL_DEPTH_BUFFER_BIT
                | GL11.GL_CURRENT_BIT
                | GL11.GL_LINE_BIT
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

            double feetX = lerp(player.prevPosX, player.posX, partial),
                feetY = lerp(player.prevPosY, player.posY, partial) - player.yOffset,
                feetZ = lerp(player.prevPosZ, player.posZ, partial);
            if (strike != null) drawProjectile(minecraft.theWorld, strike, profile.previewScale(shape), time);
            // A field already up is let go by a tap; its size only matters for a new one, charged to replace it
            boolean fieldUp = profile.sustained() && !ChannelControls.charging()
                && org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield.sustainedBy(player) != null;
            if (area > 0 && !fieldUp) {
                double ground = ground(minecraft.theWorld, feetX, feetY + 0.5, feetZ);
                if (!Double.isNaN(ground)) groundRing(feetX, ground + LIFT, feetZ, area, 0.08, time, 0.55F);
            }
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
        if (disarm != null) EntityOutline.magic(disarm.target(), partial, 1, time, mark[0], mark[1], mark[2]);
        else if (strike != null && strike.entity instanceof EntityLivingBase living)
            EntityOutline.magic(living, partial, 1, time, mark[0], mark[1], mark[2]);
    }

    private static TelekinesisChannel.AimedDisarm disarm(EntityPlayer player, int[] shape) {
        MagicStats stats = MagicStats.get(player);
        org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition definition = org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(ChannelControls.spell());
        if (stats == null || definition == null) return null;
        return TelekinesisChannel.aimedDisarm(player, stats, shape, definition.getElement(), ChannelControls.wand());
    }

    private static final class Strike {

        private final Vec3 from, point;
        private final Entity entity;
        private final boolean hit;

        private Strike(Vec3 from, Vec3 point, Entity entity, boolean hit) {
            this.from = from;
            this.point = point;
            this.entity = entity;
            this.hit = hit;
        }
    }

    /** Where a projectile flying straight from the eyes, as far as {@code reach}, would strike. */
    @SuppressWarnings("unchecked")
    private static Strike strike(EntityPlayer player, double reach, float partial) {
        // The client's own player stands at eye height
        Vec3 eye = player.getPosition(partial);
        Vec3 look = player.getLook(partial);
        Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
        MovingObjectPosition block = player.worldObj
            .func_147447_a(Vec3.createVectorHelper(eye.xCoord, eye.yCoord, eye.zCoord), end, false, true, false);
        Vec3 point = block == null ? end : block.hitVec;
        Entity struck = null;
        double nearest = eye.distanceTo(point);
        List<Entity> candidates = player.worldObj.getEntitiesWithinAABBExcludingEntity(
            player,
            player.boundingBox.addCoord(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach)
                .expand(1, 1, 1));
        for (Entity candidate : candidates) {
            if (!candidate.canBeCollidedWith() || candidate == player.ridingEntity) continue;
            AxisAlignedBB box = candidate.boundingBox.expand(ENTITY_MARGIN, ENTITY_MARGIN, ENTITY_MARGIN);
            MovingObjectPosition intercept = box.calculateIntercept(eye, point);
            if (intercept == null) continue;
            double distance = eye.distanceTo(intercept.hitVec);
            if (distance < nearest) {
                nearest = distance;
                struck = candidate;
                point = intercept.hitVec;
            }
        }
        return new Strike(eye, point, struck, block != null || struck != null);
    }

    /** The strike and its mark on the ground, both sized by the spell: a stronger fireball marks a larger patch. */
    private static void drawProjectile(World world, Strike strike, double size, float time) {
        Vec3 point = strike.point;
        // Dropped from just short of the strike, so one on a wall falls in front of it rather than inside it
        Vec3 back = point.subtract(strike.from)
            .normalize();
        double markX = point.xCoord + back.xCoord * 0.05, markZ = point.zCoord + back.zCoord * 0.05;
        double groundAtStrike = ground(world, markX, point.yCoord + 0.1, markZ);
        if (!Double.isNaN(groundAtStrike)) {
            double markY = groundAtStrike + LIFT;
            groundRing(markX, markY, markZ, 0.45 * size, 0.07 * size, time, 0.85F);
            groundRing(markX, markY, markZ, 0.12 * size, 0.12 * size, time, 0.7F);
            // A faint thread up from the mark to the strike itself
            if (point.yCoord - markY > 0.3) thread(markX, markY, markZ, point.yCoord, time);
        }
        strikeMark(point, strike.hit, size, time);
    }

    /** A flat ring on the ground, its dashes slowly turning. */
    static void groundRing(double x, double y, double z, double radius, double width, float time, float alpha) {
        Tessellator t = Tessellator.instance;
        int segments = Math.max(24, (int) (radius * 24));
        double spin = time * 0.8;
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= segments; i++) {
            double angle = spin + Math.PI * 2 * i / segments;
            float dash = radius > 0.3 ? 0.55F + 0.45F * (float) Math.cos(angle * 6 - spin * 3) : 1;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha * dash);
            t.addVertex(x + cos * radius, y, z + sin * radius);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
            t.addVertex(x + cos * (radius + width), y, z + sin * (radius + width));
        }
        t.draw();
        t.startDrawing(GL11.GL_TRIANGLE_STRIP);
        for (int i = 0; i <= segments; i++) {
            double angle = spin + Math.PI * 2 * i / segments;
            float dash = radius > 0.3 ? 0.55F + 0.45F * (float) Math.cos(angle * 6 - spin * 3) : 1;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha * dash);
            t.addVertex(x + cos * radius, y, z + sin * radius);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
            t.addVertex(x + cos * Math.max(0, radius - width), y, z + sin * Math.max(0, radius - width));
        }
        t.draw();
    }

    private static void thread(double x, double from, double z, double to, float time) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        double step = 0.25;
        for (double y = from; y < to; y += step * 2) {
            float alpha = 0.35F + 0.15F * (float) Math.sin(y * 4 - time * 5);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha);
            t.addVertex(x, y, z);
            t.addVertex(x, Math.min(to, y + step), z);
        }
        t.draw();
    }

    /** Where the projectile itself strikes: a bright pulsing mark in its element's shape, facing the camera. */
    private static void strikeMark(Vec3 point, boolean hit, double scale, float time) {
        // A spiral that grows and shrinks looks to turn back and forth: the galaxy keeps its size, and only turns
        boolean steady = markShape == MarkShape.GALAXY;
        float pulse = steady ? 0.9F : 0.75F + 0.25F * (float) Math.sin(time * Math.PI * 3);
        double size = (hit ? 0.32 : 0.22) * pulse * scale;
        float alpha = (hit ? 0.9F : 0.55F) * (steady ? 0.8F : 1);
        GL11.glPushMatrix();
        GL11.glTranslated(point.xCoord, point.yCoord, point.zCoord);
        GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        switch (markShape) {
            case FLAME -> fan(size * 1.1, alpha, angle -> flame(angle, time), time * 0.3);
            case LEAVES -> fan(size * 1.15, alpha, ChannelWorldOverlay::leaves, time * 0.4);
            case SNOWFLAKE -> snowflake(size * 1.1, alpha, time * 0.25);
            case RIPPLES -> ripples(size * 1.2, alpha, time);
            case SPARKLE -> fan(size * 1.25, alpha, ChannelWorldOverlay::sparkle, 0);
            case GALAXY -> galaxy(size * 1.2, alpha, time * 0.35);
            default -> fan(size, alpha, angle -> star(angle, 8, 0.3), time * 0.6);
        }
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
    }

    /** A soft shape around the centre, as far out in each direction as {@code radius} says, fading to its edge. */
    private static void fan(double size, float alpha, java.util.function.DoubleUnaryOperator radius, double spin) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha);
        t.addVertex(0, 0, 0);
        int points = 112;
        for (int i = 0; i <= points; i++) {
            double angle = Math.PI * 2 * i / points;
            double r = size * radius.applyAsDouble(angle);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
            t.addVertex(Math.cos(angle + spin) * r, Math.sin(angle + spin) * r, 0);
        }
        t.draw();
    }

    /** How far towards the nearest of {@code points} tips an angle lies: 1 on a tip, 0 halfway between two. */
    private static double towardsTip(double angle, int points) {
        double u = angle * points / (Math.PI * 2);
        return 1 - 2 * Math.abs(u - Math.rint(u));
    }

    private static double star(double angle, int points, double inner) {
        return inner + (1 - inner) * towardsTip(angle, points);
    }

    private static double flame(double angle, float time) {
        int tongue = Math.floorMod((int) Math.rint(angle * FLAME_TIPS.length / (Math.PI * 2)), FLAME_TIPS.length);
        double tip = FLAME_TIPS[tongue] * (0.88 + 0.12 * Math.sin(time * 9 + tongue * 1.9));
        return 0.35 + (tip - 0.35) * Math.pow(towardsTip(angle, FLAME_TIPS.length), 1.6);
    }

    private static double leaves(double angle) {
        return 0.15 + 0.85 * Math.pow(towardsTip(angle, 5), 0.55);
    }

    private static double sparkle(double angle) {
        return Math.max(star(angle, 4, 0.12), 0.55 * star(angle + Math.PI / 4, 4, 0.18));
    }

    private static void snowflake(double size, float alpha, double spin) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double width = size * 0.07;
        for (int arm = 0; arm < 6; arm++) {
            double a = spin + Math.PI * arm / 3, cos = Math.cos(a), sin = Math.sin(a);
            softLine(t, 0, 0, cos * size, sin * size, width, alpha);
            for (double[] branch : new double[][] { { 0.5, 0.32 }, { 0.78, 0.18 } }) {
                double bx = cos * size * branch[0], by = sin * size * branch[0];
                for (int side = -1; side <= 1; side += 2) {
                    double b = a + side * Math.toRadians(50), length = size * branch[1];
                    softLine(t, bx, by, bx + Math.cos(b) * length, by + Math.sin(b) * length, width * 0.8, alpha);
                }
            }
        }
        t.draw();
    }

    /** Two spiral arms, thinning and fading outwards, around a soft core. */
    private static void galaxy(double size, float alpha, double spin) {
        fan(size * 0.35, alpha, angle -> 1, 0);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        int segments = 24;
        for (int arm = 0; arm < 2; arm++) {
            double prevX = 0, prevY = 0;
            for (int i = 1; i <= segments; i++) {
                double along = (double) i / segments, angle = spin + arm * Math.PI + along * 1.7 * Math.PI;
                double r = size * (0.08 + 0.92 * Math.pow(along, 1.1));
                double x = Math.cos(angle) * r, y = Math.sin(angle) * r;
                softLine(t, prevX, prevY, x, y, size * 0.06 * (1.2 - along), alpha * (float) (1 - 0.7 * along));
                prevX = x;
                prevY = y;
            }
        }
        t.draw();
    }

    /** A line bright along its middle and fading to either side. */
    private static void softLine(Tessellator t, double x1, double y1, double x2, double y2, double width, float alpha) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        if (length <= 0) return;
        double nx = -(y2 - y1) / length * width, ny = (x2 - x1) / length * width;
        for (int side = -1; side <= 1; side += 2) {
            t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha);
            t.addVertex(x1, y1, 0);
            t.addVertex(x2, y2, 0);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
            t.addVertex(x2 + side * nx, y2 + side * ny, 0);
            t.addVertex(x1 + side * nx, y1 + side * ny, 0);
        }
    }

    /** Three rings spreading from the centre and fading as they go. */
    private static void ripples(double size, float alpha, float time) {
        Tessellator t = Tessellator.instance;
        for (int ring = 0; ring < 3; ring++) {
            double phase = (time * 0.6 + ring / 3.0) % 1;
            double radius = size * (0.3 + 0.7 * phase), width = size * 0.12;
            float ringAlpha = alpha * (float) (1 - phase);
            for (int side = -1; side <= 1; side += 2) {
                t.startDrawing(GL11.GL_TRIANGLE_STRIP);
                for (int i = 0; i <= 48; i++) {
                    double a = Math.PI * 2 * i / 48, cos = Math.cos(a), sin = Math.sin(a);
                    t.setColorRGBA_F(mark[0], mark[1], mark[2], ringAlpha);
                    t.addVertex(cos * radius, sin * radius, 0);
                    t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
                    double edge = Math.max(0, radius + side * width);
                    t.addVertex(cos * edge, sin * edge, 0);
                }
                t.draw();
            }
        }
    }

    /** The top of the ground at or below {@code fromY}, or NaN when there is none near. */
    static double ground(World world, double x, double fromY, double z) {
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), y = MathHelper.floor_double(fromY);
        for (int i = 0; i <= GROUND_SEARCH && y >= 0; i++, y--) {
            Block block = world.getBlock(bx, y, bz);
            if (block.getMaterial()
                .isLiquid()) return y + 0.88;
            AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, bx, y, bz);
            if (box == null) continue;
            // A thin snow layer or carpet collides at its base, but is seen on top
            block.setBlockBoundsBasedOnState(world, bx, y, bz);
            double top = Math.max(box.maxY, y + block.getBlockBoundsMaxY());
            if (top <= fromY + 1.0E-3) return top;
        }
        return Double.NaN;
    }

    private static double lerp(double from, double to, float partial) {
        return from + (to - from) * partial;
    }

    private ChannelWorldOverlay() {}
}
