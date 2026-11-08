package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityArrowRain;
import org.fentanylsolutions.uraltezauber.common.entity.EntityBlackHole;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningHammer;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTimedArea;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;

/** Shared ranged placement, retaining each construct's distinct floor and targeting semantics. */
public final class MasterConstructBehavior extends RaySpellBehavior {

    public enum Kind {
        HAMMER,
        BLACK_HOLE,
        ARROW_RAIN,
        STORMCLOUD
    }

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

    private boolean spawn(SpellCastContext context, double x, double y, double z) {
        var profile = context.getProfile();
        var properties = profile.getDefinition()
            .getBaseProperties();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = profile
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double potency = profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 64 || duration <= 0) return false;
        var world = context.getWorld();
        float power = (float) (potency * (kind == Kind.BLACK_HOLE ? 2
            : kind == Kind.ARROW_RAIN ? 7
                : kind == Kind.STORMCLOUD ? properties.require(BuiltInSpellProperties.DAMAGE)
                    : properties.require(BuiltInSpellProperties.SPLASH_DAMAGE)));
        float direct = kind == Kind.HAMMER
            ? (float) profile.scale(BuiltInSpellProperties.DIRECT_DAMAGE, BuiltInSpellModifiers.POTENCY)
            : 0;
        if (!Float.isFinite(power) || !Float.isFinite(direct)) return false;
        EntityTimedArea construct;
        if (kind == Kind.HAMMER) {
            int interval = properties.require(BuiltInSpellProperties.ATTACK_INTERVAL);
            int targets = properties.require(BuiltInSpellProperties.SECONDARY_MAX_TARGETS);
            if (interval <= 0 || targets < 0
                || targets > 128
                || !world.canBlockSeeTheSky(
                    MathHelper.floor_double(x),
                    MathHelper.floor_double(y),
                    MathHelper.floor_double(z)))
                return false;
            EntityLightningHammer hammer = new EntityLightningHammer(world);
            hammer.setAttacks(interval, targets);
            hammer.motionY = -2;
            construct = hammer;
            y += 50;
        } else if (kind == Kind.ARROW_RAIN) {
            double dx = context.hasCaster() ? context.requireCaster().posX - x : -context.getDirection().xCoord;
            double dz = context.hasCaster() ? context.requireCaster().posZ - z : -context.getDirection().zCoord;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 0) {
                x += dx / distance * 3;
                z += dz / distance * 3;
            }
            y += 5;
            construct = new EntityArrowRain(world);
        } else if (kind == Kind.STORMCLOUD) {
            y += 5;
            construct = new org.fentanylsolutions.uraltezauber.common.entity.EntityStormcloud(world);
        } else construct = new EntityBlackHole(world);
        // The black-hole renderer is a billboard whose full half-size is radius. A
        // block hit is on the block surface, so using it directly puts the lower
        // half of the effect in the terrain. Correct the centre before the entity
        // is initialized (and therefore before its spawn packet is built).
        if (kind == Kind.BLACK_HOLE && !world.isRemote) y = clearGround(world, x, y, z, radius);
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
        if (kind != Kind.HAMMER && !world.getEntitiesWithinAABB(construct.getClass(), construct.boundingBox)
            .isEmpty()) return false;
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
