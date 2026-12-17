package industries.angelic.uraltezauber.common.item;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import industries.angelic.uraltezauber.api.artefact.ArtefactType;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.wand.BuiltInWandUpgrades;
import industries.angelic.uraltezauber.api.wand.WandUpgradeRegistry;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.config.GameplayConfig;

public final class ModItems {

    static {
        BuiltInWandUpgrades.register();
    }

    public static final Map<WandMaterial, ItemWandPart> WAND_PARTS = new EnumMap<>(WandMaterial.class);
    static {
        for (WandMaterial material : WandMaterial.values())
            if (material != WandMaterial.BLAZE && material != WandMaterial.CRYSTAL)
                WAND_PARTS.put(material, new ItemWandPart(material));
    }
    public static final Item NOVICE_WAND = new ItemNoviceWand();
    public static final Item APPRENTICE_WAND = new ItemApprenticeWand();
    public static final Item ADVANCED_WAND = new ItemAdvancedWand();
    public static final Item MASTER_WAND = new ItemMasterWand();
    private static final Map<SpellTier, Map<SpellElement, Item>> ELEMENTAL_WANDS = createElementalWands();
    public static final ItemArcaneJournal ARCANE_JOURNAL = new ItemArcaneJournal();
    public static final ItemArcaneTome ARCANE_TOME = new ItemArcaneTome();
    public static final ItemWandUpgrade STORAGE_UPGRADE = new ItemWandUpgrade("storage", BuiltInWandUpgrades.STORAGE);
    public static final ItemWandUpgrade SIPHON_UPGRADE = new ItemWandUpgrade("siphon", BuiltInWandUpgrades.SIPHON);
    public static final ItemWandUpgrade CONDENSER_UPGRADE = new ItemWandUpgrade(
        "condenser",
        BuiltInWandUpgrades.CONDENSER);
    public static final ItemWandUpgrade RANGE_UPGRADE = new ItemWandUpgrade("range", BuiltInWandUpgrades.RANGE);
    public static final ItemWandUpgrade DURATION_UPGRADE = new ItemWandUpgrade(
        "duration",
        BuiltInWandUpgrades.DURATION);
    public static final ItemWandUpgrade COOLDOWN_UPGRADE = new ItemWandUpgrade(
        "cooldown",
        BuiltInWandUpgrades.COOLDOWN);
    public static final ItemWandUpgrade BLAST_UPGRADE = new ItemWandUpgrade("blast", BuiltInWandUpgrades.BLAST);
    public static final ItemWandUpgrade ATTUNEMENT_UPGRADE = new ItemWandUpgrade(
        "attunement",
        BuiltInWandUpgrades.ATTUNEMENT);
    public static final ItemWandUpgrade MELEE_UPGRADE = new ItemWandUpgrade("melee", BuiltInWandUpgrades.MELEE);
    public static final ItemSpellBook SPELL_BOOK = new ItemSpellBook();
    public static final ItemSpellScroll SPELL_SCROLL = new ItemSpellScroll();
    public static final Item BLANK_SCROLL = new ItemBlankScroll();
    public static final Item IDENTIFICATION_SCROLL = new ItemIdentificationScroll();
    public static final ItemWizardEgg WIZARD_SPAWN_EGG = new ItemWizardEgg(false);
    public static final ItemWizardEgg EVIL_WIZARD_SPAWN_EGG = new ItemWizardEgg(true);
    public static final Item CRYSTAL_SHARD = new ItemCrystalShard();
    public static final ItemMagicCrystal MAGIC_CRYSTAL = new ItemMagicCrystal();
    public static final Item GRAND_CRYSTAL = new ItemGrandCrystal();
    public static final ItemSpectralDust SPECTRAL_DUST = new ItemSpectralDust();
    public static final Item RUINED_SPELL_BOOK = new Item()
        .setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMisc)
        .setMaxStackSize(16)
        .setUnlocalizedName("uraltezauber.ruined_spell_book")
        .setTextureName("uraltezauber:ruined_spell_book");
    public static final Item MAGIC_SILK = new Item().setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabMaterials)
        .setUnlocalizedName("uraltezauber.magic_silk")
        .setTextureName("uraltezauber:magic_silk");
    public static final ItemWizardArmour WIZARD_HAT = new ItemWizardArmour(0, "hat");
    public static final ItemWizardArmour WIZARD_ROBE = new ItemWizardArmour(1, "robe");
    public static final ItemWizardArmour WIZARD_LEGGINGS = new ItemWizardArmour(2, "leggings");
    public static final ItemWizardArmour WIZARD_BOOTS = new ItemWizardArmour(3, "boots");
    public static final ItemArmourUpgrade RESPLENDENT_THREAD = new ItemArmourUpgrade(
        "resplendent_thread",
        WizardArmourClass.SAGE);
    public static final ItemArmourUpgrade CRYSTAL_SILVER_PLATING = new ItemArmourUpgrade(
        "crystal_silver_plating",
        WizardArmourClass.BATTLEMAGE);
    public static final ItemArmourUpgrade ETHEREAL_CRYSTALWEAVE = new ItemArmourUpgrade(
        "ethereal_crystalweave",
        WizardArmourClass.WARLOCK);
    private static final Map<WizardArmourClass, Map<SpellElement, ItemWizardArmour[]>> ARMOUR = createArmour();
    public static final ItemFirebomb FIREBOMB = new ItemFirebomb();
    public static final ItemPoisonBomb POISON_BOMB = new ItemPoisonBomb();
    public static final ItemSparkBomb SPARK_BOMB = new ItemSparkBomb();
    public static final ItemSpectralSword SPECTRAL_SWORD = new ItemSpectralSword();
    public static final ItemLightningHammer LIGHTNING_HAMMER = new ItemLightningHammer();
    public static final ItemSpectralPickaxe SPECTRAL_PICKAXE = new ItemSpectralPickaxe();
    public static final ItemSpectralBow SPECTRAL_BOW = new ItemSpectralBow();
    public static final ItemFlamecatcher FLAMECATCHER = new ItemFlamecatcher();
    public static final ItemSpectralArmour SPECTRAL_HELMET = new ItemSpectralArmour(0, "helmet");
    public static final ItemSpectralArmour SPECTRAL_CHESTPLATE = new ItemSpectralArmour(1, "chestplate");
    public static final ItemSpectralArmour SPECTRAL_LEGGINGS = new ItemSpectralArmour(2, "leggings");
    public static final ItemSpectralArmour SPECTRAL_BOOTS = new ItemSpectralArmour(3, "boots");
    public static final ItemFlamingAxe FLAMING_AXE = new ItemFlamingAxe();
    public static final ItemFrostAxe FROST_AXE = new ItemFrostAxe();
    public static final ItemArtefact RING_CONDENSING = new ItemArtefact(
        "ring_condensing",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfCondensing);
    public static final ItemArtefact RING_SIPHONING = new ItemArtefact(
        "ring_siphoning",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfSiphoning);
    public static final ItemArtefact RING_BATTLEMAGE = new ItemArtefact(
        "ring_battlemage",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfTheBattlemage);
    public static final ItemArtefact RING_COMBUSTION = new ItemArtefact(
        "ring_combustion",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfCombustion);
    public static final ItemArtefact RING_FIRE_MELEE = new ItemArtefact(
        "ring_fire_melee",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfFieryTouch);
    public static final ItemArtefact RING_FIRE_BIOME = new ItemArtefact(
        "ring_fire_biome",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfTheDesertSun);
    public static final ItemArtefact RING_DISINTEGRATION = new ItemArtefact(
        "ring_disintegration",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfSearingEmbers);
    public static final ItemArtefact RING_METEOR = new ItemArtefact(
        "ring_meteor",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfVolthraa);
    public static final ItemArtefact RING_ICE_MELEE = new ItemArtefact(
        "ring_ice_melee",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfIcyTouch);
    public static final ItemArtefact RING_ICE_BIOME = new ItemArtefact(
        "ring_ice_biome",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfGlaciation);
    public static final ItemArtefact RING_ARCANE_FROST = new ItemArtefact(
        "ring_arcane_frost",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfArcaneFrost);
    public static final ItemArtefact RING_SHATTERING = new ItemArtefact(
        "ring_shattering",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfShattering);
    public static final ItemArtefact RING_LIGHTNING_MELEE = new ItemArtefact(
        "ring_lightning_melee",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfChaining);
    public static final ItemArtefact RING_STORM = new ItemArtefact(
        "ring_storm",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfTheGatheringStorm);
    public static final ItemArtefact RING_SEEKING = new ItemArtefact(
        "ring_seeking",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfAttraction);
    public static final ItemArtefact RING_HAMMER = new ItemArtefact(
        "ring_hammer",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfThalekTheAlmighty);
    public static final ItemArtefact RING_STORMCLOUD = new ItemArtefact(
        "ring_stormcloud",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableLokenzensRing);
    public static final ItemArtefact RING_SOULBINDING = new ItemArtefact(
        "ring_soulbinding",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableSoulwalkersRing);
    public static final ItemArtefact RING_LEECHING = new ItemArtefact(
        "ring_leeching",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfLeeching);
    public static final ItemArtefact RING_NECROMANCY_MELEE = new ItemArtefact(
        "ring_necromancy_melee",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfNecroticTouch);
    public static final ItemArtefact RING_MIND_CONTROL = new ItemArtefact(
        "ring_mind_control",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfThePsychic);
    public static final ItemArtefact RING_POISON = new ItemArtefact(
        "ring_poison",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableSerpentineRing);
    public static final ItemArtefact RING_EARTH_MELEE = new ItemArtefact(
        "ring_earth_melee",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfVenomousTouch);
    public static final ItemArtefact RING_EARTH_BIOME = new ItemArtefact(
        "ring_earth_biome",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableDryadsRing);
    public static final ItemArtefact RING_FULL_MOON = new ItemArtefact(
        "ring_full_moon",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfTheHowlingWolf);
    public static final ItemArtefact RING_EVOKER = new ItemArtefact(
        "ring_evoker",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableEvokersRing);
    public static final ItemArtefact RING_EXTRACTION = new ItemArtefact(
        "ring_extraction",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableRingOfExtraction);
    public static final ItemArtefact RING_MANA_RETURN = new ItemArtefact(
        "ring_mana_return",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfThePerfectionist);
    public static final ItemArtefact RING_BLOCKWRANGLER = new ItemArtefact(
        "ring_blockwrangler",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableBlockwranglersRing);
    public static final ItemArtefact RING_CONJURER = new ItemArtefact(
        "ring_conjurer",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableConjurersRing);
    public static final ItemArtefact RING_DEFENDER = new ItemArtefact(
        "ring_defender",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableRingOfTheDefender);
    public static final ItemArtefact RING_PALADIN = new ItemArtefact(
        "ring_paladin",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enablePaladinsRing);
    public static final ItemArtefact RING_INTERDICTION = new ItemArtefact(
        "ring_interdiction",
        ArtefactType.RING,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableRingOfInterdiction);
    public static final ItemArtefact AMULET_ARCANE_DEFENCE = new ItemArtefact(
        "amulet_arcane_defence",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfArcaneDefense);
    public static final ItemArtefact AMULET_WARDING = new ItemArtefact(
        "amulet_warding",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableAmuletOfWarding);
    public static final ItemArtefact AMULET_WISDOM = new ItemArtefact(
        "amulet_wisdom",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfWisdom);
    public static final ItemArtefact AMULET_FIRE_PROTECTION = new ItemArtefact(
        "amulet_fire_protection",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableFlamefastAmulet);
    public static final ItemArtefact AMULET_FIRE_CLOAKING = new ItemArtefact(
        "amulet_fire_cloaking",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfCloakingFlame);
    public static final ItemArtefact AMULET_ICE_IMMUNITY = new ItemArtefact(
        "amulet_ice_immunity",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enablePermafrostAmulet);
    public static final ItemArtefact AMULET_ICE_PROTECTION = new ItemArtefact(
        "amulet_ice_protection",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableFrostboundAmulet);
    public static final ItemArtefact AMULET_FROST_WARDING = new ItemArtefact(
        "amulet_frost_warding",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfEsundor);
    public static final ItemArtefact AMULET_POTENTIAL = new ItemArtefact(
        "amulet_potential",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfPotential);
    public static final ItemArtefact AMULET_CHANNELING = new ItemArtefact(
        "amulet_channeling",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableAmuletOfChanneling);
    public static final ItemArtefact AMULET_LICH = new ItemArtefact(
        "amulet_lich",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableAmuletOfTheLich);
    public static final ItemArtefact AMULET_WITHER_IMMUNITY = new ItemArtefact(
        "amulet_wither_immunity",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableWitherPearlAmulet);
    public static final ItemArtefact AMULET_GLIDE = new ItemArtefact(
        "amulet_glide",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableWindfeatherAmulet);
    public static final ItemArtefact AMULET_BANISHING = new ItemArtefact(
        "amulet_banishing",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableEnderboundAmulet);
    public static final ItemArtefact AMULET_ANCHORING = new ItemArtefact(
        "amulet_anchoring",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfAnchoring);
    public static final ItemArtefact AMULET_RECOVERY = new ItemArtefact(
        "amulet_recovery",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableAmuletOfRecovery);
    public static final ItemArtefact AMULET_TRANSIENCE = new ItemArtefact(
        "amulet_transience",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAmuletOfTransience);
    public static final ItemArtefact AMULET_RESURRECTION = new ItemArtefact(
        "amulet_resurrection",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableAmuletOfTheImmortal);
    public static final ItemArtefact AMULET_AUTO_SHIELD = new ItemArtefact(
        "amulet_auto_shield",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableHyelethsAmulet);
    public static final ItemArtefact AMULET_ABSORPTION = new ItemArtefact(
        "amulet_absorption",
        ArtefactType.AMULET,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableAmuletOfVitality);
    public static final ItemArtefact CHARM_LIGHT = new ItemArtefact(
        "charm_light",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableEverburningLantern);
    public static final ItemArtefact CHARM_TRANSPORTATION = new ItemArtefact(
        "charm_transportation",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableAncientCompass);
    public static final ItemArtefact CHARM_EXPERIENCE_TOME = new ItemArtefact(
        "charm_experience_tome",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableTomeOfTheDiligent);
    public static final ItemArtefact CHARM_MOVE_SPEED = new ItemArtefact(
        "charm_move_speed",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableIcarusMedallion);
    public static final ItemArtefact CHARM_AUTO_SMELT = new ItemArtefact(
        "charm_auto_smelt",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableMetallurgistsMark);
    public static final ItemArtefact CHARM_LAVA_WALKING = new ItemArtefact(
        "charm_lava_walking",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableNetherIceCore);
    public static final ItemArtefact CHARM_STORM = new ItemArtefact(
        "charm_storm",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableBottledThundercloud);
    public static final ItemArtefact CHARM_MINION_HEALTH = new ItemArtefact(
        "charm_minion_health",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableObsidianZombieHead);
    public static final ItemArtefact CHARM_MINION_VARIANTS = new ItemArtefact(
        "charm_minion_variants",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableTalismanOfTransformation && cpw.mods.fml.common.Loader.isModLoaded("etfuturum"));
    public static final ItemArtefact CHARM_UNDEAD_HELMETS = new ItemArtefact(
        "charm_undead_helmets",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableCursedHelm);
    public static final ItemArtefact CHARM_HUNGER_CASTING = new ItemArtefact(
        "charm_hunger_casting",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableDemonicSeal);
    public static final ItemArtefact CHARM_FLIGHT = new ItemArtefact(
        "charm_flight",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableEmeraldBeetleWing);
    public static final ItemArtefact CHARM_GROWTH = new ItemArtefact(
        "charm_growth",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableCrystalFlowerCharm);
    public static final ItemArtefact CHARM_ABSEILING = new ItemArtefact(
        "charm_abseiling",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableEnchantedTwine);
    public static final ItemArtefact CHARM_SILK_TOUCH = new ItemArtefact(
        "charm_silk_touch",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableMoonstoneOrb);
    public static final ItemArtefact CHARM_SIXTH_SENSE = new ItemArtefact(
        "charm_sixth_sense",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableDireWolfPelt);
    public static final ItemArtefact CHARM_STOP_TIME = new ItemArtefact(
        "charm_stop_time",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enablePeculiarPocketwatch);
    public static final ItemArtefact CHARM_BLACK_HOLE = new ItemArtefact(
        "charm_black_hole",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.epic,
        () -> GameplayConfig.enableVoidOpal);
    public static final ItemArtefact CHARM_MOUNT_TELEPORTING = new ItemArtefact(
        "charm_mount_teleporting",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.rare,
        () -> GameplayConfig.enableSpectralTether);
    public static final ItemArtefact CHARM_FEEDING = new ItemArtefact(
        "charm_feeding",
        ArtefactType.CHARM,
        net.minecraft.item.EnumRarity.uncommon,
        () -> GameplayConfig.enableBottomlessProvisions);

    static {
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.STORAGE, new ItemStack(STORAGE_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.SIPHON, new ItemStack(SIPHON_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.CONDENSER, new ItemStack(CONDENSER_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.RANGE, new ItemStack(RANGE_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.DURATION, new ItemStack(DURATION_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.COOLDOWN, new ItemStack(COOLDOWN_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.BLAST, new ItemStack(BLAST_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.ATTUNEMENT, new ItemStack(ATTUNEMENT_UPGRADE));
        WandUpgradeRegistry.bindDisplayStack(BuiltInWandUpgrades.MELEE, new ItemStack(MELEE_UPGRADE));
    }

    private static boolean registered;

    public static void register() {
        if (registered) {
            throw new IllegalStateException("Uralte Zauber items are already registered");
        }
        registered = true;
        WAND_PARTS.forEach((material, part) -> GameRegistry.registerItem(part, "wand_part_" + material.id));
        GameRegistry.registerItem(NOVICE_WAND, "novice_wand");
        GameRegistry.registerItem(APPRENTICE_WAND, "apprentice_wand");
        GameRegistry.registerItem(ADVANCED_WAND, "advanced_wand");
        GameRegistry.registerItem(MASTER_WAND, "master_wand");
        registerElementalWands();
        GameRegistry.registerItem(ARCANE_TOME, "arcane_tome");
        GameRegistry.registerItem(STORAGE_UPGRADE, "storage_upgrade");
        GameRegistry.registerItem(SIPHON_UPGRADE, "siphon_upgrade");
        GameRegistry.registerItem(CONDENSER_UPGRADE, "condenser_upgrade");
        GameRegistry.registerItem(RANGE_UPGRADE, "range_upgrade");
        GameRegistry.registerItem(DURATION_UPGRADE, "duration_upgrade");
        GameRegistry.registerItem(COOLDOWN_UPGRADE, "cooldown_upgrade");
        GameRegistry.registerItem(BLAST_UPGRADE, "blast_upgrade");
        GameRegistry.registerItem(ATTUNEMENT_UPGRADE, "attunement_upgrade");
        GameRegistry.registerItem(MELEE_UPGRADE, "melee_upgrade");
        GameRegistry.registerItem(ARCANE_JOURNAL, "arcane_journal");
        GameRegistry.registerItem(SPELL_BOOK, "spell_book");
        GameRegistry.registerItem(SPELL_SCROLL, "spell_scroll");
        GameRegistry.registerItem(BLANK_SCROLL, "blank_scroll");
        GameRegistry.registerItem(IDENTIFICATION_SCROLL, "identification_scroll");
        GameRegistry.registerItem(WIZARD_SPAWN_EGG, "wizard_spawn_egg");
        GameRegistry.registerItem(EVIL_WIZARD_SPAWN_EGG, "evil_wizard_spawn_egg");
        WIZARD_SPAWN_EGG.registerDispenser();
        EVIL_WIZARD_SPAWN_EGG.registerDispenser();
        GameRegistry.registerItem(CRYSTAL_SHARD, "crystal_shard");
        GameRegistry.registerItem(MAGIC_CRYSTAL, "magic_crystal");
        GameRegistry.registerItem(GRAND_CRYSTAL, "grand_crystal");
        GameRegistry.registerItem(SPECTRAL_DUST, "spectral_dust");
        GameRegistry.registerItem(RUINED_SPELL_BOOK, "ruined_spell_book");
        GameRegistry.registerItem(MAGIC_SILK, "magic_silk");
        GameRegistry.registerItem(WIZARD_HAT, "wizard_hat");
        GameRegistry.registerItem(WIZARD_ROBE, "wizard_robe");
        GameRegistry.registerItem(WIZARD_LEGGINGS, "wizard_leggings");
        GameRegistry.registerItem(WIZARD_BOOTS, "wizard_boots");
        GameRegistry.registerItem(RESPLENDENT_THREAD, "resplendent_thread");
        GameRegistry.registerItem(CRYSTAL_SILVER_PLATING, "crystal_silver_plating");
        GameRegistry.registerItem(ETHEREAL_CRYSTALWEAVE, "ethereal_crystalweave");
        registerArmourVariants();
        GameRegistry.registerItem(FIREBOMB, "firebomb");
        GameRegistry.registerItem(POISON_BOMB, "poison_bomb");
        GameRegistry.registerItem(SPARK_BOMB, "spark_bomb");
        GameRegistry.registerItem(SPECTRAL_SWORD, "spectral_sword");
        GameRegistry.registerItem(LIGHTNING_HAMMER, "lightning_hammer");
        GameRegistry.registerItem(SPECTRAL_PICKAXE, "spectral_pickaxe");
        GameRegistry.registerItem(SPECTRAL_BOW, "spectral_bow");
        GameRegistry.registerItem(FLAMECATCHER, "flamecatcher");
        GameRegistry.registerItem(SPECTRAL_HELMET, "spectral_helmet");
        GameRegistry.registerItem(SPECTRAL_CHESTPLATE, "spectral_chestplate");
        GameRegistry.registerItem(SPECTRAL_LEGGINGS, "spectral_leggings");
        GameRegistry.registerItem(SPECTRAL_BOOTS, "spectral_boots");
        GameRegistry.registerItem(FLAMING_AXE, "flaming_axe");
        GameRegistry.registerItem(FROST_AXE, "frost_axe");
        GameRegistry.registerItem(RING_CONDENSING, "ring_condensing");
        GameRegistry.registerItem(RING_SIPHONING, "ring_siphoning");
        GameRegistry.registerItem(RING_BATTLEMAGE, "ring_battlemage");
        GameRegistry.registerItem(RING_COMBUSTION, "ring_combustion");
        GameRegistry.registerItem(RING_FIRE_MELEE, "ring_fire_melee");
        GameRegistry.registerItem(RING_FIRE_BIOME, "ring_fire_biome");
        GameRegistry.registerItem(RING_DISINTEGRATION, "ring_disintegration");
        GameRegistry.registerItem(RING_METEOR, "ring_meteor");
        GameRegistry.registerItem(RING_ICE_MELEE, "ring_ice_melee");
        GameRegistry.registerItem(RING_ICE_BIOME, "ring_ice_biome");
        GameRegistry.registerItem(RING_ARCANE_FROST, "ring_arcane_frost");
        GameRegistry.registerItem(RING_SHATTERING, "ring_shattering");
        GameRegistry.registerItem(RING_LIGHTNING_MELEE, "ring_lightning_melee");
        GameRegistry.registerItem(RING_STORM, "ring_storm");
        GameRegistry.registerItem(RING_SEEKING, "ring_seeking");
        GameRegistry.registerItem(RING_HAMMER, "ring_hammer");
        GameRegistry.registerItem(RING_STORMCLOUD, "ring_stormcloud");
        GameRegistry.registerItem(RING_SOULBINDING, "ring_soulbinding");
        GameRegistry.registerItem(RING_LEECHING, "ring_leeching");
        GameRegistry.registerItem(RING_NECROMANCY_MELEE, "ring_necromancy_melee");
        GameRegistry.registerItem(RING_MIND_CONTROL, "ring_mind_control");
        GameRegistry.registerItem(RING_POISON, "ring_poison");
        GameRegistry.registerItem(RING_EARTH_MELEE, "ring_earth_melee");
        GameRegistry.registerItem(RING_EARTH_BIOME, "ring_earth_biome");
        GameRegistry.registerItem(RING_FULL_MOON, "ring_full_moon");
        GameRegistry.registerItem(RING_EVOKER, "ring_evoker");
        GameRegistry.registerItem(RING_EXTRACTION, "ring_extraction");
        GameRegistry.registerItem(RING_MANA_RETURN, "ring_mana_return");
        GameRegistry.registerItem(RING_BLOCKWRANGLER, "ring_blockwrangler");
        GameRegistry.registerItem(RING_CONJURER, "ring_conjurer");
        GameRegistry.registerItem(RING_DEFENDER, "ring_defender");
        GameRegistry.registerItem(RING_PALADIN, "ring_paladin");
        GameRegistry.registerItem(RING_INTERDICTION, "ring_interdiction");
        GameRegistry.registerItem(AMULET_ARCANE_DEFENCE, "amulet_arcane_defence");
        GameRegistry.registerItem(AMULET_WARDING, "amulet_warding");
        GameRegistry.registerItem(AMULET_WISDOM, "amulet_wisdom");
        GameRegistry.registerItem(AMULET_FIRE_PROTECTION, "amulet_fire_protection");
        GameRegistry.registerItem(AMULET_FIRE_CLOAKING, "amulet_fire_cloaking");
        GameRegistry.registerItem(AMULET_ICE_IMMUNITY, "amulet_ice_immunity");
        GameRegistry.registerItem(AMULET_ICE_PROTECTION, "amulet_ice_protection");
        GameRegistry.registerItem(AMULET_FROST_WARDING, "amulet_frost_warding");
        GameRegistry.registerItem(AMULET_POTENTIAL, "amulet_potential");
        GameRegistry.registerItem(AMULET_CHANNELING, "amulet_channeling");
        GameRegistry.registerItem(AMULET_LICH, "amulet_lich");
        GameRegistry.registerItem(AMULET_WITHER_IMMUNITY, "amulet_wither_immunity");
        GameRegistry.registerItem(AMULET_GLIDE, "amulet_glide");
        GameRegistry.registerItem(AMULET_BANISHING, "amulet_banishing");
        GameRegistry.registerItem(AMULET_ANCHORING, "amulet_anchoring");
        GameRegistry.registerItem(AMULET_RECOVERY, "amulet_recovery");
        GameRegistry.registerItem(AMULET_TRANSIENCE, "amulet_transience");
        GameRegistry.registerItem(AMULET_RESURRECTION, "amulet_resurrection");
        GameRegistry.registerItem(AMULET_AUTO_SHIELD, "amulet_auto_shield");
        GameRegistry.registerItem(AMULET_ABSORPTION, "amulet_absorption");
        GameRegistry.registerItem(CHARM_LIGHT, "charm_light");
        GameRegistry.registerItem(CHARM_TRANSPORTATION, "charm_transportation");
        GameRegistry.registerItem(CHARM_EXPERIENCE_TOME, "charm_experience_tome");
        GameRegistry.registerItem(CHARM_MOVE_SPEED, "charm_move_speed");
        GameRegistry.registerItem(CHARM_AUTO_SMELT, "charm_auto_smelt");
        GameRegistry.registerItem(CHARM_LAVA_WALKING, "charm_lava_walking");
        GameRegistry.registerItem(CHARM_STORM, "charm_storm");
        GameRegistry.registerItem(CHARM_MINION_HEALTH, "charm_minion_health");
        // Its husks and strays are Et Futurum Requiem's; without that mod the charm doesn't exist
        if (cpw.mods.fml.common.Loader.isModLoaded("etfuturum"))
            GameRegistry.registerItem(CHARM_MINION_VARIANTS, "charm_minion_variants");
        GameRegistry.registerItem(CHARM_UNDEAD_HELMETS, "charm_undead_helmets");
        GameRegistry.registerItem(CHARM_HUNGER_CASTING, "charm_hunger_casting");
        GameRegistry.registerItem(CHARM_FLIGHT, "charm_flight");
        GameRegistry.registerItem(CHARM_GROWTH, "charm_growth");
        GameRegistry.registerItem(CHARM_ABSEILING, "charm_abseiling");
        GameRegistry.registerItem(CHARM_SILK_TOUCH, "charm_silk_touch");
        GameRegistry.registerItem(CHARM_SIXTH_SENSE, "charm_sixth_sense");
        GameRegistry.registerItem(CHARM_STOP_TIME, "charm_stop_time");
        GameRegistry.registerItem(CHARM_BLACK_HOLE, "charm_black_hole");
        GameRegistry.registerItem(CHARM_MOUNT_TELEPORTING, "charm_mount_teleporting");
        GameRegistry.registerItem(CHARM_FEEDING, "charm_feeding");
    }

    public static Item getWand(SpellTier tier) {
        return switch (tier) {
            case NOVICE -> NOVICE_WAND;
            case APPRENTICE -> APPRENTICE_WAND;
            case ADVANCED -> ADVANCED_WAND;
            case MASTER -> MASTER_WAND;
        };
    }

    public static Item getWand(SpellTier tier, SpellElement element) {
        if (element == null || element == SpellElement.MAGIC) {
            return getWand(tier);
        }
        Map<SpellElement, Item> tierWands = ELEMENTAL_WANDS.get(tier);
        return tierWands == null ? null : tierWands.get(element);
    }

    private static Map<SpellTier, Map<SpellElement, Item>> createElementalWands() {
        Map<SpellTier, Map<SpellElement, Item>> wands = new EnumMap<>(SpellTier.class);
        for (SpellTier tier : SpellTier.values()) {
            Map<SpellElement, Item> byElement = new EnumMap<>(SpellElement.class);
            for (SpellElement element : SpellElement.values()) {
                if (element != SpellElement.MAGIC) {
                    byElement.put(element, new ItemElementalWand(tier, element));
                }
            }
            wands.put(tier, byElement);
        }
        return wands;
    }

    private static void registerElementalWands() {
        for (SpellTier tier : SpellTier.values()) {
            for (SpellElement element : SpellElement.values()) {
                if (element != SpellElement.MAGIC) {
                    GameRegistry.registerItem(
                        getWand(tier, element),
                        tier.getSerializedName() + "_" + element.getSerializedName() + "_wand");
                }
            }
        }
    }

    /** Armour slots use ItemArmor's head/chest/legs/feet order (0..3). */
    public static ItemWizardArmour getWizardArmour(int slot, SpellElement element) {
        return getWizardArmour(WizardArmourClass.WIZARD, slot, element);
    }

    public static ItemWizardArmour getWizardArmour(WizardArmourClass armourClass, int slot, SpellElement element) {
        if (slot < 0 || slot >= 4) throw new IllegalArgumentException("Armour slot must be between 0 and 3");
        return ARMOUR.get(armourClass)
            .get(element == null ? SpellElement.MAGIC : element)[slot];
    }

    private static Map<WizardArmourClass, Map<SpellElement, ItemWizardArmour[]>> createArmour() {
        Map<WizardArmourClass, Map<SpellElement, ItemWizardArmour[]>> armour = new EnumMap<>(WizardArmourClass.class);
        for (WizardArmourClass armourClass : WizardArmourClass.values()) {
            Map<SpellElement, ItemWizardArmour[]> variants = new EnumMap<>(SpellElement.class);
            for (SpellElement element : SpellElement.values()) {
                if (armourClass == WizardArmourClass.WIZARD && element == SpellElement.MAGIC) {
                    variants.put(
                        element,
                        new ItemWizardArmour[] { WIZARD_HAT, WIZARD_ROBE, WIZARD_LEGGINGS, WIZARD_BOOTS });
                    continue;
                }
                ItemWizardArmour[] set = new ItemWizardArmour[4];
                for (int slot = 0; slot < set.length; slot++)
                    set[slot] = new ItemWizardArmour(armourClass, slot, armourClass.pieceName(slot), element);
                variants.put(element, set);
            }
            armour.put(armourClass, variants);
        }
        return armour;
    }

    private static void registerArmourVariants() {
        for (WizardArmourClass armourClass : WizardArmourClass.values()) {
            for (SpellElement element : SpellElement.values()) {
                if (armourClass == WizardArmourClass.WIZARD && element == SpellElement.MAGIC) continue;
                String suffix = element == SpellElement.MAGIC ? "" : "_" + element.getSerializedName();
                for (int slot = 0; slot < 4; slot++) GameRegistry.registerItem(
                    getWizardArmour(armourClass, slot, element),
                    armourClass.getId() + "_" + armourClass.pieceName(slot) + suffix);
            }
        }
    }

    private ModItems() {}
}
