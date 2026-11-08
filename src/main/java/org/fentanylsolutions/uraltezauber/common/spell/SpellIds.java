package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.Locale;
import java.util.regex.Pattern;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;

public final class SpellIds {

    public static final ResourceLocation LIGHTNING_HAMMER = id("lightning_hammer");
    public static final ResourceLocation LIGHTNING_WEB = id("lightning_web");
    public static final ResourceLocation SUMMON_STORM_ELEMENTAL = id("summon_storm_elemental");
    public static final ResourceLocation PLAGUE_OF_DARKNESS = id("plague_of_darkness");
    public static final ResourceLocation SUMMON_SKELETON_LEGION = id("summon_skeleton_legion");
    public static final ResourceLocation SUMMON_SHADOW_WRAITH = id("summon_shadow_wraith");
    public static final ResourceLocation FORESTS_CURSE = id("forests_curse");
    public static final ResourceLocation FLIGHT = id("flight");
    public static final ResourceLocation SILVERFISH_SWARM = id("silverfish_swarm");
    public static final ResourceLocation EARTHQUAKE = id("earthquake");
    public static final ResourceLocation BLACK_HOLE = id("black_hole");
    public static final ResourceLocation SHOCKWAVE = id("shockwave");
    public static final ResourceLocation SUMMON_IRON_GOLEM = id("summon_iron_golem");
    public static final ResourceLocation ARROW_RAIN = id("arrow_rain");
    public static final ResourceLocation DIAMONDFLESH = id("diamondflesh");
    public static final ResourceLocation FONT_OF_VITALITY = id("font_of_vitality");
    public static final ResourceLocation FONT_OF_MANA = id("font_of_mana");
    public static final ResourceLocation MINE = id("mine");
    public static final ResourceLocation CONJURE_BLOCK = id("conjure_block");
    public static final ResourceLocation MUFFLE = id("muffle");
    public static final ResourceLocation WARD = id("ward");
    public static final ResourceLocation EVADE = id("evade");
    public static final ResourceLocation GRAPPLE = id("grapple");
    public static final ResourceLocation ICEBALL = id("iceball");
    public static final ResourceLocation FROST_BARRIER = id("frost_barrier");
    public static final ResourceLocation CHARGE = id("charge");
    public static final ResourceLocation BLINDING_FLASH = id("blinding_flash");
    public static final ResourceLocation REVERSAL = id("reversal");
    public static final ResourceLocation ENRAGE = id("enrage");
    public static final ResourceLocation DIVINATION = id("divination");
    public static final ResourceLocation EMPOWERING_PRESENCE = id("empowering_presence");
    public static final ResourceLocation MARK_SACRIFICE = id("mark_sacrifice");
    public static final ResourceLocation DISINTEGRATION = id("disintegration");
    public static final ResourceLocation COMBUSTION_RUNE = id("combustion_rune");
    public static final ResourceLocation FROST_STEP = id("frost_step");
    public static final ResourceLocation PERMAFROST = id("permafrost");
    public static final ResourceLocation PARALYSIS = id("paralysis");
    public static final ResourceLocation STORMCLOUD = id("stormcloud");
    public static final ResourceLocation SHULKER_BULLET = id("shulker_bullet");
    public static final ResourceLocation CURSE_OF_UNDEATH = id("curse_of_undeath");
    public static final ResourceLocation DRAGON_FIREBALL = id("dragon_fireball");
    public static final ResourceLocation WITHERING_TOTEM = id("withering_totem");
    public static final ResourceLocation FANGS = id("fangs");
    public static final ResourceLocation GREATER_TELEKINESIS = id("greater_telekinesis");
    public static final ResourceLocation VEX_SWARM = id("vex_swarm");
    public static final ResourceLocation ARCANE_LOCK = id("arcane_lock");
    public static final ResourceLocation CONTAINMENT = id("containment");
    public static final ResourceLocation GUARDIAN_BEAM = id("guardian_beam");
    public static final ResourceLocation SATIETY = id("satiety");
    public static final ResourceLocation GREATER_WARD = id("greater_ward");
    public static final ResourceLocation RAY_OF_PURIFICATION = id("ray_of_purification");
    public static final ResourceLocation REMOVE_CURSE = id("remove_curse");
    public static final ResourceLocation MIRAGE = id("mirage");
    public static final ResourceLocation RADIANT_TOTEM = id("radiant_totem");
    public static final ResourceLocation FIRESTORM = id("firestorm");
    public static final ResourceLocation FLAMECATCHER = id("flamecatcher");
    public static final ResourceLocation POSSESSION = id("possession");
    public static final ResourceLocation CURSE_OF_ENFEEBLEMENT = id("curse_of_enfeeblement");
    public static final ResourceLocation ZOMBIE_APOCALYPSE = id("zombie_apocalypse");
    public static final ResourceLocation FOREST_OF_THORNS = id("forest_of_thorns");
    public static final ResourceLocation BOULDER = id("boulder");
    public static final ResourceLocation SPEED_TIME = id("speed_time");
    public static final ResourceLocation SLOW_TIME = id("slow_time");
    public static final ResourceLocation RESURRECTION = id("resurrection");
    public static final ResourceLocation CELESTIAL_SMITE = id("celestial_smite");

