package industries.angelic.uraltezauber.client.render;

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

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.client.input.ChannelControls;
import industries.angelic.uraltezauber.common.entity.EntityBlackHole;
import industries.angelic.uraltezauber.common.entity.ProjectileFlight;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.magic.TelekinesisChannel;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.behavior.AimedSpell;
import industries.angelic.uraltezauber.common.spell.behavior.FangsBehavior;
import industries.angelic.uraltezauber.common.spell.behavior.FontOfManaBehavior;
import industries.angelic.uraltezauber.common.spell.behavior.FrostBarrierBehavior;
import industries.angelic.uraltezauber.common.spell.behavior.LaunchedSpell;
import industries.angelic.uraltezauber.common.spell.behavior.MeteorBehavior;

/**
 * A magical overlay in the world for the shown channelled spell. For a projectile: where it would strike, lit up, as
 * the spell's own ray or the projectile's own flight would take it, with a faint line along the arc of one that falls;
 * that point dropped to the ground and marked there, with a thread between the two; and a creature it would hit,
 * outlined in a magical rim.
 * For a spell covering an area around its caster: that circle on the ground. For a Font of Mana: the totem it would be
 * laid on, and the ring it would open there. None while a sneaking click would let a sustained spell go instead.
 */
public final class ChannelWorldOverlay {

    private static final ChannelWorldOverlay INSTANCE = new ChannelWorldOverlay();
    private static final double LIFT = 0.04;
    private static final int GROUND_SEARCH = 24;
    /** Blocks over which the end of a ground arc fades out. */
    private static final double ARC_FADE_BLOCKS = 1.5;
    /** Blocks over which a falling projectile's arc fades in from where it leaves, and how bright it is beyond. */
    private static final double PATH_FADE_BLOCKS = 3;
    private static final float PATH_ALPHA = 0.32F;
    /**
     * The grey of a target whose hold is too strong, for its outline and the marks where the cast would strike: grey,
     * not red, which is Eldorn's colour.
     */
    private static final float[] TOO_STRONG = { 0.42F, 0.44F, 0.48F }, WHITE = { 1, 1, 1 };
    /** The colour the marks are drawn in this frame: the spell's own, or grey for a target that resists. */
    private static float[] mark = WHITE;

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
        // A sneaking click lets a sustained spell go rather than cast: the spell's own marks would mislead
        if (DispelPreview.dispelling()) return;
        // Steering a creature, the player casts nothing, and their own body's aim means nothing
        if (industries.angelic.uraltezauber.common.spell.Possession.active(player)) return;
        // A spell beyond the mage's outflux would strike nowhere
        if (!industries.angelic.uraltezauber.common.magic.ChanneledSpells.canForm(player, ChannelControls.spell()))
            return;
        int notch = ChannelControls.notch();
        double reach = profile.reach(notch), area = profile.area(notch), impact = profile.impactArea(notch);
        // A Spectral Pathway shows where it will run
        int pathway = industries.angelic.uraltezauber.common.spell.SpellIds.SPECTRAL_PATHWAY
            .equals(ChannelControls.spell()) ? pathwayLength(profile, notch) : 0;
        // Only where it would lay a block: not from flat ground with nothing to bridge, nor from a pathway
        if (pathway > 0 && !industries.angelic.uraltezauber.common.spell.behavior.SpectralPathwayBehavior
            .wouldLay(minecraft.theWorld, player, pathway)) pathway = 0;
        // A Frost Barrier shows where its wall will rise
        int wall = industries.angelic.uraltezauber.common.spell.SpellIds.FROST_BARRIER.equals(ChannelControls.spell())
            ? barrierHalfCount(profile, notch)
            : 0;
        // A Font of Mana marks the totem it would be laid on, and nothing where it would not take
        boolean font = industries.angelic.uraltezauber.common.spell.SpellIds.FONT_OF_MANA
            .equals(ChannelControls.spell());
        industries.angelic.uraltezauber.common.entity.EntitySpellTotem totem = font
            ? FontOfManaBehavior.aimedTotem(player, reach)
            : null;
        if (font && totem == null) return;
        boolean fangs = SpellIds.FANGS.equals(ChannelControls.spell());
        if (!fangs && reach <= 0 && area <= 0 && pathway <= 0 && wall <= 0) return;
        float partial = event.partialTicks;
        float time = SoftProjectileRenderPass.INSTANCE.animationSeconds();

