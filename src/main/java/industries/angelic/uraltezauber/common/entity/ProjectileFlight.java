package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

/**
 * How the spells' projectiles fly, tick by tick: the numbers their entities fly by and their spells launch them with,
 * and the same flight followed ahead of a cast, for the marker that shows where it would land.
 */
public final class ProjectileFlight {

    /** Blocks below the thrower's eyes a projectile leaves from, and the fall its launch speed is reckoned over. */
    public static final double LAUNCH_Y_OFFSET = 0.1;
    /** The fall a projectile launched from a dispenser's mouth is reckoned over. */
    public static final double DISPENSER_LAUNCH_HEIGHT = 0.375;
    /** Blocks beside the thrower's eyes a snowball or an arrow leaves from, as vanilla throws. */
    public static final double THROW_SIDE_OFFSET = 0.16;
    /** Blocks an aimed arrow starts below a thrown projectile. */
    public static final double ARROW_DROP = 0.1;
    /** How much faster than its range asks an aimed arrow flies. */
    public static final float ARROW_AIM_BOOST = 1.5F;
    /** The margin around a creature's box within which a projectile strikes it. */
    public static final double ENTITY_MARGIN = 0.3;
    /** Ticks in the air before a thrown projectile can strike its thrower. */
    public static final int THROWER_GRACE = 5;
    /** Ticks in the air before a fireball can strike its shooter. */
    public static final int SHOOTER_GRACE = 25;
    /** The most ticks a flight is followed ahead, for a projectile that flies until it lands. */
    public static final int FOLLOWED_TICKS = 200;

    /** A bomb, a snowball: thrown as {@code EntityThrowable} flies, stopped even by blocks without a collision box. */
    public static final ProjectileFlight THROWN = new ProjectileFlight(0.03F, 0.99F, 0.8F, false, THROWER_GRACE, false);
    /** Light Arrow and Lightning Arrow fly at constant speed until they expire. */
    public static final ProjectileFlight STRAIGHT_ARROW = new ProjectileFlight(0, 1, 1, true, THROWER_GRACE, false);
    public static final int STRAIGHT_ARROW_TICKS = 20;

    /** A dart, a shard, a lance: as {@code EntityMagicArrow} flies, through blocks without a collision box. */
    public static final ProjectileFlight ARROW = new ProjectileFlight(0.05, 0.99F, 0.8F, true, THROWER_GRACE, false);
    /**
     * A wither skull, as {@code EntityFireball} flies: never falling, sped up along its aim each tick and then slowed,
     * and gone once it leaves the loaded world.
     */
    public static final ProjectileFlight FIREBALL = new ProjectileFlight(0, 0.95F, 0.8F, false, SHOOTER_GRACE, true);
    /** A dragon's fireball: thrown, and sped up and slowed as a fireball is. */
    public static final ProjectileFlight DRAGON_FIREBALL = new ProjectileFlight(
        0,
        0.95,
        0.8,
        false,
        THROWER_GRACE,
        false);

    /** Motion lost downwards each tick. */
    public final double gravity;
    /** What is left of its motion each tick, in the air and in water. */
    public final double drag, waterDrag;
    /** Whether blocks without a collision box, as tall grass, let it through. */
    public final boolean passesUncollidable;
    /** Ticks in the air before it can strike whoever launched it. */
    public final int graceTicks;
    /** Whether it is gone once it leaves the loaded world, or rises above it. */
    public final boolean dropsUnloaded;

    private ProjectileFlight(double gravity, double drag, double waterDrag, boolean passesUncollidable, int graceTicks,
        boolean dropsUnloaded) {
        this.gravity = gravity;
        this.drag = drag;
        this.waterDrag = waterDrag;
        this.passesUncollidable = passesUncollidable;
        this.graceTicks = graceTicks;
        this.dropsUnloaded = dropsUnloaded;
    }

    /** What is left of its motion each tick, in water or out. */
    public double drag(boolean water) {
        return water ? waterDrag : drag;
    }

    /**
     * The speed that carries it {@code range} blocks flat from {@code launchHeight} above the ground before gravity
     * brings it down, drag aside.
     */
    public float launchSpeed(double range, double launchHeight) {
        return (float) (range / Math.sqrt(2 * launchHeight / gravity));
    }

    /**
     * How high above its feet the server sees a caster's eyes, on either side: the client's own player stands at its
     * eyes.
     */
    public static double eyeHeight(EntityLivingBase caster) {
        return caster.worldObj.isRemote && caster instanceof EntityPlayer player
            ? player.yOffset + player.getEyeHeight() - player.getDefaultEyeHeight()
            : caster.getEyeHeight();
    }

