package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.List;
import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;

/**
 * Shared 1.7-compatible targeting for instantaneous ray spells.
 */
public final class RayCasting {

    public static final double VISUAL_Y_OFFSET = 0.25;
    public static final double VISUAL_FORWARD_OFFSET = 0.6;
    private static final double SEARCH_PADDING = 1;

    public static SpellRayTrace trace(EntityLivingBase caster, double range) {
        return trace(caster, range, false, true, 0);
    }

    public static SpellRayTrace trace(EntityLivingBase caster, double range, boolean hitLiquids,
        boolean ignoreUncollidables) {
        return trace(caster, range, hitLiquids, ignoreUncollidables, 0);
    }

    public static SpellRayTrace trace(EntityLivingBase caster, double range, boolean hitLiquids,
        boolean ignoreUncollidables, float aimAssist) {
        return trace(caster, range, hitLiquids, ignoreUncollidables, aimAssist, false);
    }

    public static SpellRayTrace trace(EntityLivingBase caster, double range, boolean hitLiquids,
        boolean ignoreUncollidables, float aimAssist, boolean ignoreLivingEntities) {
        Objects.requireNonNull(caster, "caster");
        if (caster.worldObj == null || caster.worldObj.isRemote) {
            throw new IllegalArgumentException("Spell rays can only be traced in a server world");
        }
        return trace(
            caster.worldObj,
            caster,
            Vec3.createVectorHelper(caster.posX, caster.posY + caster.getEyeHeight(), caster.posZ),
            caster.getLookVec()
                .normalize(),
            range,
            hitLiquids,
            ignoreUncollidables,
            aimAssist,
            ignoreLivingEntities);
    }

    /**
     * The same ray as {@link #trace(EntityLivingBase, double, boolean, boolean, float, boolean)}, from where the caster
     * looks now, on either side: for previews of what a cast would hit, never for the cast itself.
     */
    public static SpellRayTrace traceView(EntityLivingBase caster, double range, boolean hitLiquids,
        boolean ignoreUncollidables, float aimAssist, boolean ignoreLivingEntities) {
        Objects.requireNonNull(caster, "caster");
        return trace(
            caster.worldObj,
            caster,
            Vec3.createVectorHelper(caster.posX, caster.posY + caster.getEyeHeight(), caster.posZ),
            caster.getLookVec()
                .normalize(),
            range,
            hitLiquids,
            ignoreUncollidables,
            aimAssist,
            ignoreLivingEntities);
    }

    public static SpellRayTrace trace(SpellCastOrigin castOrigin, double range, boolean hitLiquids,
        boolean ignoreUncollidables, float aimAssist, boolean ignoreLivingEntities) {
        Objects.requireNonNull(castOrigin, "castOrigin");
        return trace(
            castOrigin.getWorld(),
            castOrigin.getCaster(),
            Vec3.createVectorHelper(castOrigin.getX(), castOrigin.getY(), castOrigin.getZ()),
            castOrigin.getDirection(),
            range,
            hitLiquids,
            ignoreUncollidables,
            aimAssist,
            ignoreLivingEntities);
    }

    /** Explicit NPC aim without rotating its model or dropping the caster-exclusion filter. */
    public static SpellRayTrace traceDirected(SpellCastOrigin origin, Vec3 direction, double range) {
        double length = direction.lengthVector();
        if (!Double.isFinite(length) || length < 1e-8)
            throw new IllegalArgumentException("Ray direction must be nonzero and finite");
        return trace(
            origin.getWorld(),
            origin.getCaster(),
            Vec3.createVectorHelper(origin.getX(), origin.getY(), origin.getZ()),
            direction.normalize(),
            range,
            false,
            true,
            0,
            false);
    }

    /**
     * Traces blocks only, matching Wizardry's standard block ray. Entities
     * never shorten the result.
     */
    public static SpellRayTrace traceBlocks(SpellCastOrigin castOrigin, double range, boolean hitLiquids,
        boolean ignoreUncollidables) {
        Objects.requireNonNull(castOrigin, "castOrigin");
        if (!Double.isFinite(range) || range <= 0) {
            throw new IllegalArgumentException("Spell ray range must be a positive finite number");
        }
        Vec3 origin = Vec3.createVectorHelper(castOrigin.getX(), castOrigin.getY(), castOrigin.getZ());
        Vec3 direction = castOrigin.getDirection();
        Vec3 end = origin.addVector(direction.xCoord * range, direction.yCoord * range, direction.zCoord * range);
        MovingObjectPosition hit = castOrigin.getWorld()
            .func_147447_a(copy(origin), copy(end), hitLiquids, ignoreUncollidables, false);
        double distance = hit == null || hit.hitVec == null ? range : origin.distanceTo(hit.hitVec);
        return new SpellRayTrace(origin, direction, hit, distance);
    }