        // A spell with a ray of its own marks where that ray strikes, through what it passes and on what it stops; one
        // that launches a projectile, where its flight ends; any other, where a straight flight would end
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(ChannelControls.spell());
        SpellBehavior behavior = definition == null ? null
            : industries.angelic.uraltezauber.common.casting.SpellCasting.behaviors()
                .get(definition.getBehaviorId());
        Strike strike = null;
        ProjectileFlight.Launch launch = null;
        List<Vec3> arc = null;
        if (reach > 0 && !font && !fangs) {
            SpellRayTrace ray = behavior instanceof AimedSpell aimed
                ? aimed.aim(player, definition, profile, notch, partial)
                : null;
            // The client's own player stands at eye height
            if (ray == null && behavior instanceof LaunchedSpell launched) launch = launched
                .launch(player, player.getPosition(partial), player.getLook(partial), definition, profile, notch);
            if (ray != null) {
                strike = rayStrike(ray);
                var hit = ray.getHit();
                if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
                    if (SpellIds.DETONATE.equals(definition.getId()) || behavior instanceof MeteorBehavior) {
                        Vec3 point = Vec3.createVectorHelper(hit.blockX + .5, hit.blockY + 1, hit.blockZ + .5);
                        strike = new Strike(strike.from, point, null, true, 1);
                    }
                }
            } else if (behavior instanceof MeteorBehavior) {
                arc = MeteorBehavior.ringPath(player, definition, profile, notch, partial);
                if (arc.isEmpty()) return;
                strike = new Strike(arc.get(arc.size() - 2), arc.get(arc.size() - 1), null, true, -1);
            } else if (launch != null) {
                ProjectileFlight.Path flight = ProjectileFlight.fly(minecraft.theWorld, player, launch);
                strike = flightStrike(flight);
                if (launch.flight().gravity > 0) arc = flight.points();
            } else strike = strike(player, reach, partial);
        }
        // Telekinesis marks whom it would disarm: in grey when their hold is too strong for the player; any spell,
        // in grey when it would be refused, with nothing to act on or a price beyond the player
        TelekinesisChannel.AimedDisarm disarm = profile instanceof TelekinesisChannel ? disarm(player, notch) : null;
        boolean resists = disarm != null ? !disarm.within() : refused(player, profile, notch);
        mark = resists ? TOO_STRONG : SpellColours.colour(ChannelControls.spell());
        // A target that resists: the mark in grey, and nothing turns or pulses, as if the magic were dead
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
            // A falling projectile's arc, up to where it strikes
            if (arc != null) drawPath(arc);
            if (fangs) {
                float pulse = time;
                FangsBehavior.preview(player, definition, profile, notch, partial, (x, y, z, delay, angle) -> {
                    groundRing(x, y + LIFT, z, .25, .055, pulse, .65F);
                    return true;
                });
            }
            if (strike != null) drawProjectile(minecraft.theWorld, strike, time);
            // What a cloud or a blizzard will cover where it lands
            if (strike != null && impact > 0) {
                double x = strike.entity == null ? strike.point.xCoord : strike.entity.posX;
                double z = strike.entity == null ? strike.point.zCoord : strike.entity.posZ;
                double ground = strike.side == 1 ? strike.point.yCoord
                    : ground(minecraft.theWorld, x, strike.point.yCoord + 0.1, z);
                if (!Double.isNaN(ground)) {
                    if (SpellIds.BLACK_HOLE.equals(definition.getId())) {
                        groundRing(x, ground + LIFT, z, EntityBlackHole.CRUSH_RADIUS, 0.08, time, 0.75F);
                        groundRing(x, ground + LIFT, z, EntityBlackHole.pullRadius(impact), 0.06, time, 0.45F);
                    } else if (SpellIds.COMBUSTION_RUNE.equals(definition.getId())) {
                        // Its trigger stays one block. Vanilla explosions reach entities up to twice their power away.
                        groundRing(x, ground + LIFT, z, 1, 0.08, time, 0.75F);
                        groundRing(x, ground + LIFT, z, impact * 2, 0.06, time, 0.45F);
                    } else groundRing(x, ground + LIFT, z, impact, 0.08, time, 0.55F);
                }
            }
            if (area > 0) {
                double ground = ground(minecraft.theWorld, feetX, feetY + 0.5, feetZ);
                if (!Double.isNaN(ground)) groundRing(feetX, ground + LIFT, feetZ, area, 0.08, time, 0.55F);
            }
            if (pathway > 0) drawPathway(player, pathway);
            if (wall > 0) drawBarrier(minecraft.theWorld, player, wall, partial, time);
            if (totem != null) drawFont(minecraft.theWorld, totem, fontRadius(profile, notch), time);
        } finally {
            GL11.glPopMatrix();
            GL11.glPopAttrib();
            OpenGlHelper.setActiveTexture(activeTexture);
        }
        if (disarm != null) EntityOutline.magic(disarm.target(), partial, 1, time, mark[0], mark[1], mark[2]);
        else if (strike != null) {
            if (strike.entity instanceof EntityLivingBase living)
                EntityOutline.magic(living, partial, 1, time, mark[0], mark[1], mark[2]);
            // A creature a projectile flies on through, as one it stops on
            if (strike.passed instanceof EntityLivingBase living)
                EntityOutline.magic(living, partial, 1, time, mark[0], mark[1], mark[2]);
        }
    }

    /**
     * Whether a cast now would be refused before drawing anything: a spell with nothing to act on, as a ray striking
     * nothing it can affect, or one priced by what it acts on, a creature to take over, beyond what the player can
     * push.
     */
    private static boolean refused(EntityPlayer player, ChannelProfile profile, int notch) {
        MagicStats stats = MagicStats.get(player);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(ChannelControls.spell());
        if (stats == null || definition == null) return false;
        industries.angelic.uraltezauber.common.magic.PricedSpell.Price price = industries.angelic.uraltezauber.common.magic.PricedSpell
            .of(player, ChannelControls.spell(), profile, notch);
        return price.refusal() != null
            || price.mana() > profile.cost(notch) && !industries.angelic.uraltezauber.common.magic.PricedSpell
                .within(stats, definition.getElement(), ChannelControls.wand(), price.mana());
    }

    private static TelekinesisChannel.AimedDisarm disarm(EntityPlayer player, int notch) {
        MagicStats stats = MagicStats.get(player);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(ChannelControls.spell());
        if (stats == null || definition == null) return null;
        return TelekinesisChannel.aimedDisarm(player, stats, notch, definition.getElement(), ChannelControls.wand());
    }

    private static final class Strike {

        private final Vec3 from, point;
        private final Entity entity;
        private final boolean hit;
        /** The face of the block it strikes, as Minecraft numbers sides; -1 when it strikes no block. */
        private final int side;
        /** A creature it flies on through before it strikes, or null. */
        private final Entity passed;

        private Strike(Vec3 from, Vec3 point, Entity entity, boolean hit, int side) {
            this(from, point, entity, hit, side, null);
        }

        private Strike(Vec3 from, Vec3 point, Entity entity, boolean hit, int side, Entity passed) {
            this.from = from;
            this.point = point;
            this.entity = entity;
            this.hit = hit;
            this.side = side;
            this.passed = passed;
        }
    }

    /**
     * Where a projectile's flight ends: on what stops it, or where it is no longer followed; {@code from} the last
     * tick's start, the way it comes in.
     */
    private static Strike flightStrike(ProjectileFlight.Path path) {
        List<Vec3> points = path.points();
        Vec3 point = path.end(), from = points.size() > 1 ? points.get(points.size() - 2) : point;
        MovingObjectPosition hit = path.hit();
        boolean struck = hit != null && hit.typeOfHit != MovingObjectPosition.MovingObjectType.MISS;
        return new Strike(
            from,
            point,
            struck && hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY ? hit.entityHit : null,
            struck,
            struck && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit.sideHit : -1,
            path.pierced());
    }

    /** Where a ray strikes, as the spell itself traces it. */
    private static Strike rayStrike(SpellRayTrace trace) {
        MovingObjectPosition hit = trace.getHit();
        boolean struck = hit != null && hit.typeOfHit != MovingObjectPosition.MovingObjectType.MISS;
        Vec3 from = trace.getOrigin(), direction = trace.getDirection();
        Vec3 point = struck && hit.hitVec != null ? hit.hitVec
            : from.addVector(
                direction.xCoord * trace.getDistance(),
                direction.yCoord * trace.getDistance(),
                direction.zCoord * trace.getDistance());
        return new Strike(
            from,
            point,
            struck && hit.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY ? hit.entityHit : null,
            struck,
            struck && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? hit.sideHit : -1);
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
            AxisAlignedBB box = candidate.boundingBox
                .expand(ProjectileFlight.ENTITY_MARGIN, ProjectileFlight.ENTITY_MARGIN, ProjectileFlight.ENTITY_MARGIN);
            MovingObjectPosition intercept = box.calculateIntercept(eye, point);
            if (intercept == null) continue;
            double distance = eye.distanceTo(intercept.hitVec);
            if (distance < nearest) {
                nearest = distance;
                struck = candidate;
                point = intercept.hitVec;
            }
        }
        return new Strike(
            eye,
            point,
            struck,
            block != null || struck != null,
            struck == null && block != null ? block.sideHit : -1);
    }

    /**
     * The marks of a projectile's strike, the same size however much mana it takes, and never wider than a block: on a
     * block, rings on the face it strikes; in the air, a ring on the ground under it, a thread up to it and the strike
     * itself; on a creature, a ring at its feet and the strike.
     */
    private static void drawProjectile(World world, Strike strike, float time) {
        Vec3 point = strike.point;
        if (strike.side >= 0) {
            // On a block it lies on the face it strikes, as the ground mark lies on the ground
            faceRings(point, strike.side, time);
            return;
        }
        double markX, markZ, groundAtStrike;
        if (strike.entity != null) {
            // Under the creature itself, not on a fence or a ledge beside it
            markX = strike.entity.posX;
            markZ = strike.entity.posZ;
            groundAtStrike = strike.entity.boundingBox.minY;
        } else {
            // Dropped from just short of the strike, so one on a wall falls in front of it rather than inside it
            Vec3 back = point.subtract(strike.from)
                .normalize();
            markX = point.xCoord + back.xCoord * 0.05;
            markZ = point.zCoord + back.zCoord * 0.05;
            groundAtStrike = ground(world, markX, point.yCoord + 0.1, markZ);
        }
        if (!Double.isNaN(groundAtStrike)) {
            double markY = groundAtStrike + LIFT;
            groundRing(markX, markY, markZ, 0.45, 0.07, time, 0.85F);
            groundRing(markX, markY, markZ, 0.12, 0.12, time, 0.7F);
            // A faint thread up from the mark to the strike itself
            if (point.yCoord - markY > 0.3) thread(markX, markY, markZ, point.yCoord, time);
        }
        strikeMark(point, strike.hit, time);
    }

    /**
     * The totem a Font of Mana would be laid on, marked as a projectile marks a creature it would hit, and the ring the
     * Font would open around it.
     */
    private static void drawFont(World world, industries.angelic.uraltezauber.common.entity.EntitySpellTotem totem,
        double radius, float time) {
        // Where the totem's cube floats
        Vec3 centre = Vec3.createVectorHelper(totem.posX, totem.posY + 0.5, totem.posZ);
        double ground = ground(world, totem.posX, centre.yCoord, totem.posZ);
        if (!Double.isNaN(ground)) {
            double markY = ground + LIFT;
            groundRing(totem.posX, markY, totem.posZ, 0.45, 0.07, time, 0.85F);
            groundRing(totem.posX, markY, totem.posZ, 0.12, 0.12, time, 0.7F);
            if (centre.yCoord - markY > 0.3) thread(totem.posX, markY, totem.posZ, centre.yCoord, time);
            if (radius > 0) groundRing(totem.posX, markY, totem.posZ, radius, 0.08, time, 0.55F);
        }
        strikeMark(centre, true, time);
    }

    /** The radius a Font of Mana opens at this notch. */
    private static double fontRadius(ChannelProfile profile, int notch) {
        for (int i = 0; i < profile.propertyCount(); i++) if ("effect_radius".equals(
            profile.property(i)
                .key()))
            return profile.value(i, notch);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(industries.angelic.uraltezauber.common.spell.SpellIds.FONT_OF_MANA);
        return definition == null ? 0
            : definition.getBaseProperties()
                .require(industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.EFFECT_RADIUS);
    }

    /** The ground mark's two rings laid on a block's face, turned from the ground to fit it. */
    private static void faceRings(Vec3 point, int side, float time) {
        GL11.glPushMatrix();
        GL11.glTranslated(point.xCoord, point.yCoord, point.zCoord);
        // Turn the rings' up, in which they lie flat, to the face's outward side
        switch (side) {
            case 0 -> GL11.glRotatef(180, 1, 0, 0);
            case 2 -> GL11.glRotatef(-90, 1, 0, 0);
            case 3 -> GL11.glRotatef(90, 1, 0, 0);
            case 4 -> GL11.glRotatef(90, 0, 0, 1);
            case 5 -> GL11.glRotatef(-90, 0, 0, 1);
            default -> {}
        }
        groundRing(0, LIFT, 0, 0.45, 0.07, time, 0.85F);
        groundRing(0, LIFT, 0, 0.12, 0.12, time, 0.7F);
        GL11.glPopMatrix();
    }

    /** A flat ring on the ground, its dashes slowly turning. */
    static void groundRing(double x, double y, double z, double radius, double width, float time, float alpha) {
        groundArc(x, y, z, radius, width, time, alpha, time * 0.8, Math.PI * 2);
    }

    /** As a ground ring, in {@code colour} rather than the shown spell's. */
    static void groundRing(double x, double y, double z, double radius, double width, float time, float alpha,
        float[] colour) {
        float[] previous = mark;
        mark = colour;
        try {
            groundRing(x, y, z, radius, width, time, alpha);
        } finally {
            mark = previous;
        }
    }

    /**
     * As a ground ring, only the part of it {@code sweep} radians long from {@code from}; short of a whole ring, it
     * fades
     * out over its last block and a half at either end.
     */
    static void groundArc(double x, double y, double z, double radius, double width, float time, float alpha,
        double from, double sweep) {
        Tessellator t = Tessellator.instance;
        boolean whole = sweep >= Math.PI * 2 - 1.0E-6;
        int segments = Math
            .max(8, (int) Math.ceil(Math.max(24, radius * 24) * sweep / (Math.PI * 2)) * (whole ? 1 : 2));
        double spin = time * 0.8, fade = whole ? 0 : Math.min(sweep / 3, ARC_FADE_BLOCKS / Math.max(0.1, radius));
        for (int side = -1; side <= 1; side += 2) {
            // A soft edge fading out on either side of the line
            double edge = side > 0 ? radius + width : Math.max(0, radius - width);
            t.startDrawing(GL11.GL_TRIANGLE_STRIP);
            for (int i = 0; i <= segments; i++) {
                double along = sweep * i / segments, angle = from + along;
                float dash = radius > 0.3 ? 0.55F + 0.45F * (float) Math.cos(angle * 6 - spin * 3) : 1;
                if (fade > 0) dash *= smooth(Math.min(along, sweep - along) / fade);
                double cos = Math.cos(angle), sin = Math.sin(angle);
                t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha * dash);
                t.addVertex(x + cos * radius, y, z + sin * radius);
                t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
                t.addVertex(x + cos * edge, y, z + sin * edge);
            }
            t.draw();
        }
    }

    /** Eases from 0 to 1 over the first whole unit, and stays at 1 beyond. */
    private static float smooth(double value) {
        double clamped = Math.max(0, Math.min(1, value));
        return (float) (clamped * clamped * (3 - 2 * clamped));
    }

    /**
     * The arc a falling projectile flies, through where it is at each tick: a faint, still line, fading in from where
     * it
     * leaves so as not to cross the view.
     */
    private static void drawPath(List<Vec3> points) {
        Tessellator t = Tessellator.instance;
        GL11.glLineWidth(2);
        t.startDrawing(GL11.GL_LINE_STRIP);
        double along = 0;
        Vec3 previous = null;
        for (Vec3 point : points) {
            if (previous != null) along += previous.distanceTo(point);
            t.setColorRGBA_F(mark[0], mark[1], mark[2], PATH_ALPHA * smooth(along / PATH_FADE_BLOCKS));
            t.addVertex(point.xCoord, point.yCoord, point.zCoord);
            previous = point;
        }
        t.draw();
        GL11.glLineWidth(1);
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

    /** Where the projectile itself strikes: a soft star in the spell's colour, gently pulsing, facing the camera. */
    private static void strikeMark(Vec3 point, boolean hit, float time) {
        // A slow, gentle pulse, about one every two seconds
        float pulse = 0.85F + 0.15F * (float) Math.sin(time * Math.PI);
        double size = (hit ? 0.32 : 0.22) * pulse;
        float alpha = hit ? 0.9F : 0.55F;
        GL11.glPushMatrix();
        GL11.glTranslated(point.xCoord, point.yCoord, point.zCoord);
        GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        t.setColorRGBA_F(mark[0], mark[1], mark[2], alpha);
        t.addVertex(0, 0, 0);
        int points = 8;
        for (int i = 0; i <= points * 2; i++) {
            double angle = Math.PI * 2 * i / (points * 2) + time * 0.6;
            double radius = i % 2 == 0 ? size : size * 0.3;
            t.setColorRGBA_F(mark[0], mark[1], mark[2], 0);
            t.addVertex(Math.cos(angle) * radius, Math.sin(angle) * radius, 0);
        }
        t.draw();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glPopMatrix();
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

    /** How many blocks a Spectral Pathway cast at this notch runs. */
    private static int pathwayLength(industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        for (int i = 0; i < profile.propertyCount(); i++) if ("length".equals(
            profile.property(i)
                .key()))
            return (int) Math.floor(profile.value(i, notch) + 1.0E-9);
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(industries.angelic.uraltezauber.common.spell.SpellIds.SPECTRAL_PATHWAY);
        return definition == null ? 0
            : definition.getBaseProperties()
                .require(industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.LENGTH);
    }

    /**
     * The strip a Spectral Pathway would lay, as the spell lays it: two blocks wide, along the floor the caster stands
     * on, the way they face. A still outline and a faint fill, and a bright bar across where it ends.
     */
    private static void drawPathway(EntityPlayer player, int length) {
        int direction = net.minecraft.util.MathHelper.floor_double(player.rotationYaw * 4 / 360 + 0.5) & 3;
        int dx = direction == 1 ? -1 : direction == 3 ? 1 : 0, dz = direction == 0 ? 1 : direction == 2 ? -1 : 0;
        int x = (int) Math.round(player.posX), z = (int) Math.round(player.posZ);
        double y = net.minecraft.util.MathHelper.floor_double(player.boundingBox.minY - 0.01) + 1 + LIFT;
        int start = dx > 0 || dz > 0 ? -1 : 0;
        // The strip's corners: from the first block's near edge to the last block's far edge, two blocks across
        double along0 = start, along1 = start + length;
        double minX, maxX, minZ, maxZ;
        if (dz == 0) {
            double a = x + dx * along0, b = x + dx * along1;
            minX = Math.min(a, b) + (dx < 0 ? 1 : 0);
            maxX = Math.max(a, b) + (dx < 0 ? 1 : 0);
            minZ = z - 1;
            maxZ = z + 1;
        } else {
            double a = z + dz * along0, b = z + dz * along1;
            minZ = Math.min(a, b) + (dz < 0 ? 1 : 0);
            maxZ = Math.max(a, b) + (dz < 0 ? 1 : 0);
            minX = x - 1;
            maxX = x + 1;
        }
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(mark[0], mark[1], mark[2], 0.12F);
        t.addVertex(minX, y, minZ);
        t.addVertex(minX, y, maxZ);
        t.addVertex(maxX, y, maxZ);
        t.addVertex(maxX, y, minZ);
        t.draw();
        GL11.glLineWidth(2);
        t.startDrawing(GL11.GL_LINE_LOOP);
        t.setColorRGBA_F(mark[0], mark[1], mark[2], 0.6F);
        t.addVertex(minX, y, minZ);
        t.addVertex(minX, y, maxZ);
        t.addVertex(maxX, y, maxZ);
        t.addVertex(maxX, y, minZ);
        t.draw();
        // Where it ends
        GL11.glLineWidth(4);
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(mark[0], mark[1], mark[2], 0.95F);
        if (dz == 0) {
            double end = dx > 0 ? maxX : minX;
            t.addVertex(end, y, minZ);
            t.addVertex(end, y, maxZ);
        } else {
            double end = dz > 0 ? maxZ : minZ;
            t.addVertex(minX, y, end);
            t.addVertex(maxX, y, end);
        }
        t.draw();
        GL11.glLineWidth(1);
    }

    /** How many pieces either side of the middle, the middle counted, a Frost Barrier cast at this notch raises. */
    private static int barrierHalfCount(industries.angelic.uraltezauber.common.magic.ChannelProfile profile,
        int notch) {
        for (int i = 0; i < profile.propertyCount(); i++) if ("barrier_width".equals(
            profile.property(i)
                .key()))
            return ((int) Math.floor(profile.value(i, notch) + 1.0E-9) + 1) / 2;
        return 0;
    }

    /**
     * Where a Frost Barrier would rise: the part of a ground ring its pieces stand along, around a point behind the
     * caster, the way they face.
     */
    private static void drawBarrier(World world, EntityPlayer player, int halfCount, float partial, float time) {
        double yaw = Math.toRadians(lerp(player.prevRotationYaw, player.rotationYaw, partial));
        double dx = -Math.sin(yaw), dz = Math.cos(yaw);
        double feetY = lerp(player.prevPosY, player.posY, partial) - player.yOffset;
        double centerX = lerp(player.prevPosX, player.posX, partial) - dx * FrostBarrierBehavior.ARC_BEHIND,
            centerZ = lerp(player.prevPosZ, player.posZ, partial) - dz * FrostBarrierBehavior.ARC_BEHIND;
        double radius = FrostBarrierBehavior.ARC_RADIUS;
        // From the outer edge of the last piece on one side to that of the last on the other, and on through the fade
        double span = (halfCount - 1 + 0.6) * FrostBarrierBehavior.PIECE_ANGLE + ARC_FADE_BLOCKS / 2 / radius;
        double ground = ground(world, centerX + dx * radius, feetY + 1.5, centerZ + dz * radius);
        double y = (Double.isNaN(ground) ? feetY : ground) + LIFT;
        groundArc(centerX, y, centerZ, radius, 0.08, time, 0.55F, Math.atan2(dz, dx) - span, span * 2);
    }

    private static double lerp(double from, double to, float partial) {
        return from + (to - from) * partial;
    }

    private ChannelWorldOverlay() {}
}