    /**
     * A projectile on its way: where it leaves from, its motion and what speeds it up each tick, how many ticks and how
     * far along its path it is followed, and whether it flies on through the creatures it strikes.
     */
    @Desugar
    public record Launch(ProjectileFlight flight, Vec3 from, Vec3 motion, Vec3 acceleration, int ticks, double reach,
        boolean pierces) {}

    /**
     * A bomb thrown as {@code EntityBomb} throws it, from just below the eyes along the look, with no spread; null for
     * a range no bomb is thrown at.
     */
    public static Launch bomb(EntityLivingBase caster, Vec3 eye, Vec3 look, double range) {
        if (!(range > 0) || range > 1024) return null;
        float speed = THROWN.launchSpeed(range, eyeHeight(caster) - LAUNCH_Y_OFFSET);
        return THROWN.falling(eye.addVector(0, -LAUNCH_Y_OFFSET, 0), look, speed, false);
    }

    /** A snowball thrown as vanilla throws one, from just below and beside the eyes; null for no range. */
    public static Launch snowball(EntityLivingBase caster, Vec3 eye, Vec3 look, double range) {
        if (!(range > 0) || range > 1024) return null;
        float speed = THROWN.launchSpeed(range, eyeHeight(caster) - LAUNCH_Y_OFFSET);
        return THROWN.falling(beside(caster, eye, LAUNCH_Y_OFFSET), look, speed, false);
    }

    public static Launch straightArrow(EntityLivingBase caster, Vec3 eye, Vec3 look, double range) {
        if (!(range > 0) || range > 1024) return null;
        Vec3 aim = look.normalize();
        float speed = (float) (range / STRAIGHT_ARROW_TICKS);
        return new Launch(
            STRAIGHT_ARROW,
            beside(caster, eye, LAUNCH_Y_OFFSET + ARROW_DROP),
            Vec3.createVectorHelper(aim.xCoord * speed, aim.yCoord * speed, aim.zCoord * speed),
            Vec3.createVectorHelper(0, 0, 0),
            STRAIGHT_ARROW_TICKS,
            range,
            false);
    }

    /** A dart, shard or lance aimed as {@code EntityMagicArrow.aim} aims it; null for no range. */
    public static Launch arrow(EntityLivingBase caster, Vec3 eye, Vec3 look, double range, boolean pierces) {
        if (!(range > 0) || range > 1024) return null;
        float speed = ARROW.launchSpeed(range, eyeHeight(caster) - LAUNCH_Y_OFFSET) * ARROW_AIM_BOOST;
        return ARROW.falling(beside(caster, eye, LAUNCH_Y_OFFSET + ARROW_DROP), look, speed, pierces);
    }

    /**
     * A projectile that starts still at {@code from} and speeds up along {@code direction}, followed for at most
     * {@code ticks} and {@code reach} blocks.
     */
    public Launch accelerating(Vec3 from, Vec3 direction, double acceleration, int ticks, double reach) {
        Vec3 aim = direction.normalize();
        return new Launch(
            this,
            from,
            Vec3.createVectorHelper(0, 0, 0),
            Vec3.createVectorHelper(aim.xCoord * acceleration, aim.yCoord * acceleration, aim.zCoord * acceleration),
            ticks,
            reach,
            false);
    }

    private Launch falling(Vec3 from, Vec3 look, float speed, boolean pierces) {
        Vec3 aim = look.normalize();
        return new Launch(
            this,
            from,
            Vec3.createVectorHelper(aim.xCoord * speed, aim.yCoord * speed, aim.zCoord * speed),
            Vec3.createVectorHelper(0, 0, 0),
            FOLLOWED_TICKS,
            Double.POSITIVE_INFINITY,
            pierces);
    }

    /** Where vanilla throws from: {@code drop} below the eyes and a little to the thrower's right. */
    private static Vec3 beside(EntityLivingBase caster, Vec3 eye, double drop) {
        float yaw = caster.rotationYaw / 180 * (float) Math.PI;
        return eye.addVector(-MathHelper.cos(yaw) * THROW_SIDE_OFFSET, -drop, -MathHelper.sin(yaw) * THROW_SIDE_OFFSET);
    }

    /**
     * A launch's flight followed tick by tick: where it is at the end of each tick, from where it leaves to where it
     * stops; what stops it, or null where it flies on past what is followed; and the first creature it flies through.
     */
    @Desugar
    public record Path(List<Vec3> points, MovingObjectPosition hit, Entity pierced) {