    public static final ResourceLocation MAGIC_MISSILE = WandData.DEFAULT_SPELL;
    public static final ResourceLocation IGNITE = id("ignite");
    public static final ResourceLocation SMOKE_BOMB = id("smoke_bomb");
    public static final ResourceLocation FREEZE = id("freeze");
    public static final ResourceLocation SNOWBALL = id("snowball");
    public static final ResourceLocation ARC = id("arc");
    public static final ResourceLocation THUNDERBOLT = id("thunderbolt");
    public static final ResourceLocation SUMMON_ZOMBIE = id("summon_zombie");
    public static final ResourceLocation MIND_TRICK = id("mind_trick");
    public static final ResourceLocation SNARE = id("snare");
    public static final ResourceLocation DART = id("dart");
    public static final ResourceLocation LEAP = id("leap");
    public static final ResourceLocation LIGHT = id("light");
    public static final ResourceLocation HEAL = id("heal");
    public static final ResourceLocation TELEKINESIS = id("telekinesis");
    public static final ResourceLocation FLAME_RAY = id("flame_ray");
    public static final ResourceLocation CURE_EFFECTS = id("cure_effects");
    public static final ResourceLocation TRANSPORTATION = id("transportation");
    public static final ResourceLocation FIREBALL = id("fireball");
    public static final ResourceLocation FIREBOMB = id("firebomb");
    public static final ResourceLocation FIRE_SIGIL = id("fire_sigil");
    public static final ResourceLocation FIREBOLT = id("firebolt");
    public static final ResourceLocation POCKET_FURNACE = id("pocket_furnace");
    public static final ResourceLocation FROST_RAY = id("frost_ray");
    public static final ResourceLocation SUMMON_SNOW_GOLEM = id("summon_snow_golem");
    public static final ResourceLocation ICE_SHARD = id("ice_shard");
    public static final ResourceLocation ICE_STATUE = id("ice_statue");
    public static final ResourceLocation FROST_SIGIL = id("frost_sigil");
    public static final ResourceLocation LIGHTNING_RAY = id("lightning_ray");
    public static final ResourceLocation SPARK_BOMB = id("spark_bomb");
    public static final ResourceLocation HOMING_SPARK = id("homing_spark");
    public static final ResourceLocation LIGHTNING_SIGIL = id("lightning_sigil");
    public static final ResourceLocation LIGHTNING_ARROW = id("lightning_arrow");
    public static final ResourceLocation LIFE_DRAIN = id("life_drain");
    public static final ResourceLocation SUMMON_SKELETON = id("summon_skeleton");
    public static final ResourceLocation METAMORPHOSIS = id("metamorphosis");
    public static final ResourceLocation WITHER = id("wither");
    public static final ResourceLocation INTIMIDATE = id("intimidate");
    public static final ResourceLocation BANISH = id("banish");
    public static final ResourceLocation POISON = id("poison");
    public static final ResourceLocation GROWTH_AURA = id("growth_aura");
    public static final ResourceLocation BUBBLE = id("bubble");
    public static final ResourceLocation WHIRLWIND = id("whirlwind");
    public static final ResourceLocation POISON_BOMB = id("poison_bomb");
    public static final ResourceLocation SUMMON_SPIRIT_WOLF = id("summon_spirit_wolf");
    public static final ResourceLocation SIXTH_SENSE = id("sixth_sense");
    public static final ResourceLocation DARKVISION = id("darkvision");
    public static final ResourceLocation BLINK = id("blink");
    public static final ResourceLocation AGILITY = id("agility");
    public static final ResourceLocation CONJURE_SWORD = id("conjure_sword");
    public static final ResourceLocation CONJURE_PICKAXE = id("conjure_pickaxe");
    public static final ResourceLocation CONJURE_BOW = id("conjure_bow");
    public static final ResourceLocation FORCE_ARROW = id("force_arrow");
    public static final ResourceLocation CLAIRVOYANCE = id("clairvoyance");
    public static final ResourceLocation POCKET_WORKBENCH = id("pocket_workbench");
    public static final ResourceLocation IMBUE_WEAPON = id("imbue_weapon");
    public static final ResourceLocation SHIELD = id("shield");
    public static final ResourceLocation REPLENISH_HUNGER = id("replenish_hunger");
    public static final ResourceLocation HEAL_ALLY = id("heal_ally");
    public static final ResourceLocation INVIGORATING_PRESENCE = id("invigorating_presence");
    public static final ResourceLocation OAKFLESH = id("oakflesh");
    public static final ResourceLocation SUMMON_BLAZE = id("summon_blaze");
    public static final ResourceLocation RING_OF_FIRE = id("ring_of_fire");
    public static final ResourceLocation DETONATE = id("detonate");
    public static final ResourceLocation FIRE_RESISTANCE = id("fire_resistance");
    public static final ResourceLocation FIRESKIN = id("fireskin");
    public static final ResourceLocation FLAMING_AXE = id("flaming_axe");
    public static final ResourceLocation GREATER_FIREBALL = id("greater_fireball");
    public static final ResourceLocation FLAMING_WEAPON = id("flaming_weapon");
    public static final ResourceLocation BLIZZARD = id("blizzard");
    public static final ResourceLocation SUMMON_ICE_WRAITH = id("summon_ice_wraith");
    public static final ResourceLocation ICE_SHROUD = id("ice_shroud");
    public static final ResourceLocation ICE_CHARGE = id("ice_charge");
    public static final ResourceLocation FROST_AXE = id("frost_axe");
    public static final ResourceLocation ICE_LANCE = id("ice_lance");
    public static final ResourceLocation FREEZING_WEAPON = id("freezing_weapon");
    public static final ResourceLocation ICE_SPIKES = id("ice_spikes");
    public static final ResourceLocation INVOKE_WEATHER = id("invoke_weather");
    public static final ResourceLocation CHAIN_LIGHTNING = id("chain_lightning");
    public static final ResourceLocation LIGHTNING_BOLT = id("lightning_bolt");
    public static final ResourceLocation SUMMON_LIGHTNING_WRAITH = id("summon_lightning_wraith");
    public static final ResourceLocation STATIC_AURA = id("static_aura");
    public static final ResourceLocation LIGHTNING_DISC = id("lightning_disc");
    public static final ResourceLocation LIGHTNING_PULSE = id("lightning_pulse");
    public static final ResourceLocation MIND_CONTROL = id("mind_control");
    public static final ResourceLocation SUMMON_WITHER_SKELETON = id("summon_wither_skeleton");
    public static final ResourceLocation ENTRAPMENT = id("entrapment");
    public static final ResourceLocation WITHER_SKULL = id("wither_skull");
    public static final ResourceLocation DARKNESS_ORB = id("darkness_orb");
    public static final ResourceLocation SHADOW_WARD = id("shadow_ward");
    public static final ResourceLocation DECAY = id("decay");
    public static final ResourceLocation CURSE_OF_SOULBINDING = id("curse_of_soulbinding");
    public static final ResourceLocation WATER_BREATHING = id("water_breathing");
    public static final ResourceLocation TORNADO = id("tornado");
    public static final ResourceLocation GLIDE = id("glide");
    public static final ResourceLocation SUMMON_SPIRIT_HORSE = id("summon_spirit_horse");
    public static final ResourceLocation SPIDER_SWARM = id("spider_swarm");
    public static final ResourceLocation SLIME = id("slime");
    public static final ResourceLocation COBWEBS = id("cobwebs");
    public static final ResourceLocation PETRIFY = id("petrify");
    public static final ResourceLocation INVISIBILITY = id("invisibility");
    public static final ResourceLocation LEVITATION = id("levitation");
    public static final ResourceLocation FORCE_ORB = id("force_orb");
    public static final ResourceLocation SPECTRAL_PATHWAY = id("spectral_pathway");
    /** Only defined alongside Dimensional Doors. */
    public static final ResourceLocation SPECTRAL_WARP_DOOR = id("spectral_warp_door");
    public static final ResourceLocation SPECTRAL_POCKET_DOOR = id("spectral_pocket_door");
    public static final ResourceLocation CLEANSE_RIFT = id("cleanse_rift");
    public static final ResourceLocation STABILIZE_RIFT = id("stabilize_rift");
    public static final ResourceLocation RIFT_WORMHOLE = id("rift_wormhole");
    public static final ResourceLocation PHASE_STEP = id("phase_step");
    public static final ResourceLocation VANISHING_BOX = id("vanishing_box");
    public static final ResourceLocation DECOY = id("decoy");
    public static final ResourceLocation CONJURE_ARMOUR = id("conjure_armour");
    public static final ResourceLocation GREATER_HEAL = id("greater_heal");
    public static final ResourceLocation HEALING_AURA = id("healing_aura");
    public static final ResourceLocation FORCEFIELD = id("forcefield");
    public static final ResourceLocation IRONFLESH = id("ironflesh");
    public static final ResourceLocation TRANSIENCE = id("transience");
    public static final ResourceLocation ARCANE_JAMMER = id("arcane_jammer");
    public static final ResourceLocation GROUP_HEAL = id("group_heal");
    public static final ResourceLocation METEOR = id("meteor");
    public static final ResourceLocation FIRE_BREATH = id("fire_breath");
    public static final ResourceLocation SUMMON_PHOENIX = id("summon_phoenix");
    public static final ResourceLocation ICE_AGE = id("ice_age");
    public static final ResourceLocation WALL_OF_FROST = id("wall_of_frost");
    public static final ResourceLocation SUMMON_ICE_GIANT = id("summon_ice_giant");
    public static final ResourceLocation HAILSTORM = id("hailstorm");
    public static final ResourceLocation THUNDERSTORM = id("thunderstorm");
    public static final ResourceLocation NONE = WandData.EMPTY_SPELL;

    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    public static ResourceLocation parse(String value) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Resource ID must not be empty");
        }
        String normalized = value.indexOf(':') < 0 ? UralteZauber.MODID + ":" + value : value;
        if (!normalized.equals(normalized.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Resource ID must be lowercase: " + value);
        }
        int separator = normalized.indexOf(':');
        if (separator <= 0 || separator != normalized.lastIndexOf(':') || separator == normalized.length() - 1) {
            throw new IllegalArgumentException("Invalid resource ID: " + value);
        }
        String namespace = normalized.substring(0, separator);
        String path = normalized.substring(separator + 1);
        if (!NAMESPACE.matcher(namespace)
            .matches()
            || !PATH.matcher(path)
                .matches()
            || path.startsWith("/")
            || path.endsWith("/")
            || path.contains("..")) {
            throw new IllegalArgumentException("Invalid resource ID: " + value);
        }
        return new ResourceLocation(namespace, path);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(UralteZauber.MODID, path);
    }

    private SpellIds() {}
}
