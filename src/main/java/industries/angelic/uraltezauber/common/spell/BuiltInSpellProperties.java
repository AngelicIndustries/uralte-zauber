package industries.angelic.uraltezauber.common.spell;

import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyCodecs;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey;
import industries.angelic.uraltezauber.api.spell.property.SpellPropertyRegistry;

public final class BuiltInSpellProperties {

    public static final SpellPropertyKey<Integer> WAIT_TIME = nonNegativeInteger("wait_time");

    public static final SpellPropertyKey<Double> TIME_INCREMENT = nonNegativeDouble("time_increment");
    public static final SpellPropertyKey<Double> EXTRA_TICKS = nonNegativeDouble("extra_ticks");
    public static final SpellPropertyKey<Integer> SLOW_TIME_DURATION = nonNegativeInteger("slow_time_duration");
    public static final SpellPropertyKey<Integer> SLOW_TIME_STRENGTH = nonNegativeInteger("slow_time_strength");

    public static final SpellPropertyKey<Integer> SHOT_COUNT = nonNegativeInteger("shot_count");
    public static final SpellPropertyKey<Integer> MINION_SPAWN_INTERVAL = positiveInteger("minion_spawn_interval");

    public static final SpellPropertyKey<Integer> MIRAGE_DURATION = nonNegativeInteger("mirage_duration");
    public static final SpellPropertyKey<Integer> MIRAGE_STRENGTH = nonNegativeInteger("mirage_strength");

    public static final SpellPropertyKey<Integer> AIR_DEPLETION = nonNegativeInteger("air_depletion");
    public static final SpellPropertyKey<Double> UNDEAD_DAMAGE_MULTIPLIER = nonNegativeDouble(
        "undead_damage_multiplier");

    public static final SpellPropertyKey<Double> HOLD_RANGE = nonNegativeDouble("hold_range");
    public static final SpellPropertyKey<Double> THROW_VELOCITY = nonNegativeDouble("throw_velocity");

    public static final SpellPropertyKey<Integer> WAIT_TICKS = nonNegativeInteger("wait_ticks");
    public static final SpellPropertyKey<Integer> REAPPLICATION_DELAY = nonNegativeInteger("reapplication_delay");
    public static final SpellPropertyKey<Double> FINAL_RADIUS = nonNegativeDouble("final_radius");

    public static final SpellPropertyKey<Integer> MAX_TARGETS = nonNegativeInteger("max_targets");
    public static final SpellPropertyKey<Double> MAX_EXPLOSION_DAMAGE = nonNegativeDouble("max_explosion_damage");

    public static final SpellPropertyKey<Double> CRITICAL_HEALTH = nonNegativeDouble("critical_health");
    public static final SpellPropertyKey<Double> PLAYER_EFFECT_DURATION_MULTIPLIER = nonNegativeDouble(
        "player_effect_duration_multiplier");

    public static final SpellPropertyKey<Integer> FROST_STEP_DURATION = nonNegativeInteger("frost_step_duration");
    public static final SpellPropertyKey<Integer> FROST_STEP_STRENGTH = nonNegativeInteger("frost_step_strength");

    public static final SpellPropertyKey<Integer> EMBER_COUNT = nonNegativeInteger("ember_count");
    public static final SpellPropertyKey<Integer> EMBER_LIFETIME = nonNegativeInteger("ember_lifetime");

    public static final SpellPropertyKey<Integer> BLOCK_LIFETIME = nonNegativeInteger("block_lifetime");
    public static final SpellPropertyKey<Integer> MUFFLE_DURATION = nonNegativeInteger("muffle_duration");
    public static final SpellPropertyKey<Integer> MUFFLE_STRENGTH = nonNegativeInteger("muffle_strength");
    public static final SpellPropertyKey<Integer> WARD_DURATION = nonNegativeInteger("ward_duration");
    public static final SpellPropertyKey<Integer> WARD_STRENGTH = nonNegativeInteger("ward_strength");
    public static final SpellPropertyKey<Integer> REVERSED_EFFECTS = nonNegativeInteger("reversed_effects");
    public static final SpellPropertyKey<Double> EVADE_VELOCITY = nonNegativeDouble("evade_velocity");
    public static final SpellPropertyKey<Double> EXTENSION_SPEED = nonNegativeDouble("extension_speed");
    public static final SpellPropertyKey<Double> REEL_SPEED = nonNegativeDouble("reel_speed");
    public static final SpellPropertyKey<Double> CHARGE_SPEED = nonNegativeDouble("charge_speed");
    public static final SpellPropertyKey<Double> POTENCY_PER_LEVEL = nonNegativeDouble("potency_per_level");

