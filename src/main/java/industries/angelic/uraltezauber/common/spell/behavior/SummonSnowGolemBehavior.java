package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Owner-aware, finite-lifetime adaptation of the official vanilla snow-golem
 * summon.
 */
public final class SummonSnowGolemBehavior implements SpellBehavior {

    /** Far more snow golems than any cast would ask for. */
    private static final int MAX_GOLEMS = 32;
    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_snow_golem";
    private static final int MAX_SEARCH_RADIUS = 32;

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_LIFETIME, BuiltInSpellModifiers.MINION_LIFETIME, SpellRounding.FLOOR);
        int count = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR);
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (lifetime <= 0 || count <= 0 || count > MAX_GOLEMS || radius < 0 || radius > MAX_SEARCH_RADIUS) {
            return false;
        }

        List<SpawnPosition> positions = context.hasCaster()
            ? MinionSpawnFinder.find(context.requireCaster(), (int) Math.ceil(radius), count)
            : MinionSpawnFinder.find(
                context.getWorld(),
                context.getX(),
                context.getY(),
                context.getZ(),
                (int) Math.ceil(radius),
                count);
        if (positions.isEmpty()) {
            return false;
        }

        World world = context.getWorld();
        Vec3 direction = context.getDirection();
        List<EntitySnowGolemMinion> spawned = new java.util.ArrayList<>();
        // As many as there is room for, up to the count
        for (SpawnPosition position : positions.subList(0, Math.min(count, positions.size()))) {
            EntitySnowGolemMinion minion = new EntitySnowGolemMinion(world, context.getOwner(), lifetime);
            var modifiers = context.getProfile()
                .getModifiers();
            minion.empower(
                modifiers.get(BuiltInSpellModifiers.POTENCY),
                modifiers.get(BuiltInSpellModifiers.MINION_HEALTH));
            minion.setLocationAndAngles(
                position.x() + 0.5,
                position.y(),
                position.z() + 0.5,
                context.hasCaster() ? context.requireCaster().rotationYaw
                    : MathHelper.wrapAngleTo180_float(
                        (float) Math.toDegrees(Math.atan2(direction.zCoord, direction.xCoord)) - 90),
                0);
            if (world.spawnEntityInWorld(minion)) spawned.add(minion);
        }
        if (spawned.isEmpty()) {
            return false;
        }

        SpellBehaviorEffects.summoned(context, spawned);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 0.8F + world.rand.nextFloat() * 0.4F);
        return true;
    }
}
