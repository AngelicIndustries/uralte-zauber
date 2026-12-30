package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion.Variant;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official wither-skeleton summon adapted to 1.7's skeleton type system. */
public final class SummonWitherSkeletonBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_wither_skeleton";
    private static final float CAST_SOUND_VOLUME = 7;
    private static final float CAST_SOUND_PITCH = 0.6F;
    private static final int MAX_MINIONS_PER_CAST = 64;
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
        World world = context.getWorld();
        if (world.difficultySetting == EnumDifficulty.PEACEFUL) {
            return false;
        }

        int count = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR);
        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.MINION_LIFETIME, BuiltInSpellModifiers.MINION_LIFETIME, SpellRounding.FLOOR);
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        double healthMultiplier = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.MINION_HEALTH);
        if (count <= 0 || count > MAX_MINIONS_PER_CAST
            || lifetime <= 0
            || radius < 0
            || radius > MAX_SEARCH_RADIUS
            || !Double.isFinite(radius)
            || potency < 0
            || !Double.isFinite(potency)
            || healthMultiplier <= 0
            || !Double.isFinite(healthMultiplier)) {
            return false;
        }

        List<SpawnPosition> positions = context.hasCaster()
            ? MinionSpawnFinder.find(context.requireCaster(), (int) Math.ceil(radius), count)
            : null;
        if (positions != null && positions.size() < count) {
            return false;
        }

        List<EntitySkeletonMinion> spawned = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            EntitySkeletonMinion minion = new EntitySkeletonMinion(
                world,
                context.getOwner(),
                lifetime,
                potency,
                healthMultiplier,
                Variant.WITHER);
            if (positions == null) {
                minion.setPosition(
                    MathHelper.floor_double(context.getX()) + 0.5,
                    MathHelper.floor_double(context.getY()),
                    MathHelper.floor_double(context.getZ()) + 0.5);
                Vec3 direction = context.getDirection();
                minion.rotationYaw = MathHelper
                    .wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(direction.zCoord, direction.xCoord)) - 90);
            } else {
                SpawnPosition position = positions.get(index);
                minion.setLocationAndAngles(
                    position.x() + 0.5,
                    position.y(),
                    position.z() + 0.5,
                    context.requireCaster().rotationYaw,
                    0);
            }
            if (!world.spawnEntityInWorld(minion)) {
                spawned.forEach(EntitySkeletonMinion::setDead);
                return false;
            }
            spawned.add(minion);
        }

        SpellBehaviorEffects.summoned(context, spawned);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
        return true;
    }
}