    public static final SpellPropertyKey<Integer> ATTACK_INTERVAL = positiveInteger("attack_interval");
    public static final SpellPropertyKey<Double> SPREAD_SPEED = nonNegativeDouble("spread_speed");
    public static final SpellPropertyKey<Double> MAX_REPULSION_VELOCITY = nonNegativeDouble("max_repulsion_velocity");
    public static final SpellPropertyKey<Integer> DIAMONDFLESH_DURATION = nonNegativeInteger("diamondflesh_duration");
    public static final SpellPropertyKey<Integer> DIAMONDFLESH_STRENGTH = nonNegativeInteger("diamondflesh_strength");
    public static final SpellPropertyKey<Integer> ABSORPTION_DURATION = nonNegativeInteger("absorption_duration");
    public static final SpellPropertyKey<Integer> ABSORPTION_STRENGTH = nonNegativeInteger("absorption_strength");
    public static final SpellPropertyKey<Integer> REGENERATION_DURATION = nonNegativeInteger("regeneration_duration");
    public static final SpellPropertyKey<Integer> REGENERATION_STRENGTH = nonNegativeInteger("regeneration_strength");

    public static final SpellPropertyKey<Integer> LENGTH = positiveInteger("length");
    public static final SpellPropertyKey<Integer> WALL_THICKNESS = nonNegativeInteger("wall_thickness");
    public static final SpellPropertyKey<Integer> DECOY_LIFETIME = positiveInteger("decoy_lifetime");
    public static final SpellPropertyKey<Double> MOB_TRICK_CHANCE = probability("mob_trick_chance");
    public static final SpellPropertyKey<Integer> FREEZE_DURATION = positiveInteger("freeze_duration");
    public static final SpellPropertyKey<Integer> LIGHTNING_BOLTS = positiveInteger("lightning_bolts");

