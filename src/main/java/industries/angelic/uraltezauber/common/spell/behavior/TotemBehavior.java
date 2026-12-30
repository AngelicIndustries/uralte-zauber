package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntitySpellTotem;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class TotemBehavior extends RaySpellBehavior {

    /** How far above the point it is cast at a totem stands. */
    private static final double LIFT = 1.2;

    private final boolean radiant;

    public TotemBehavior(boolean radiant) {
        this.radiant = radiant;
    }

    @Override
    protected boolean blocksOnly(SpellCastContext context) {
        return context.getSource() != industries.angelic.uraltezauber.api.spell.casting.SpellCastSource.NPC;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return spawn(context, target.posX, target.boundingBox.minY, target.posZ);
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return spawn(context, hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return spawn(context, trace.getEnd().xCoord, trace.getEnd().yCoord, trace.getEnd().zCoord);
    }

    @Override
    protected boolean shouldTreatFailedHitAsMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    // A totem stands wherever the ray ends, in the air too, but never in another

    @Override
    protected String refuseMiss(SpellCastContext context, SpellRayTrace trace) {
        return refuseStand(context.getWorld(), trace.getEnd().xCoord, trace.getEnd().yCoord, trace.getEnd().zCoord);
    }

    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return refuseStand(context.getWorld(), target.posX, target.boundingBox.minY, target.posZ);
    }

    @Override
    protected String refuseBlock(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return refuseStand(context.getWorld(), hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    /** Why a totem couldn't stand over this point, or null: it would be out of the world, or in another totem. */
    private static String refuseStand(net.minecraft.world.World world, double x, double y, double z) {
        y += LIFT;
        if (!inWorld(world, x, y, z)) return NOTHING_IN_REACH;
        // The bounds a totem takes once sized and placed
        return world
            .getEntitiesWithinAABB(
                EntitySpellTotem.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 0.5, y, z - 0.5, x + 0.5, y + 1, z + 0.5))
            .isEmpty() ? null : "message.uraltezauber.cast.occupied";
    }

    private static boolean inWorld(net.minecraft.world.World world, double x, double y, double z) {
        return y >= 0 && y < world.getHeight()
            && world.blockExists(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z));
    }

    private boolean spawn(SpellCastContext context, double x, double y, double z) {
        var profile = context.getProfile();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        int duration = profile
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        int targets = targetCount(
            profile.base(BuiltInSpellProperties.MAX_TARGETS),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
        float damage = profile.base(BuiltInSpellProperties.DAMAGE)
            .floatValue();
        float healing = radiant ? profile.base(BuiltInSpellProperties.HEALTH)
            .floatValue() : 0;
        if (!Double.isFinite(radius) || radius <= 0
            || radius > 64
            || duration <= 0
            || !Float.isFinite(damage)
            || !Float.isFinite(healing)) return false;
        y += LIFT; // Final location before initialize/spawn; never move after the first packet.
        var world = context.getWorld();
        if (!inWorld(world, x, y, z)) return false;
        var totem = new EntitySpellTotem(world);
        totem.initialize(context.getOwner(), x, y, z, duration, radius, damage, healing);
        totem.configure(
            radiant,
            targets,
            radiant ? 0
                : profile.base(BuiltInSpellProperties.MAX_EXPLOSION_DAMAGE)
                    .floatValue(),
            radiant ? 0 : profile.base(BuiltInSpellProperties.EFFECT_DURATION),
            radiant ? 0 : profile.base(BuiltInSpellProperties.EFFECT_STRENGTH));
        if (!world.getEntitiesWithinAABB(EntitySpellTotem.class, totem.boundingBox)
            .isEmpty()) return false;
        return world.spawnEntityInWorld(totem);
    }

    public static int targetCount(int base, double potency) {
        double step = industries.angelic.uraltezauber.config.GameplayConfig.elementalWandPotencyIncreasePerTier;
        double bonus = step > 0 && Double.isFinite(potency) ? Math.floor((potency - 1) / step + 1e-6) : 0;
        return (int) Math.max(0, Math.min(64, base + bonus));
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            "uraltezauber:spell." + context.getProfile()
                .getDefinition()
                .getId()
                .getResourcePath(),
            1,
            1);
    }
}
