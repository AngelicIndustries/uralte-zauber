package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.entity.EntityGrappleTether;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Player targets are captured once; turning the wand must not silently retarget an attached vine. */
public final class GrappleBehavior implements ContinuousSpellBehavior {

    private final Map<World, Map<OriginKey, Handle>> active = new WeakHashMap<>();

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean castTick(ContinuousSpellCastContext context) {
        var world = context.getWorld();
        if (world.isRemote) return false;
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        double extension = context.getProfile()
            .scale(BuiltInSpellProperties.EXTENSION_SPEED, BuiltInSpellModifiers.POTENCY);
        double reel = context.getProfile()
            .scale(BuiltInSpellProperties.REEL_SPEED, BuiltInSpellModifiers.POTENCY);
        if (!EntityGrappleTether.supported(range, extension, reel)) return false;
        var map = active.computeIfAbsent(world, ignored -> new HashMap<>());
        var key = OriginKey.of(context);
        EntityGrappleTether tether = resolve(world, map.get(key));
        if (context.getCastingTick() == 0) {
            if (tether != null) tether.end();
            map.remove(key);
            map.entrySet()
                .removeIf(entry -> resolve(world, entry.getValue()) == null);
            if (map.size() >= 1024) return false;
            Vec3 direction = context.getDirection();
            EntityLiving npc = context.getSource() == SpellCastSource.NPC
                && context.getCaster() instanceof EntityLiving living ? living : null;
            if (npc != null) {
                var target = npc.getAttackTarget();
                if (target == null || !target.isEntityAlive()) return false;
                direction = Vec3.createVectorHelper(
                    target.posX - context.getX(),
                    target.boundingBox.minY + target.height / 2 - context.getY(),
                    target.posZ - context.getZ());
            }
            if (direction.lengthVector() < 1e-6) return false;
            var trace = RayCasting.traceDirected(context.getOrigin(), direction, range);
            if (npc != null && (trace.getHit() == null || trace.getHit().entityHit != npc.getAttackTarget()))
                return false;
            tether = new EntityGrappleTether(world);
            tether.configure(context, trace);
            if ((!context.hasCaster() || npc != null) && tether.getTargetKind() != EntityGrappleTether.ENTITY)
                return false;
            if (!world.spawnEntityInWorld(tether)) return false;
            map.put(key, new Handle(tether.getEntityId(), tether.getUniqueID()));
            tether.playSound("uraltezauber:spell.grapple.shoot", 1, 1);
        } else {
            if (tether == null) {
                map.remove(key);
                return false;
            }
            tether.refresh(context);
        }
        return !tether.isDead;
    }

    @Override
    public void finishCasting(ContinuousSpellCastContext context) {
        var map = active.get(context.getWorld());
        if (map == null) return;
        var tether = resolve(context.getWorld(), map.remove(OriginKey.of(context)));
        if (tether != null) tether.end();
        if (map.isEmpty()) active.remove(context.getWorld());
    }

    private static EntityGrappleTether resolve(World world, Handle handle) {
        if (handle == null) return null;
        var entity = world.getEntityByID(handle.id());
        return entity instanceof EntityGrappleTether tether && !tether.isDead
            && tether.getUniqueID()
                .equals(handle.uuid()) ? tether : null;
    }

    @com.github.bsideup.jabel.Desugar
    private record Handle(int id, UUID uuid) {}

    @com.github.bsideup.jabel.Desugar
    private record OriginKey(UUID owner, UUID caster, SpellCastSource source, double x, double y, double z, double dx,
        double dy, double dz) {

        static OriginKey of(ContinuousSpellCastContext context) {
            boolean caster = context.hasCaster();
            var dir = context.getDirection();
            return new OriginKey(
                context.getOwner()
                    .getId(),
                caster ? context.requireCaster()
                    .getUniqueID() : null,
                context.getSource(),
                caster ? 0 : context.getX(),
                caster ? 0 : context.getY(),
                caster ? 0 : context.getZ(),
                caster ? 0 : dir.xCoord,
                caster ? 0 : dir.yCoord,
                caster ? 0 : dir.zCoord);
        }
    }
}