    public static final SpellPropertyKey<Double> DAMAGE = nonNegativeDouble("damage");
    public static final SpellPropertyKey<Double> PRIMARY_DAMAGE = nonNegativeDouble("primary_damage");
    public static final SpellPropertyKey<Double> SECONDARY_DAMAGE = nonNegativeDouble("secondary_damage");
    public static final SpellPropertyKey<Double> TERTIARY_DAMAGE = nonNegativeDouble("tertiary_damage");
    public static final SpellPropertyKey<Double> MAX_DAMAGE = nonNegativeDouble("max_damage");
    public static final SpellPropertyKey<Double> DIRECT_DAMAGE = nonNegativeDouble("direct_damage");
    public static final SpellPropertyKey<Double> SPLASH_DAMAGE = nonNegativeDouble("splash_damage");
    public static final SpellPropertyKey<Double> RANGE = nonNegativeDouble("range");
    public static final SpellPropertyKey<Double> KNOCKBACK_STRENGTH = nonNegativeDouble("knockback_strength");
    public static final SpellPropertyKey<Double> BLAST_RADIUS = nonNegativeDouble("blast_radius");
    public static final SpellPropertyKey<Double> EXPLOSION_POWER = nonNegativeDouble("explosion_power");
    public static final SpellPropertyKey<Double> EFFECT_RADIUS = nonNegativeDouble("effect_radius");
    public static final SpellPropertyKey<Double> SECONDARY_RANGE = nonNegativeDouble("secondary_range");
    public static final SpellPropertyKey<Double> TERTIARY_RANGE = nonNegativeDouble("tertiary_range");
    public static final SpellPropertyKey<Double> MINIMUM_TELEPORT_DISTANCE = nonNegativeDouble(
        "minimum_teleport_distance");
    public static final SpellPropertyKey<Double> MAXIMUM_TELEPORT_DISTANCE = nonNegativeDouble(
        "maximum_teleport_distance");
    public static final SpellPropertyKey<Double> SEEKING_STRENGTH = nonNegativeDouble("seeking_strength");
    public static final SpellPropertyKey<Double> REPULSION_VELOCITY = nonNegativeDouble("repulsion_velocity");
    public static final SpellPropertyKey<Double> ACCELERATION = nonNegativeDouble("acceleration");
    public static final SpellPropertyKey<Double> SPEED = nonNegativeDouble("speed");
    public static final SpellPropertyKey<Double> FALL_SPEED = nonNegativeDouble("fall_speed");
    public static final SpellPropertyKey<Double> UPWARD_ACCELERATION = nonNegativeDouble("upward_acceleration");
    public static final SpellPropertyKey<Integer> BURN_DURATION = nonNegativeInteger("burn_duration");
    public static final SpellPropertyKey<Integer> EFFECT_DURATION = nonNegativeInteger("effect_duration");
    public static final SpellPropertyKey<Integer> MINIMUM_EFFECT_DURATION = nonNegativeInteger(
        "minimum_effect_duration");
    public static final SpellPropertyKey<Integer> DURATION = nonNegativeInteger("duration");
    public static final SpellPropertyKey<Integer> DAMAGE_INTERVAL = positiveInteger("damage_interval");
    public static final SpellPropertyKey<Integer> EFFECT_STRENGTH = nonNegativeInteger("effect_strength");
    /** The hardest blocks it breaks, as a pickaxe's tier: 0 wood, 1 stone, 2 iron, 3 diamond. */
    public static final SpellPropertyKey<Integer> HARVEST_LEVEL = nonNegativeInteger("harvest_level");
    /** How many statuses a cure lifts, the harmful first. */
    public static final SpellPropertyKey<Integer> EFFECTS_CURED = nonNegativeInteger("effects_cured");
    public static final SpellPropertyKey<Integer> ICE_SHROUD_DURATION = nonNegativeInteger("ice_shroud_duration");
    public static final SpellPropertyKey<Integer> ICE_SHROUD_STRENGTH = nonNegativeInteger("ice_shroud_strength");
    public static final SpellPropertyKey<Integer> STATIC_AURA_DURATION = nonNegativeInteger("static_aura_duration");
    public static final SpellPropertyKey<Integer> STATIC_AURA_STRENGTH = nonNegativeInteger("static_aura_strength");
    public static final SpellPropertyKey<Integer> SPEED_DURATION = nonNegativeInteger("speed_duration");
    public static final SpellPropertyKey<Integer> SPEED_STRENGTH = nonNegativeInteger("speed_strength");
    public static final SpellPropertyKey<Integer> JUMP_BOOST_DURATION = nonNegativeInteger("jump_boost_duration");
    public static final SpellPropertyKey<Integer> JUMP_BOOST_STRENGTH = nonNegativeInteger("jump_boost_strength");
    public static final SpellPropertyKey<Integer> MINION_LIFETIME = nonNegativeInteger("minion_lifetime");
    public static final SpellPropertyKey<Double> SUMMON_POWER = nonNegativeDouble("summon_power");
    public static final SpellPropertyKey<Integer> MINION_COUNT = positiveInteger("minion_count");
    public static final SpellPropertyKey<Double> SUMMON_RADIUS = nonNegativeDouble("summon_radius");
    public static final SpellPropertyKey<Double> HEALTH = nonNegativeDouble("health");
    public static final SpellPropertyKey<Double> HEAL_FACTOR = nonNegativeDouble("heal_factor");
    public static final SpellPropertyKey<Integer> HUNGER_POINTS = nonNegativeInteger("hunger_points");
    public static final SpellPropertyKey<Double> SATURATION_MODIFIER = nonNegativeDouble("saturation_modifier");
    public static final SpellPropertyKey<Double> HORIZONTAL_SPEED = nonNegativeDouble("horizontal_speed");
    public static final SpellPropertyKey<Double> VERTICAL_SPEED = nonNegativeDouble("vertical_speed");
    public static final SpellPropertyKey<Integer> TELEPORT_COUNTDOWN = positiveInteger("teleport_countdown");
    public static final SpellPropertyKey<Integer> ITEMS_SMELTED = positiveInteger("items_smelted");
    public static final SpellPropertyKey<Integer> COOK_TIME = positiveInteger("cook_time");
    public static final SpellPropertyKey<Integer> SECONDARY_MAX_TARGETS = nonNegativeInteger("secondary_max_targets");
    public static final SpellPropertyKey<Integer> TERTIARY_MAX_TARGETS = nonNegativeInteger("tertiary_max_targets");
    public static final SpellPropertyKey<Integer> DIRECT_EFFECT_DURATION = nonNegativeInteger("direct_effect_duration");
    public static final SpellPropertyKey<Integer> DIRECT_EFFECT_STRENGTH = nonNegativeInteger("direct_effect_strength");
    public static final SpellPropertyKey<Integer> SPLASH_EFFECT_DURATION = nonNegativeInteger("splash_effect_duration");
    public static final SpellPropertyKey<Integer> SPLASH_EFFECT_STRENGTH = nonNegativeInteger("splash_effect_strength");
    public static final SpellPropertyKey<Integer> ITEM_LIFETIME = positiveInteger("item_lifetime");
    public static final SpellPropertyKey<Integer> ICE_SHARDS = nonNegativeInteger("ice_shards");
    public static final SpellPropertyKey<Integer> ICE_SPIKE_COUNT = nonNegativeInteger("ice_spike_count");
    public static final SpellPropertyKey<Integer> DECAY_PATCHES_SPAWNED = nonNegativeInteger("decay_patches_spawned");
    public static final SpellPropertyKey<Integer> BARRIER_WIDTH = positiveInteger("barrier_width");
    /** Of the harm a Font of Mana's totem deals, the share, in hundredths, its ring's allies take in as mana. */
    public static final SpellPropertyKey<Double> MANA_LEECH = nonNegativeDouble("mana_leech");
    /** Armour points a full set of conjured armour gives. */
    public static final SpellPropertyKey<Integer> PROTECTION = positiveInteger("protection");
    public static final SpellPropertyKey<Double> THUNDERSTORM_CHANCE = probability("thunderstorm_chance");
    public static final SpellPropertyKey<Double> REFLECTED_FRACTION = probability("reflected_fraction");

