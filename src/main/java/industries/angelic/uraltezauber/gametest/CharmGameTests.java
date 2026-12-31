package industries.angelic.uraltezauber.gametest;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.common.Loader;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.HungerCasting;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.entity.EntityBlackHole;
import industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion;
import industries.angelic.uraltezauber.common.entity.EntityZombieMinion;
import industries.angelic.uraltezauber.common.item.ArtefactEventHandler;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.TimeDilation;
import industries.angelic.uraltezauber.common.spell.behavior.GrowthAuraBehavior;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.mixins.early.MixinFoodStatsAccessor;

/**
 * In-world tests of the charms, run with {@code /uztest charm}. Icarus Medallion and Dire Wolf Pelt are client-only.
 */
public final class CharmGameTests {

    private CharmGameTests() {}

    @GameTest(description = "Tome, Beetle Wing and Zombie Head scale progression, flight and minion health")
    public static void modifierCharmsScaleTheirSpells(TestContext t) {
        var spells = SpellDataManager.current();
        SpellModifiers zombie = ArtefactEventHandler
            .charmModifiers(spells.require(SpellIds.SUMMON_ZOMBIE), SpellCastSource.WAND, true, true, true);
        t.checkNear(1.25, zombie.get(BuiltInSpellModifiers.MINION_HEALTH), "minion health with the Zombie Head");
        t.checkNear(1, zombie.get(BuiltInSpellModifiers.POTENCY), "potency of a summon with the Beetle Wing");
        t.checkNear(1.5, zombie.get(BuiltInSpellModifiers.PROGRESSION), "wand progression with the Tome");
        SpellModifiers glide = ArtefactEventHandler
            .charmModifiers(spells.require(SpellIds.GLIDE), SpellCastSource.WAND, true, true, false);
        t.checkNear(
            GameplayConfig.emeraldBeetleWingSpeed,
            glide.get(BuiltInSpellModifiers.POTENCY),
            "Glide's potency with the Beetle Wing");
        t.checkNear(1, glide.get(BuiltInSpellModifiers.MINION_HEALTH), "Glide's minion health");
        SpellModifiers command = ArtefactEventHandler
            .charmModifiers(spells.require(SpellIds.FLIGHT), SpellCastSource.COMMAND, false, false, true);
        t.checkNear(1, command.get(BuiltInSpellModifiers.PROGRESSION), "progression outside wand casting");
        t.sequence()
            .succeed();
    }

