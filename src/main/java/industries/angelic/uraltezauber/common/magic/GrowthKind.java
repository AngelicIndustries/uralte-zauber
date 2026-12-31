package industries.angelic.uraltezauber.common.magic;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import industries.angelic.uraltezauber.config.MagicConfig;

/**
 * What kind of number a spell property is, by its name: how it grows with the mana where the spell names no amount of
 * its own, its cap by default, the units a player reads it in, and the icon that shows it.
 */
enum GrowthKind {

    /** A status level, 0 for level I: whole levels, a few at most. */
    LEVEL,
    /** Damage or healing: a fixed amount for each doubling. */
    DAMAGE,
    /** Whole things, such as minions or targets: one more for each doubling. */
    COUNT,
    /** Ticks, read in seconds. */
    TICKS,
    /** A strength with no unit of its own, such as a speed: read as a multiple of the weakest form. */
    MULTIPLE,
    /** A radius, in blocks: no cap, its growth easing off as more mana is poured in. */
    RADIUS,
    /** Anything else, in its own unit, such as blocks. */
    PLAIN;

    private static final Set<String> NOT_LEVELS = new HashSet<>(
        Arrays.asList("knockback_strength", "seeking_strength"));
    private static final Set<String> COUNTS = new HashSet<>(
        Arrays.asList("reversed_effects", "effects_cured", "harvest_level"));
    private static final Set<String> MULTIPLES = new HashSet<>(
        Arrays.asList("knockback_strength", "seeking_strength", "saturation_modifier", "speed", "acceleration"));

    static GrowthKind of(String name) {
        if (name.equals("extra_ticks") || name.equals("slow_time_strength")) return COUNT;
        if (name.endsWith("strength") && !NOT_LEVELS.contains(name)) return LEVEL;
        if (name.endsWith("damage") || name.equals("health")) return DAMAGE;
        if (COUNTS.contains(name) || name.endsWith("_count") || name.endsWith("_targets")) return COUNT;
        if (MULTIPLES.contains(name) || name.endsWith("_speed") || name.endsWith("_velocity")) return MULTIPLE;
        if (!name.equals("burn_duration")
            && (name.endsWith("duration") || name.endsWith("lifetime") || name.endsWith("_ticks"))) return TICKS;
        if (name.endsWith("radius")) return RADIUS;
        return PLAIN;
    }

    /** What the property gains for each doubling of the mana, in its own unit, by default. */
    double perDoubling(double base) {
        return switch (this) {
            case LEVEL -> MagicConfig.levelsPerDoubling;
            case DAMAGE -> MagicConfig.damagePerDoubling;
            case COUNT -> MagicConfig.countPerDoubling;
            case RADIUS -> MagicConfig.radiusGrowthShare * base;
            default -> MagicConfig.growthShare * base;
        };
    }

    /** The power the doublings are raised to: 1 for steady growth, less for growth that eases off. */
    double exponent() {
        return this == RADIUS ? MagicConfig.easedGrowthExponent : 1;
    }

    /** The most it reaches by default, in its own unit; 0 for no cap. */
    double cap(double base) {
        return this == LEVEL ? base + MagicConfig.levelsGained : 0;
    }

    /** A player reads the property as so many times its own unit. */
    double scale(double base) {
        return switch (this) {
            case TICKS -> 1 / 20.0;
            case MULTIPLE -> base > 0 ? 1 / base : 1;
            default -> 1;
        };
    }

    /** Whether it counts in whole numbers, as it is read. */
    boolean whole(boolean integer) {
        return this == LEVEL || this == COUNT || integer && this != TICKS && this != MULTIPLE;
    }

    /** The icon that shows a property of this name. */
    static String icon(String name) {
        GrowthKind kind = of(name);
        // How many an arc leaps to, and how far
        if (name.startsWith("secondary_") || name.startsWith("tertiary_")) return "chain";
        if (name.equals("range") || name.endsWith("_range") || name.equals("length")) return "reach";
        if (name.endsWith("radius")) return "radius";
        if (name.equals("knockback_strength") || name.equals("max_repulsion_velocity")) return "knockback";
        if (name.equals("wall_thickness")) return "wall";
        if (name.equals("air_depletion")) return "air";
        if (name.equals("burn_duration")) return "burn";
        if (name.equals("health")) return "healing";
        if (name.equals("summon_power")) return "strength";
        if (name.equals("minion_count")) return "zombies";
        if (name.equals("max_targets")) return "targets";
        if (name.equals("barrier_width")) return "width";
        if (name.equals("mana_leech")) return "cost";
        if (name.endsWith("lifetime")) return "lifetime";
        return switch (kind) {
            case LEVEL -> "level";
            case DAMAGE -> "damage";
            case TICKS -> "duration";
            case MULTIPLE -> "strength";
            default -> name;
        };
    }
}
