package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntityZombieMinion;
import industries.angelic.uraltezauber.common.minion.MinionCharms;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

public final class SummonZombieBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_zombie";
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
        if (count <= 0 || count > MAX_MINIONS_PER_CAST || radius > MAX_SEARCH_RADIUS) {
            return false;
        }

        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        double healthMultiplier = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.MINION_HEALTH);
        if (healthMultiplier <= 0) {
            return false;
        }
        List<EntityZombieMinion> spawned = new ArrayList<>(count);
        List<SpawnPosition> positions = context.hasCaster()
            ? MinionSpawnFinder.find(context.requireCaster(), (int) Math.ceil(radius), count)
            : null;
        if (positions != null && positions.size() < count) {
            return false;
        }
        boolean husks = MinionCharms.transforms(context.getCaster()), caps = MinionCharms.caps(context.getCaster());
        for (int index = 0; index < count; index++) {
            EntityZombieMinion minion = new EntityZombieMinion(
                world,
                context.getOwner(),
                lifetime,
                potency,
                healthMultiplier);
            if (husks) minion.setMinionVariant(EntityZombieMinion.Variant.HUSK);
            // Husks don't burn in daylight
            else if (caps) MinionCharms.cap(minion);
            if (positions == null) {
                minion.setPosition(
                    MathHelper.floor_double(context.getX()) + 0.5,
                    MathHelper.floor_double(context.getY()),
                    MathHelper.floor_double(context.getZ()) + 0.5);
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
                spawned.forEach(EntityZombieMinion::setDead);
                return false;
            }
            spawned.add(minion);
        }

        SpellBehaviorEffects.summoned(context, spawned);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
        return true;
    }
}