    public static SpellPropertyRegistry createRegistry() {
        SpellPropertyRegistry registry = new SpellPropertyRegistry();
        registry.register(MIRAGE_DURATION);
        registry.register(TIME_INCREMENT);
        registry.register(EXTRA_TICKS);
        registry.register(SLOW_TIME_DURATION);
        registry.register(WAIT_TIME);
        registry.register(SLOW_TIME_STRENGTH);
        registry.register(SHOT_COUNT);
        registry.register(MINION_SPAWN_INTERVAL);
        registry.register(MIRAGE_STRENGTH);
        registry.register(AIR_DEPLETION);
        registry.register(UNDEAD_DAMAGE_MULTIPLIER);
        registry.register(HOLD_RANGE);
        registry.register(THROW_VELOCITY);
        registry.register(WAIT_TICKS);
        registry.register(REAPPLICATION_DELAY);
        registry.register(FINAL_RADIUS);
        registry.register(MAX_TARGETS);
        registry.register(MAX_EXPLOSION_DAMAGE);
        registry.register(BLOCK_LIFETIME);
        registry.register(CRITICAL_HEALTH);
        registry.register(PLAYER_EFFECT_DURATION_MULTIPLIER);
        registry.register(FROST_STEP_DURATION);
        registry.register(FROST_STEP_STRENGTH);
        registry.register(EMBER_COUNT);
        registry.register(EMBER_LIFETIME);
        registry.register(MUFFLE_DURATION);
        registry.register(MUFFLE_STRENGTH);
        registry.register(WARD_DURATION);
        registry.register(WARD_STRENGTH);
        registry.register(REVERSED_EFFECTS);
        registry.register(EVADE_VELOCITY);
        registry.register(EXTENSION_SPEED);
        registry.register(REEL_SPEED);
        registry.register(CHARGE_SPEED);
        registry.register(POTENCY_PER_LEVEL);
        registry.register(ATTACK_INTERVAL);
        registry.register(SPREAD_SPEED);
        registry.register(MAX_REPULSION_VELOCITY);
        registry.register(DIAMONDFLESH_DURATION);
        registry.register(DIAMONDFLESH_STRENGTH);
        registry.register(ABSORPTION_DURATION);
        registry.register(ABSORPTION_STRENGTH);
        registry.register(REGENERATION_DURATION);
        registry.register(REGENERATION_STRENGTH);
        registry.register(LENGTH);
        registry.register(WALL_THICKNESS);
        registry.register(DECOY_LIFETIME);
        registry.register(MOB_TRICK_CHANCE);
        registry.register(FREEZE_DURATION);
        registry.register(LIGHTNING_BOLTS);
        registry.register(DAMAGE);
        registry.register(PRIMARY_DAMAGE);
        registry.register(SECONDARY_DAMAGE);
        registry.register(TERTIARY_DAMAGE);
        registry.register(MAX_DAMAGE);
        registry.register(DIRECT_DAMAGE);
        registry.register(SPLASH_DAMAGE);
        registry.register(RANGE);
        registry.register(KNOCKBACK_STRENGTH);
        registry.register(BLAST_RADIUS);
        registry.register(EXPLOSION_POWER);
        registry.register(EFFECT_RADIUS);
        registry.register(SECONDARY_RANGE);
        registry.register(TERTIARY_RANGE);
        registry.register(MINIMUM_TELEPORT_DISTANCE);
        registry.register(MAXIMUM_TELEPORT_DISTANCE);
        registry.register(SEEKING_STRENGTH);
        registry.register(REPULSION_VELOCITY);
        registry.register(ACCELERATION);
        registry.register(SPEED);
        registry.register(FALL_SPEED);
        registry.register(UPWARD_ACCELERATION);
        registry.register(BURN_DURATION);
        registry.register(EFFECT_DURATION);
        registry.register(MINIMUM_EFFECT_DURATION);
        registry.register(DURATION);
        registry.register(DAMAGE_INTERVAL);
        registry.register(EFFECT_STRENGTH);
        registry.register(HARVEST_LEVEL);
        registry.register(EFFECTS_CURED);
        registry.register(ICE_SHROUD_DURATION);
        registry.register(ICE_SHROUD_STRENGTH);
        registry.register(STATIC_AURA_DURATION);
        registry.register(STATIC_AURA_STRENGTH);
        registry.register(SPEED_DURATION);
        registry.register(SPEED_STRENGTH);
        registry.register(JUMP_BOOST_DURATION);
        registry.register(JUMP_BOOST_STRENGTH);
        registry.register(MINION_LIFETIME);
        registry.register(MINION_COUNT);
        registry.register(SUMMON_POWER);
        registry.register(SUMMON_RADIUS);
        registry.register(HEALTH);
        registry.register(HEAL_FACTOR);
        registry.register(HUNGER_POINTS);
        registry.register(SATURATION_MODIFIER);
        registry.register(HORIZONTAL_SPEED);
        registry.register(VERTICAL_SPEED);
        registry.register(TELEPORT_COUNTDOWN);
        registry.register(ITEMS_SMELTED);
        registry.register(COOK_TIME);
        registry.register(SECONDARY_MAX_TARGETS);
        registry.register(TERTIARY_MAX_TARGETS);
        registry.register(DIRECT_EFFECT_DURATION);
        registry.register(DIRECT_EFFECT_STRENGTH);
        registry.register(SPLASH_EFFECT_DURATION);
        registry.register(SPLASH_EFFECT_STRENGTH);
        registry.register(ITEM_LIFETIME);
        registry.register(ICE_SHARDS);
        registry.register(ICE_SPIKE_COUNT);
        registry.register(DECAY_PATCHES_SPAWNED);
        registry.register(BARRIER_WIDTH);
        registry.register(PROTECTION);
        registry.register(MANA_LEECH);
        registry.register(THUNDERSTORM_CHANCE);
        registry.register(REFLECTED_FRACTION);
        return registry;
    }

    private static SpellPropertyKey<Double> nonNegativeDouble(String path) {
        return new SpellPropertyKey<>(
            id(path),
            Double.class,
            SpellPropertyCodecs.DOUBLE,
            value -> value >= 0,
            "a non-negative finite number");
    }

    private static SpellPropertyKey<Integer> nonNegativeInteger(String path) {
        return new SpellPropertyKey<>(
            id(path),
            Integer.class,
            SpellPropertyCodecs.INTEGER,
            value -> value >= 0,
            "a non-negative integer");
    }

    private static SpellPropertyKey<Integer> positiveInteger(String path) {
        return new SpellPropertyKey<>(
            id(path),
            Integer.class,
            SpellPropertyCodecs.INTEGER,
            value -> value > 0,
            "a positive integer");
    }

    private static SpellPropertyKey<Double> probability(String path) {
        return new SpellPropertyKey<>(
            id(path),
            Double.class,
            SpellPropertyCodecs.DOUBLE,
            value -> value >= 0 && value <= 1,
            "a finite probability from 0 to 1");
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(UralteZauber.MODID, path);
    }

    private BuiltInSpellProperties() {}
}