    @GameTest(description = "The Obsidian Zombie Head summons zombies with 25% more health")
    public static void zombieHeadStrengthensMinions(TestContext t) {
        TestPlayer wearer = t.player("Head", -6, 0)
            .list()
            .equip(ModItems.CHARM_MINION_HEALTH);
        TestPlayer plain = t.player("Plain", 6, 0)
            .list();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                cast(t, wearer, SpellIds.SUMMON_ZOMBIE);
                cast(t, plain, SpellIds.SUMMON_ZOMBIE);
                EntityZombieMinion strong = summoned(t, wearer, EntityZombieMinion.class);
                EntityZombieMinion normal = summoned(t, plain, EntityZombieMinion.class);
                t.checkNear(1.25, strong.getMaxHealth() / normal.getMaxHealth(), "health ratio");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "The Cursed Helm's caps keep summoned undead from burning in the sun")
    public static void cursedHelmCapsUndead(TestContext t) {
        TestPlayer wearer = t.player("Helm", 0, 0)
            .list()
            .equip(ModItems.CHARM_UNDEAD_HELMETS);
        long time = t.world()
            .getWorldTime();
        t.cleanup(
            () -> t.world()
                .setWorldTime(time));
        EntityLiving[] minions = new EntityLiving[2];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.world()
                    .setWorldTime(6000);
                cast(t, wearer, SpellIds.SUMMON_ZOMBIE);
                cast(t, wearer, SpellIds.SUMMON_SKELETON);
                minions[0] = summoned(t, wearer, EntityZombieMinion.class);
                minions[1] = summoned(t, wearer, EntitySkeletonMinion.class);
            })
            // Long enough for sunlight to wear a plain leather cap away
            .waitTicks(200)
            .then(() -> {
                for (EntityLiving minion : minions) {
                    String name = minion.getCommandSenderName();
                    t.check(
                        minion.isEntityAlive() && minion.worldObj.isDaytime()
                            && minion.worldObj.canBlockSeeTheSky(
                                floor(minion.posX),
                                floor(minion.posY + minion.getEyeHeight()),
                                floor(minion.posZ)),
                        name + " should be alive in the sun, alive "
                            + minion.isEntityAlive()
                            + ", day "
                            + minion.worldObj.isDaytime());
                    ItemStack head = minion.getEquipmentInSlot(4);
                    t.check(
                        head != null && head.getItem() == Items.leather_helmet && head.getItemDamage() == 0,
                        name + " should still wear an unworn leather cap, got " + head);
                    t.check(!minion.isBurning(), name + " shouldn't burn");
                }
            })
            .succeed();
    }

    @GameTest(description = "The Talisman of Transformation summons husks and strays")
    public static void talismanTransformsMinions(TestContext t) {
        if (!Loader.isModLoaded("etfuturum")) {
            // The charm needs Et Futurum Requiem, which headless game tests leave out
            t.sequence()
                .succeed();
            return;
        }
        TestPlayer wearer = t.player("Talisman", 0, 0)
            .list()
            .equip(ModItems.CHARM_MINION_VARIANTS);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                cast(t, wearer, SpellIds.SUMMON_ZOMBIE);
                cast(t, wearer, SpellIds.SUMMON_SKELETON);
                t.check(
                    summoned(t, wearer, EntityZombieMinion.class).getMinionVariant() == EntityZombieMinion.Variant.HUSK,
                    "the zombie should be a husk");
                t.check(
                    summoned(t, wearer, EntitySkeletonMinion.class).getMinionVariant()
                        == EntitySkeletonMinion.Variant.STRAY,
                    "the skeleton should be a stray");
            })
            .succeed();
    }

    @GameTest(description = "The Bottled Thundercloud makes Invoke Weather's rain a thunderstorm")
    public static void thundercloudBringsStorms(TestContext t) {
        TestPlayer wearer = t.player("Cloud", 0, 0)
            .list()
            .equip(ModItems.CHARM_STORM);
        var info = t.world()
            .getWorldInfo();
        t.cleanup(() -> {
            info.setRaining(false);
            info.setThundering(false);
        });
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                info.setRaining(false);
                info.setThundering(false);
                cast(t, wearer, SpellIds.INVOKE_WEATHER);
                t.check(info.isRaining() && info.isThundering(), "the rain should come as a thunderstorm");
            })
            .succeed();
    }

    @GameTest(description = "The Crystal Flower Charm's full growth takes a crop all the way to ripe")
    public static void crystalFlowerRipensCrops(TestContext t) {
        t.setBlock(0, -1, 2, Blocks.farmland);
        t.setBlock(0, 0, 2, Blocks.wheat);
        int x = floor(t.x(0)), y = floor(t.y(0)), z = floor(t.z(2));
        t.sequence()
            .waitTicks(1)
            .then(() -> {
                GrowthAuraBehavior.growFully(t.world(), x, y, z);
                t.check(
                    t.world()
                        .getBlockMetadata(x, y, z) == 7,
                    "the wheat should be ripe");
            })
            .succeed();
    }

    @GameTest(description = "With the Moonstone Orb, Mine drops stone itself rather than cobblestone")
    public static void moonstoneOrbMinesWithSilkTouch(TestContext t) {
        TestPlayer wearer = t.player("Orb", -4, 0)
            .list()
            .equip(ModItems.CHARM_SILK_TOUCH);
        TestPlayer plain = t.player("Plain", 4, 0)
            .list();
        t.setBlock(-4, 0, 3, Blocks.stone);
        t.setBlock(4, 0, 3, Blocks.stone);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                wearer.lookAt(t.x(-4), t.y(.5), t.z(3) - .5);
                plain.lookAt(t.x(4), t.y(.5), t.z(3) - .5);
                cast(t, wearer, SpellIds.MINE);
                cast(t, plain, SpellIds.MINE);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(drops(t, -4, 3, Item.getItemFromBlock(Blocks.stone)), "the orb's stone should drop as stone");
                t.check(
                    drops(t, 4, 3, Item.getItemFromBlock(Blocks.cobblestone)),
                    "plain Mine should drop cobblestone");
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "The Nether Ice Core's Frost Step hardens lava, which melts back later")
    public static void netherIceCoreCrustsLava(TestContext t) {
        t.fill(-3, -1, -3, 3, -1, 3, Blocks.stone);
        t.fill(-3, -2, -3, 3, -2, 3, Blocks.stone);
        t.setBlock(1, -1, 0, Blocks.lava);
        int x = floor(t.x(1)), y = floor(t.y(-1)), z = floor(t.z(0));
        TestPlayer wearer = t.player("Core", 0, 0)
            .list()
            .equip(ModItems.CHARM_LAVA_WALKING);
        t.sequence()
            .waitTicks(2)
            .then(
                () -> wearer.entity()
                    .addPotionEffect(new net.minecraft.potion.PotionEffect(ModPotions.frostStep.id, 100, 0)))
            .waitUntil(
                "the lava hardens",
                () -> t.world()
                    .getBlock(x, y, z) == ModBlocks.OBSIDIAN_CRUST,
                10)
            .then(() -> {
                wearer.entity()
                    .removePotionEffect(ModPotions.frostStep.id);
                t.world()
                    .getWorldInfo()
                    .incrementTotalWorldTime(
                        t.world()
                            .getTotalWorldTime() + 200);
            })
            .waitUntil(
                "the crust melts back into lava",
                () -> t.world()
                    .getBlock(x, y, z) == Blocks.lava,
                10)
            .succeed();
    }

    @GameTest(timeout = 300, description = "A Void Opal's black hole swallows blocks throughout its reach, near or far")
    public static void voidOpalSwallowsBlocks(TestContext t) {
        // The owner stands well away: eating must not depend on where they are
        TestPlayer owner = t.player("Opal", -18, 0)
            .list();
        // A slab across the hole's whole reach below it: radius 3, so it pulls from 6 blocks
        t.fill(-5, 0, -5, 5, 0, 5, Blocks.stone);
        // Things that aren't plain opaque cubes go too, but a door the config lists stays whole
        String[] spared = GameplayConfig.voidOpalBlockBlacklist;
        GameplayConfig.voidOpalBlockBlacklist = new String[] { "wooden_door" };
        t.cleanup(() -> GameplayConfig.voidOpalBlockBlacklist = spared);
        t.setBlock(1, 1, 0, Blocks.ice);
        t.setBlock(-1, 1, 0, Blocks.torch);
        t.setBlock(0, 0, 1, Blocks.dirt);
        t.setBlock(0, 1, 1, Blocks.red_flower);
        int doorX = floor(t.x(0)), doorY = floor(t.y(1)), doorZ = floor(t.z(-1));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                net.minecraft.item.ItemDoor.placeDoorBlock(t.world(), doorX, doorY, doorZ, 0, Blocks.wooden_door);
                EntityBlackHole hole = new EntityBlackHole(t.world());
                hole.initialize(OwnerIdentity.of(owner.entity()), t.x(0), t.y(3), t.z(0), 260, 3, 0, 0);
                hole.devourBlocks();
                t.world()
                    .spawnEntityInWorld(hole);
                t.track(hole);
            })
            .waitTicks(250)
            .then(() -> {
                int near = 0, far = 0, nearLeft = 0, farLeft = 0;
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
                    double distance = Math.sqrt(dx * dx + 9 + dz * dz);
                    if (distance > 6) continue;
                    boolean left = t.world()
                        .getBlock(floor(t.x(dx)), floor(t.y(0)), floor(t.z(dz))) == Blocks.stone;
                    if (distance <= 4.5) {
                        near++;
                        if (left) nearLeft++;
                    } else {
                        far++;
                        if (left) farLeft++;
                    }
                }
                t.check(nearLeft * 4 < near, "most blocks near the core should be gone, " + nearLeft + " of " + near);
                t.check(farLeft * 2 < far, "most blocks at the edge of its reach too, " + farLeft + " of " + far);
                var world = t.world();
                t.check(
                    world.getBlock(floor(t.x(1)), floor(t.y(1)), floor(t.z(0))) != Blocks.ice,
                    "ice should be eaten");
                t.check(
                    world.getBlock(floor(t.x(-1)), floor(t.y(1)), floor(t.z(0))) != Blocks.torch,
                    "the torch should be eaten");
                t.check(
                    world.getBlock(floor(t.x(0)), floor(t.y(1)), floor(t.z(1))) != Blocks.red_flower,
                    "the flower should be eaten");
                t.check(
                    world.getBlock(doorX, doorY, doorZ) == Blocks.wooden_door
                        && world.getBlock(doorX, doorY + 1, doorZ) == Blocks.wooden_door,
                    "the door should stay whole");
                t.check(
                    world
                        .getEntitiesWithinAABB(
                            EntityItem.class,
                            AxisAlignedBB.getBoundingBox(t.x(-8), t.y(-1), t.z(-8), t.x(8), t.y(10), t.z(8)))
                        .isEmpty(),
                    "nothing should drop");
            })
            .succeed();
    }

    @GameTest(description = "The Spectral Tether brings a mount along on Blink; without it the rider is left behind")
    public static void spectralTetherKeepsTheMount(TestContext t) {
        TestPlayer wearer = t.player("Tether", -4, -6)
            .list()
            .equip(ModItems.CHARM_MOUNT_TELEPORTING);
        TestPlayer plain = t.player("Plain", 4, -6)
            .list();
        // Headless tests run without animals, so the mounts are boats
        EntityBoat[] mounts = { t.spawn(EntityBoat::new, -4, -6), t.spawn(EntityBoat::new, 4, -6) };
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                wearer.entity()
                    .mountEntity(mounts[0]);
                plain.entity()
                    .mountEntity(mounts[1]);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(
                    wearer.entity().ridingEntity == mounts[0] && plain.entity().ridingEntity == mounts[1],
                    "both players should ride before the cast");
                wearer.lookAt(t.x(-4), t.y(0), t.z(4));
                plain.lookAt(t.x(4), t.y(0), t.z(4));
                cast(t, wearer, SpellIds.BLINK);
                cast(t, plain, SpellIds.BLINK);
                t.check(
                    wearer.entity().ridingEntity == mounts[0],
                    "the tethered rider should still ride the boat; rider at " + wearer.entity().posZ
                        + ", boat at "
                        + mounts[0].posZ
                        + ", riding "
                        + wearer.entity().ridingEntity);
                t.check(mounts[0].posZ > t.z(0), "the tethered boat should come along");
                t.check(plain.entity().ridingEntity == null, "an untethered rider should leave the mount behind");
                t.check(mounts[1].posZ < t.z(-4), "the untethered boat should stay");
            })
            .succeed();
    }

    @GameTest(description = "The Demonic Seal pays for a single cast when the reserve runs short")
    public static void demonicSealCastsWithHunger(TestContext t) {
        TestPlayer wearer = t.player("Seal", -3, 0)
            .list()
            .equip(ModItems.CHARM_HUNGER_CASTING);
        TestPlayer plain = t.player("Plain", 3, 0)
            .list();
        ResourceLocation spell = SpellIds.MAGIC_MISSILE;
        ItemStack sealWand = emptyWand(spell), plainWand = emptyWand(spell);
        wearer.hold(0, sealWand);
        plain.hold(0, plainWand);
        double cost = ChanneledSpells.get(spell)
            .cost(0);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                for (TestPlayer player : new TestPlayer[] { wearer, plain }) {
                    PlayerSpellData.getOrCreate(player.entity())
                        .discover(spell);
                    MagicStats stats = MagicStats.getOrCreate(player.entity());
                    stats.setOutflux(30);
                    stats.setReserve(1);
                    food(player, 20);
                }
                SpellCastResult sealed = SpellCasting.beginHeldWandCast(wearer.entity(), sealWand);
                t.check(sealed.isSuccess(), "the seal should let the spell begin, got " + sealed);
                SpellCastResult unsealed = SpellCasting.beginHeldWandCast(plain.entity(), plainWand);
                t.check(
                    unsealed == SpellCastResult.INSUFFICIENT_RESERVE,
                    "without the seal it needs mana, got " + unsealed);
                t.checkNear(
                    1,
                    MagicStats.getOrCreate(wearer.entity())
                        .getReserve(),
                    "the seal paid the whole cost");
                t.check(
                    HungerCasting.budget(wearer.entity(), ChanneledSpells.get(SpellIds.FLIGHT)) == 0,
                    "held magic still needs mana");
                t.check(
                    HungerCasting.budget(wearer.entity(), ChanneledSpells.get(SpellIds.FONT_OF_VITALITY)) == 0,
                    "sustained magic still needs mana");
                t.check(
                    wearer.entity()
                        .getFoodStats()
                        .getFoodLevel() == 20 - HungerCasting.foodCost(cost),
                    "the seal should take " + HungerCasting.foodCost(cost)
                        + " food, left "
                        + wearer.entity()
                            .getFoodStats()
                            .getFoodLevel());
                t.check(
                    plain.entity()
                        .getFoodStats()
                        .getFoodLevel() == 20,
                    "without the seal no food should be taken");
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "Bottomless Provisions casts Replenish Hunger from a hotbar wand")
    public static void bottomlessProvisionsFeeds(TestContext t) {
        TestPlayer wearer = t.player("Provisions", -3, 0)
            .list()
            .equip(ModItems.CHARM_FEEDING)
            .carry(1, AmuletGameTests.wand(ModItems.APPRENTICE_WAND, SpellIds.REPLENISH_HUNGER));
        TestPlayer plain = t.player("Plain", 3, 0)
            .list()
            .carry(1, AmuletGameTests.wand(ModItems.APPRENTICE_WAND, SpellIds.REPLENISH_HUNGER));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                food(wearer, 10);
                food(plain, 10);
            })
            .waitUntil(
                "the wearer is fed",
                () -> wearer.entity()
                    .getFoodStats()
                    .getFoodLevel() > 10,
                110)
            .then(
                () -> t.check(
                    plain.entity()
                        .getFoodStats()
                        .getFoodLevel() <= 10,
                    "without the charm nobody should be fed"))
            .succeed();
    }

    @GameTest(timeout = 100, description = "The Metallurgist's Mark smelts a full batch once enough ore is carried")
    public static void metallurgistsMarkSmelts(TestContext t) {
        TestPlayer wearer = t.player("Mark", 0, 0)
            .list()
            .equip(ModItems.CHARM_AUTO_SMELT)
            .carry(1, AmuletGameTests.wand(ModItems.APPRENTICE_WAND, SpellIds.POCKET_FURNACE))
            .carry(9, new ItemStack(Blocks.iron_ore, 4));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Picking up the fifth ore completes a batch
                EntityItem ore = new EntityItem(
                    t.world(),
                    wearer.entity().posX,
                    wearer.entity().posY,
                    wearer.entity().posZ,
                    new ItemStack(Blocks.iron_ore));
                t.world()
                    .spawnEntityInWorld(ore);
            })
            .waitUntil("the batch is smelted", () -> count(wearer, Items.iron_ingot) == 5, 60)
            .then(
                () -> t
                    .check(count(wearer, Item.getItemFromBlock(Blocks.iron_ore)) == 0, "all the ore should be smelted"))
            .succeed();
    }

    @GameTest(description = "With the Peculiar Pocketwatch, Slow Time stops time; without it, time only slows")
    public static void pocketwatchStopsTime(TestContext t) {
        // Headless tests run without animals, so the subjects are minecarts
        TestPlayer wearer = t.player("Watch", 0, 0)
            .list()
            .equip(ModItems.CHARM_STOP_TIME);
        EntityMinecartEmpty cart = t.spawn(EntityMinecartEmpty::new, 3, 0);
        TestPlayer plain = t.player("Plain", 0, 24)
            .list();
        EntityMinecartEmpty slowed = t.spawn(EntityMinecartEmpty::new, 3, 24);
        double[] at = new double[3];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                cast(t, wearer, SpellIds.SLOW_TIME);
                cast(t, plain, SpellIds.SLOW_TIME);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(TimeDilation.interval(cart) == TimeDilation.FROZEN, "time should stand still for the cart");
                t.check(
                    TimeDilation.interval(slowed) > 1 && TimeDilation.interval(slowed) < TimeDilation.FROZEN,
                    "plain Slow Time should only slow time, interval " + TimeDilation.interval(slowed));
                cart.motionX = 0.5;
                at[0] = cart.posX;
                at[1] = cart.posY;
                at[2] = cart.posZ;
            })
            .waitTicks(20)
            .then(
                () -> t.check(
                    cart.posX == at[0] && cart.posY == at[1] && cart.posZ == at[2],
                    "the cart shouldn't move at all"))
            .succeed();
    }

    private static void cast(TestContext t, TestPlayer player, ResourceLocation spell) {
        SpellCastResult result = SpellCasting.castCommand(player.entity(), spell);
        t.check(result.isSuccess(), spell + " should succeed, got " + result);
    }

    /** The minion of a type that a player summoned most recently. */
    private static <E extends EntityLiving> E summoned(TestContext t, TestPlayer player, Class<E> type) {
        UUID owner = player.entity()
            .getUniqueID();
        E found = null;
        for (Object value : t.world().loadedEntityList) {
            if (!type.isInstance(value)) continue;
            E minion = type.cast(value);
            UUID minionOwner = minion instanceof EntityZombieMinion zombie ? zombie.getSpellOwnerId()
                : ((EntitySkeletonMinion) minion).getSpellOwnerId();
            if (owner.equals(minionOwner) && (found == null || minion.getEntityId() > found.getEntityId()))
                found = minion;
        }
        if (found == null) t.fail(
            "no " + type.getSimpleName()
                + " was summoned for "
                + player.entity()
                    .getCommandSenderName());
        t.track(found);
        return found;
    }

    private static boolean drops(TestContext t, int dx, int dz, Item item) {
        double x = t.x(dx), z = t.z(dz);
        List<?> items = t.world()
            .getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(x - 2, t.y(-1), z - 2, x + 2, t.y(3), z + 2));
        for (Object value : items) if (((EntityItem) value).getEntityItem()
            .getItem() == item) return true;
        return false;
    }

    /** A wand that can hold the spell, with it selected and no mana at all. */
    private static ItemStack emptyWand(ResourceLocation spell) {
        industries.angelic.uraltezauber.api.spell.SpellTier tier = SpellDataManager.current()
            .require(spell)
            .getTier();
        ItemStack stack = new ItemStack(switch (tier) {
            case MASTER -> ModItems.MASTER_WAND;
            case ADVANCED -> ModItems.ADVANCED_WAND;
            default -> ModItems.APPRENTICE_WAND;
        });
        WandItem wand = (WandItem) stack.getItem();
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 0, spell);
        wand.setMana(stack, 0);
        return stack;
    }

    private static void food(TestPlayer player, int level) {
        ((MixinFoodStatsAccessor) player.entity()
            .getFoodStats()).uraltezauber$setFoodLevel(level);
    }

    private static int count(TestPlayer player, Item item) {
        int count = 0;
        for (ItemStack stack : player.entity().inventory.mainInventory)
            if (stack != null && stack.getItem() == item) count += stack.stackSize;
        return count;
    }

    private static int floor(double value) {
        return MathHelper.floor_double(value);
    }
}