    private static SpellRayTrace trace(World world, Entity excludedEntity, Vec3 origin, Vec3 direction, double range,
        boolean hitLiquids, boolean ignoreUncollidables, float aimAssist, boolean ignoreLivingEntities) {
        if (!Double.isFinite(range) || range <= 0) {
            throw new IllegalArgumentException("Spell ray range must be a positive finite number");
        }
        if (!Float.isFinite(aimAssist) || aimAssist < 0) {
            throw new IllegalArgumentException("Aim assist must be a non-negative finite number");
        }

        Vec3 end = origin.addVector(direction.xCoord * range, direction.yCoord * range, direction.zCoord * range);
        // World#func_147447_a mutates both vectors while stepping through blocks in
        // 1.7.10. Never let it corrupt the origin/end reused for entity targeting.
        MovingObjectPosition blockHit = world
            .func_147447_a(copy(origin), copy(end), hitLiquids, ignoreUncollidables, false);
        Vec3 entityEnd = blockHit == null ? end : blockHit.hitVec;

        AxisAlignedBB search = AxisAlignedBB
            .getBoundingBox(
                Math.min(origin.xCoord, end.xCoord),
                Math.min(origin.yCoord, end.yCoord),
                Math.min(origin.zCoord, end.zCoord),
                Math.max(origin.xCoord, end.xCoord),
                Math.max(origin.yCoord, end.yCoord),
                Math.max(origin.zCoord, end.zCoord))
            .expand(SEARCH_PADDING + aimAssist, SEARCH_PADDING + aimAssist, SEARCH_PADDING + aimAssist);
        List<Entity> candidates = world.getEntitiesWithinAABBExcludingEntity(excludedEntity, search);
        MovingObjectPosition entityHit = nearestEntityHit(
            origin,
            entityEnd,
            candidates,
            aimAssist,
            ignoreLivingEntities);
        MovingObjectPosition hit = entityHit == null ? blockHit : entityHit;
        double distance = hit == null || hit.hitVec == null ? range : origin.distanceTo(hit.hitVec);
        return new SpellRayTrace(origin, direction, hit, distance);
    }

    public static SpellRayTrace visualTrace(EntityLivingBase caster, SpellRayTrace targetingTrace) {
        Objects.requireNonNull(caster, "caster");
        Objects.requireNonNull(targetingTrace, "targetingTrace");
        Vec3 origin = visualOrigin(caster);
        Vec3 end = targetingTrace.getEnd();
        // 1.7 Vec3#subtract is reversed: argument minus receiver.
        Vec3 offset = origin.subtract(end);
        double distance = offset.lengthVector();
        Vec3 direction = distance == 0 ? targetingTrace.getDirection() : offset.normalize();
        return new SpellRayTrace(origin, direction, targetingTrace.getHit(), distance);
    }

    /**
     * Returns the cosmetic ray origin at the wand side of the cast. The
     * authoritative targeting trace still starts at the caster's eyes.
     */
    public static Vec3 visualOrigin(EntityLivingBase caster) {
        Objects.requireNonNull(caster, "caster");
        Vec3 look = caster.getLookVec()
            .normalize();
        return Vec3.createVectorHelper(
            caster.posX + look.xCoord * VISUAL_FORWARD_OFFSET,
            caster.posY + caster.getEyeHeight() - VISUAL_Y_OFFSET + look.yCoord * VISUAL_FORWARD_OFFSET,
            caster.posZ + look.zCoord * VISUAL_FORWARD_OFFSET);
    }

    public static SpellRayTrace visualTrace(SpellCastOrigin origin, SpellRayTrace targetingTrace) {
        Objects.requireNonNull(origin, "origin");
        return origin.hasCaster() ? visualTrace(origin.requireCaster(), targetingTrace) : targetingTrace;
    }

    static MovingObjectPosition nearestEntityHit(Vec3 origin, Vec3 end, Iterable<? extends Entity> candidates) {
        return nearestEntityHit(origin, end, candidates, 0);
    }

    static MovingObjectPosition nearestEntityHit(Vec3 origin, Vec3 end, Iterable<? extends Entity> candidates,
        float aimAssist) {
        return nearestEntityHit(origin, end, candidates, aimAssist, false);
    }

    static MovingObjectPosition nearestEntityHit(Vec3 origin, Vec3 end, Iterable<? extends Entity> candidates,
        float aimAssist, boolean ignoreLivingEntities) {
        MovingObjectPosition closest = null;
        double closestDistance = origin.distanceTo(end);
        for (Entity candidate : candidates) {
            if (candidate == null || candidate.isDead
                || candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityTimedArea
                    && !(candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield)
                    && !(candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityLightningHammer)
                    && !(candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier)
                    && !(candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityLevitatingSpellBlock)
                    && !(candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntitySpellBoulder)
                || ignoreLivingEntities && candidate instanceof EntityLivingBase
                || candidate instanceof EntityLivingBase living && living.deathTime > 0) {
                continue;
            }
            float border = candidate.getCollisionBorderSize();
            float fuzziness = candidate instanceof EntityLivingBase ? aimAssist : 0;
            AxisAlignedBB bounds = candidate.boundingBox
                .expand(border + fuzziness, border + fuzziness, border + fuzziness);
            MovingObjectPosition intercept;
            if (candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield field) {
                Vec3 point = field.intercept(origin, end);
                intercept = point == null ? null : new MovingObjectPosition(candidate, point);
            } else if (candidate instanceof org.fentanylsolutions.uraltezauber.common.entity.EntityIceBarrier barrier) {
                Vec3 point = barrier.intercept(origin, end);
                intercept = point == null ? null : new MovingObjectPosition(candidate, point);
            } else if (bounds.isVecInside(origin)) {
                intercept = new MovingObjectPosition(candidate, origin);
            } else {
                MovingObjectPosition boundsHit = bounds.calculateIntercept(origin, end);
                intercept = boundsHit == null ? null : new MovingObjectPosition(candidate, boundsHit.hitVec);
            }
            if (intercept == null) {
                continue;
            }
            double distance = origin.distanceTo(intercept.hitVec);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = intercept;
            }
        }
        return closest;
    }

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }

    private RayCasting() {}
}
