package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombieMinion;
import org.fentanylsolutions.uraltezauber.common.minion.MinionSpawnFinder;
import org.fentanylsolutions.uraltezauber.common.minion.MinionSpawnFinder.SpawnPosition;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class SummonZombieBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.summon_zombie";
    private static final float CAST_SOUND_VOLUME = 7;
    private static final float CAST_SOUND_PITCH = 0.6F;
    private static final int MAX_MINIONS_PER_CAST = 64;
    private static final int MAX_SEARCH_RADIUS = 32;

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

        List<SpawnPosition> positions = MinionSpawnFinder.find(context.getCaster(), (int) Math.ceil(radius), count);
        if (positions.size() < count) {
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
        for (int index = 0; index < count; index++) {
            SpawnPosition position = positions.get(index);
            EntityZombieMinion minion = createMinion(context.getCaster(), lifetime, potency, healthMultiplier);
            minion.setLocationAndAngles(
                position.x() + 0.5,
                position.y(),
                position.z() + 0.5,
                context.getCaster().rotationYaw,
                0);
            if (!world.spawnEntityInWorld(minion)) {
                spawned.forEach(EntityZombieMinion::setDead);
                return false;
            }
            spawned.add(minion);
        }

        world.playSoundAtEntity(context.getCaster(), CAST_SOUND, CAST_SOUND_VOLUME, CAST_SOUND_PITCH);
        return true;
    }

    private static EntityZombieMinion createMinion(EntityLivingBase caster, int lifetime, double potency,
        double healthMultiplier) {
        return new EntityZombieMinion(caster.worldObj, caster, lifetime, potency, healthMultiplier);
    }
}
