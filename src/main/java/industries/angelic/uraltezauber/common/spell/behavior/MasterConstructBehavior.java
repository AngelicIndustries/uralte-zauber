package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityArrowRain;
import industries.angelic.uraltezauber.common.entity.EntityBlackHole;
import industries.angelic.uraltezauber.common.entity.EntityLightningHammer;
import industries.angelic.uraltezauber.common.entity.EntityStormcloud;
import industries.angelic.uraltezauber.common.entity.EntityTimedArea;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.world.CollisionSurface;

/** Shared ranged placement, retaining each construct's distinct floor and targeting semantics. */
public final class MasterConstructBehavior extends RaySpellBehavior {

    public enum Kind {
        HAMMER,
        BLACK_HOLE,
        ARROW_RAIN,
        STORMCLOUD
    }

    /** How far above the floor it is cast at a stormcloud stands, and how tall it is. */
    private static final double STORMCLOUD_LIFT = 5, STORMCLOUD_HEIGHT = 2;

    private final Kind kind;

    public MasterConstructBehavior(Kind kind) {
        this.kind = kind;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return spawn(
            context,
            target.posX,
            kind == Kind.BLACK_HOLE ? target.boundingBox.minY + target.height * 0.5 : target.boundingBox.minY,
            target.posZ);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return (kind == Kind.BLACK_HOLE || hit.sideHit == 1)
            && spawn(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        Vec3 end = trace.getEnd();
        return kind == Kind.BLACK_HOLE && spawn(context, end.xCoord, end.yCoord, end.zCoord);
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected String refuseMiss(SpellCastContext context, SpellRayTrace trace) {
        if (kind != Kind.BLACK_HOLE) return NOTHING_IN_REACH;
        Vec3 end = trace.getEnd();
        return placement(context, end.xCoord, end.yCoord, end.zCoord);
    }

    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return placement(
            context,
            target.posX,
            target.boundingBox.minY + (kind == Kind.BLACK_HOLE ? target.height * 0.5 : 0),
            target.posZ);
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (kind != Kind.BLACK_HOLE && hit.sideHit != 1) return "message.uraltezauber.cast.top_face";
        return placement(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    /** Use the same position and bounds for the preview, the pre-payment check and the actual spawn. */
    private String placement(SpellCastContext context, double x, double y, double z) {
        if (kind == Kind.HAMMER) return openSky(context, x, y, z) ? null : "message.uraltezauber.cast.no_sky";
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        Vec3 at = centre(context, x, y, z, radius);
        double half = (float) radius;
        double height = kind == Kind.BLACK_HOLE ? half : kind == Kind.ARROW_RAIN ? 5 : STORMCLOUD_HEIGHT;
        Class<? extends EntityTimedArea> type = kind == Kind.BLACK_HOLE ? EntityBlackHole.class
            : kind == Kind.ARROW_RAIN ? EntityArrowRain.class : EntityStormcloud.class;
        if (AreaPlacement.occupied(context, type, at, half, height)) return "message.uraltezauber.cast.occupied";
        return null;
    }

    private static boolean openSky(SpellCastContext context, double x, double y, double z) {
        return context.getWorld()
            .canBlockSeeTheSky(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    private Vec3 centre(SpellCastContext context, double x, double y, double z, double radius) {
        if (kind == Kind.ARROW_RAIN) return AreaPlacement.rainOrigin(context, x, y, z);
        if (kind == Kind.STORMCLOUD) y += STORMCLOUD_LIFT;
        else if (kind == Kind.HAMMER) y += 50;
        else y = clearGround(context.getWorld(), x, y, z, radius);
        return Vec3.createVectorHelper(x, y, z);
    }

    private boolean spawn(SpellCastContext context, double x, double y, double z) {
        var profile = context.getProfile();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = profile
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 64 || duration <= 0) return false;
        var world = context.getWorld();
        float power = (float) (potency * (kind == Kind.BLACK_HOLE ? 2
            : kind == Kind.ARROW_RAIN ? 7
                : kind == Kind.STORMCLOUD ? profile.base(BuiltInSpellProperties.DAMAGE)
                    : profile.base(BuiltInSpellProperties.SPLASH_DAMAGE)));
        float direct = kind == Kind.HAMMER
            ? (float) profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY)
            : 0;
        if (!Float.isFinite(power) || !Float.isFinite(direct)) return false;
        EntityTimedArea construct;
        if (kind == Kind.HAMMER) {
            int interval = profile.base(BuiltInSpellProperties.ATTACK_INTERVAL);
            int targets = profile.base(BuiltInSpellProperties.SECONDARY_MAX_TARGETS);
            if (interval <= 0 || targets < 0 || targets > 128 || !openSky(context, x, y, z)) return false;
            EntityLightningHammer hammer = new EntityLightningHammer(world);
            hammer.setAttacks(interval, targets);
            hammer.motionY = -2;
            construct = hammer;
        } else if (kind == Kind.ARROW_RAIN) construct = new EntityArrowRain(world);
        else if (kind == Kind.STORMCLOUD) construct = new EntityStormcloud(world);
        else construct = new EntityBlackHole(world);
        Vec3 at = centre(context, x, y, z, radius);
        x = at.xCoord;
        y = at.yCoord;
        z = at.zCoord;
        if (y < 0 || y >= world.getHeight() + 64
            || !world.blockExists(
                MathHelper.floor_double(x),
                MathHelper.clamp_int(MathHelper.floor_double(y), 0, world.getHeight() - 1),
                MathHelper.floor_double(z)))
            return false;
        construct.initialize(context.getOwner(), x, y, z, duration, radius, power, direct);
        if (construct instanceof EntityBlackHole hole && context.getCaster() instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.CHARM_BLACK_HOLE)) hole.devourBlocks();
        construct.rotationYaw = context.hasCaster() ? context.requireCaster().rotationYawHead
            : (float) Math.toDegrees(Math.atan2(-context.getDirection().xCoord, context.getDirection().zCoord));
        if (kind != Kind.HAMMER && industries.angelic.uraltezauber.common.entity.EntityMagicConstruct
            .anyStanding(world.getEntitiesWithinAABB(construct.getClass(), construct.boundingBox))) return false;
        return world.spawnEntityInWorld(construct);
    }

    private static double clearGround(net.minecraft.world.World world, double x, double y, double z,
        double visualRadius) {
        int blockX = MathHelper.floor_double(x);
        int blockZ = MathHelper.floor_double(z);
        int startY = MathHelper.clamp_int(MathHelper.floor_double(y), 0, world.getHeight() - 1);
        // blockExists is intentional: this read-only probe must not load/generate
        // chunks, and the world height bounds this scan independently of radius.
        for (int blockY = startY; blockY >= 0; blockY--) {
            if (!world.blockExists(blockX, blockY, blockZ)) return y;
            Double top = CollisionSurface.topOfBlock(world, blockX, blockY, blockZ);
            if (top != null) return Math.max(y, top + visualRadius + 1D / 1024);
        }
        return y;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell." + context.getProfile()
                .getDefinition()
                .getId()
                .getResourcePath(),
            kind == Kind.HAMMER ? 3 : 1,
            1);
    }
}