        public Vec3 end() {
            return points.get(points.size() - 1);
        }
    }

    /**
     * Follows {@code launch} as its entity flies, launched by {@code thrower}: each tick it moves by its motion unless
     * a
     * block or a creature stands in the way, then its motion is sped up, slowed and pulled down. The spread of an
     * actual throw, and a Ring of Seeking's pull, are left out.
     */
    @SuppressWarnings("unchecked")
    public static Path fly(World world, Entity thrower, Launch launch) {
        ProjectileFlight flight = launch.flight();
        List<Vec3> points = new ArrayList<>();
        Vec3 from = launch.from();
        double x = from.xCoord, y = from.yCoord, z = from.zCoord;
        Vec3 motion = launch.motion(), acceleration = launch.acceleration();
        double motionX = motion.xCoord, motionY = motion.yCoord, motionZ = motion.zCoord;
        double left = launch.reach();
        points.add(Vec3.createVectorHelper(x, y, z));
        Entity pierced = null;
        for (int tick = 1; tick <= launch.ticks(); tick++) {
            if (y < 0 || flight.dropsUnloaded && !world.blockExists((int) x, (int) y, (int) z)) break;
            // Slowed by water it starts the tick in
            boolean water = world
                .getBlock(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z))
                .getMaterial() == Material.water;
            double length = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
            // One flying straight is followed only as far as its reach
            double share = length > left ? left / length : 1;
            Vec3 start = Vec3.createVectorHelper(x, y, z);
            Vec3 end = Vec3.createVectorHelper(x + motionX * share, y + motionY * share, z + motionZ * share);
            // The trace moves the vectors it is given along as it steps
            MovingObjectPosition block = world.func_147447_a(
                Vec3.createVectorHelper(x, y, z),
                Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord),
                false,
                flight.passesUncollidable,
                false);
            Vec3 stop = block == null ? end : block.hitVec;
            Entity struck = null;
            Vec3 struckAt = null;
            double nearest = Double.MAX_VALUE;
            AxisAlignedBB search = AxisAlignedBB
                .getBoundingBox(
                    Math.min(start.xCoord, stop.xCoord),
                    Math.min(start.yCoord, stop.yCoord),
                    Math.min(start.zCoord, stop.zCoord),
                    Math.max(start.xCoord, stop.xCoord),
                    Math.max(start.yCoord, stop.yCoord),
                    Math.max(start.zCoord, stop.zCoord))
                .expand(1 + ENTITY_MARGIN, 1 + ENTITY_MARGIN, 1 + ENTITY_MARGIN);
            for (Entity candidate : (List<Entity>) world.getEntitiesWithinAABBExcludingEntity(null, search)) {
                if (!candidate.canBeCollidedWith() || candidate == thrower && tick < flight.graceTicks) continue;
                // An arrow passes those it may not hurt
                if ((flight == ARROW || flight == STRAIGHT_ARROW) && candidate instanceof EntityPlayer player
                    && (player.capabilities.disableDamage
                        || thrower instanceof EntityPlayer caster && !caster.canAttackPlayer(player)))
                    continue;
                MovingObjectPosition intercept = candidate.boundingBox
                    .expand(ENTITY_MARGIN, ENTITY_MARGIN, ENTITY_MARGIN)
                    .calculateIntercept(start, stop);
                if (intercept == null) continue;
                double distance = start.distanceTo(intercept.hitVec);
                if (distance < nearest) {
                    nearest = distance;
                    struck = candidate;
                    struckAt = intercept.hitVec;
                }
            }
            if (struck != null) {
                if (!launch.pierces()) {
                    points.add(struckAt);
                    return new Path(points, new MovingObjectPosition(struck, struckAt), pierced);
                }
                // One that flies on through it passes the block behind it this tick too
                if (pierced == null) pierced = struck;
                block = null;
            }
            if (block != null) {
                points.add(block.hitVec);
                return new Path(points, block, pierced);
            }
            x = end.xCoord;
            y = end.yCoord;
            z = end.zCoord;
            points.add(end);
            left -= length * share;
            if (left <= 1.0E-6) break;
            double drag = flight.drag(water);
            motionX = (motionX + acceleration.xCoord) * drag;
            motionY = (motionY + acceleration.yCoord) * drag - flight.gravity;
            motionZ = (motionZ + acceleration.zCoord) * drag;
        }
        return new Path(points, null, pierced);
    }
}
