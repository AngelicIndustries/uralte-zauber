package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Owner-aware, finite-lifetime adaptation of the official vanilla snow-golem
 * summon.
 */
public final class SummonSnowGolemBehavior implements SpellBehavior, PricedSpell {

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

        List<SpawnPosition> positions = context.hasCaster() ? findFloors(context.requireCaster(), count, radius)
            : MinionSpawnFinder.find(
                context.getWorld(),
                context.getX(),
                context.getY(),
                context.getZ(),
                (int) Math.ceil(radius),
                count);
        // All of them or none, as with any summons
        if (positions.size() < count) {
            return false;
        }

        World world = context.getWorld();
        Vec3 direction = context.getDirection();
        List<EntitySnowGolemMinion> spawned = new ArrayList<>(count);
        for (SpawnPosition position : positions) {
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
            if (!world.spawnEntityInWorld(minion)) {
                spawned.forEach(EntitySnowGolemMinion::setDead);
                return false;
            }
            spawned.add(minion);
        }

        SpellBehaviorEffects.summoned(context, spawned);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 0.8F + world.rand.nextFloat() * 0.4F);
        return true;
    }

    /** Where a cast's golems would stand around its caster: a floor each, fewer where room runs out. */
    private static List<SpawnPosition> findFloors(EntityLivingBase caster, int count, double radius) {
        return MinionSpawnFinder.find(caster, (int) Math.ceil(radius), count);
    }

    /** Without room for every golem it calls, none comes, and nothing is drawn for it. */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        ResolvedSpellProfile resolved = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch));
        int count = resolved
            .scale(BuiltInSpellProperties.MINION_COUNT, BuiltInSpellModifiers.MINION_COUNT, SpellRounding.FLOOR);
        double radius = resolved.scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (count <= 0 || count > MAX_GOLEMS || radius < 0 || radius > MAX_SEARCH_RADIUS) return Price.DIAL;
        return findFloors(caster, count, radius).size() < count ? Price.refused("message.uraltezauber.cast.no_room")
            : Price.DIAL;
    }
}
