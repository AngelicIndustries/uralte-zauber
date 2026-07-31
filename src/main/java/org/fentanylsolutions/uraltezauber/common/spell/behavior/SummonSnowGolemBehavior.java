package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySnowGolemMinion;
import org.fentanylsolutions.uraltezauber.common.minion.MinionSpawnFinder;
import org.fentanylsolutions.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/**
 * Owner-aware, finite-lifetime adaptation of the official vanilla snow-golem
 * summon.
 */
public final class SummonSnowGolemBehavior implements SpellBehavior {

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
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.SUMMON_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (lifetime <= 0 || radius < 0 || radius > MAX_SEARCH_RADIUS) {
            return false;
        }

        List<SpawnPosition> positions = context.hasCaster()
            ? MinionSpawnFinder.find(context.requireCaster(), (int) Math.ceil(radius), 1)
            : MinionSpawnFinder
                .find(context.getWorld(), context.getX(), context.getY(), context.getZ(), (int) Math.ceil(radius), 1);
        if (positions.isEmpty()) {
            return false;
        }

        SpawnPosition position = positions.get(0);
        World world = context.getWorld();
        EntitySnowGolemMinion minion = new EntitySnowGolemMinion(world, context.getOwner(), lifetime);
        Vec3 direction = context.getDirection();
        minion.setLocationAndAngles(
            position.x() + 0.5,
            position.y(),
            position.z() + 0.5,
            context.hasCaster() ? context.requireCaster().rotationYaw
                : MathHelper
                    .wrapAngleTo180_float((float) Math.toDegrees(Math.atan2(direction.zCoord, direction.xCoord)) - 90),
            0);
        if (!world.spawnEntityInWorld(minion)) {
            return false;
        }

        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 0.8F + world.rand.nextFloat() * 0.4F);
        return true;
    }
}
