package industries.angelic.uraltezauber.gametest;

import java.util.List;

import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.entity.EntityForcefield;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.FireballChannel;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicDraw;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.magic.MagicEnvironment;
import industries.angelic.uraltezauber.common.magic.MagicGrowth;
import industries.angelic.uraltezauber.common.magic.MagicKnob;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.magic.TelekinesisChannel;
import industries.angelic.uraltezauber.common.magic.WandShapes;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/** In-world tests of the channelled magic prototype, run with {@code /uztest magic}. */
public final class MagicGameTests {

    private MagicGameTests() {}

    @GameTest(description = "An untuned wand taps Fireball's weakest form, paid from the caster's reserve")
    public static void tapCastsFromTheReserve(TestContext t) {
        TestPlayer mage = apprentice(t, "Tap", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // The weakest Fireball: 5 damage for 16 mana
                int notch = WandShapes.of(
                    mage.entity()
                        .getHeldItem(),
                    SpellIds.FIREBALL);
                t.check(notch == 0, "an untuned wand is at its weakest form, at notch " + notch);
                MagicDraw.Result expected = stats.preview(fireball, notch, SpellElement.FIRE);
                t.checkNear(16, expected.need(), "the weakest form's cost");
                t.check(expected.load() <= 1, "it does not overdraw");
                tap(t, mage);
                t.checkNear(100 - expected.covered(), stats.getReserve(), "reserve after a tap");
                t.checkNear(100 - expected.staminaDrain(), stats.getStamina(), "stamina after a tap");
                t.check(mana(mage) == 0, "the wand's mana should be untouched");
            })
            .succeed();
    }

    @GameTest(description = "A new player taps Magic Missile from their reserve, within their outflux of 10")
    public static void aNewPlayerTapsMagicMissile(TestContext t) {
        TestPlayer mage = mage(t, "Missile", 0, 0, SpellIds.MAGIC_MISSILE, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // The weakest missile: 3 damage for 8 mana
                t.check(
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.MAGIC_MISSILE) == 0,
                    "an untuned wand is at its weakest form");
                tap(t, mage);
                t.checkNear(100 - 8, stats.getReserve(), "reserve after a tap");
                t.checkNear(100 - 20 * 8 / 10.0, stats.getStamina(), "stamina after a tap");
                t.check(
                    !t.world()
                        .getEntitiesWithinAABB(
                            industries.angelic.uraltezauber.common.entity.EntityMagicMissile.class,
                            mage.entity().boundingBox.expand(4, 2, 4))
                        .isEmpty(),
                    "a missile should fly");
                t.check(mana(mage) == 0, "the wand's mana should be untouched");
            })
            .succeed();
    }

    @GameTest(description = "A new player taps Dart from their reserve; Thunderbolt waits for an outflux of 12")
    public static void aNewPlayerTapsDartButNotYetThunderbolt(TestContext t) {
        TestPlayer mage = mage(t, "Novice", 0, 0, SpellIds.DART, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                t.checkNear(100 - 8, stats.getReserve(), "a Dart draws 8 mana");
                ItemStack stack = mage.entity()
                    .getHeldItem();
                WandItem wand = (WandItem) stack.getItem();
                WandData.setSpell(
                    stack,
                    wand.getManaCapacity(stack),
                    wand.getSpellSlotCount(stack),
                    0,
                    SpellIds.THUNDERBOLT);
                PlayerSpellData.getOrCreate(mage.entity())
                    .discover(SpellIds.THUNDERBOLT);
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.THUNDERBOLT,
                    0,
                    ChanneledCasting.Action.TAP);
                t.check(
                    result == SpellCastResult.INSUFFICIENT_OUTFLUX,
                    "12 a tick is past an outflux of 10, got " + result);
                stats.setOutflux(12);
                t.check(
                    ChanneledCasting
                        .request(
                            mage.entity(),
                            CastingHand.MAIN_HAND,
                            SpellIds.THUNDERBOLT,
                            0,
                            ChanneledCasting.Action.TAP)
                        .isSuccess(),
                    "at 12 it is cast");
                t.checkNear(100 - 8 - 12, stats.getReserve(), "a Thunderbolt draws 12");
            })
            .succeed();
    }

    @GameTest(description = "Backfires turn each spell on its caster: a shock, Frost, Weakness")
    public static void backfiresTurnOnTheCaster(TestContext t) {
        TestPlayer mage = mage(t, "Backfire", 0, 0, SpellIds.FREEZE);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ChanneledSpells.get(SpellIds.THUNDERBOLT)
                    .backfire(mage.entity(), 0);
                t.check(mage.health() < 20, "a Thunderbolt's backfire shocks its caster, health " + mage.health());
                ChanneledSpells.get(SpellIds.FREEZE)
                    .backfire(mage.entity(), 0);
                net.minecraft.potion.PotionEffect frost = mage.entity()
                    .getActivePotionEffect(industries.angelic.uraltezauber.common.effect.ModPotions.frost);
                t.check(
                    frost != null && frost.getDuration() == 200,
                    "a Freeze's backfire frosts its caster for its 10 seconds");
                ChanneledSpells.get(SpellIds.DART)
                    .backfire(mage.entity(), 0);
                t.check(
                    mage.entity()
                        .isPotionActive(net.minecraft.potion.Potion.weakness),
                    "a Dart's backfire weakens its caster");
            })
            .succeed();
    }

    @GameTest(description = "Effect IDs 128-255 survive vanilla's signed-byte packets; IDs past 255 stay whole")
    public static void effectIdsKeepTheirFullRange(TestContext t) {
        t.check(
            new net.minecraft.potion.PotionEffect((byte) 180, 20, 0).getPotionID() == 180,
            "an ID a packet decoded as a negative byte is read back unsigned");
        // EndlessIDs allows IDs up to 65535
        t.check(
            new net.minecraft.potion.PotionEffect(1180, 20, 0).getPotionID() == 1180,
            "an ID past 255 is left whole");
        t.sequence()
            .succeed();
    }

    @GameTest(timeout = 200, description = "A frozen mob keeps still and unhurt under blows, then thaws after its hits")
    public static void frozenMobsShrugOffBlowsUntilTheyThaw(TestContext t) {
        TestPlayer striker = t.player("Striker", -2, 0);
        striker.hold(0, new ItemStack(net.minecraft.init.Items.iron_sword));
        net.minecraft.entity.monster.EntityZombie zombie = t
            .spawn(net.minecraft.entity.monster.EntityZombie::new, 0, 0);
        int hits = Math.max(1, industries.angelic.uraltezauber.config.GameplayConfig.iceStatueThawHits);
        double[] held = new double[4];
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                t.check(FrozenEntityState.freeze(zombie, 400), "the zombie freezes");
                held[0] = zombie.posX;
                held[1] = zombie.posY;
                held[2] = zombie.posZ;
                held[3] = zombie.getHealth();
            })
            // A frozen mob is locked in place every tick
            .waitTicks(10)
            .then(() -> { for (int hit = 1; hit < hits; hit++) striker.attack(zombie); })
            .waitTicks(5)
            .then(() -> {
                t.check(FrozenEntityState.isFrozen(zombie), "still frozen before the last blow");
                t.checkNear(held[3], zombie.getHealth(), "health while frozen");
                t.check(zombie.getDistance(held[0], held[1], held[2]) < 0.01, "blows don't move a frozen mob");
                striker.attack(zombie);
                t.check(!FrozenEntityState.isFrozen(zombie), "the last blow shatters the ice");
                t.checkNear(held[3], zombie.getHealth(), "health after the shattering blow");
            })
            .succeed();
    }

    @GameTest(
        description = "Disarming costs half a mana per point of health, times Raum affinity, less for the worn down")
    public static void disarmingReadsHealthAffinityAndResolve(TestContext t) {
        TestPlayer target = mage(t, "Held", 3, 0, SpellIds.MAGIC_MISSILE);
        MagicStats stats = MagicStats.getOrCreate(target.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(-3), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // A daylight test world burns a zombie a little before it is weighed
                zombie.extinguish();
                zombie.setHealth(20);
                t.checkNear(10, TelekinesisChannel.disarmCost(zombie), "a zombie at 20 health");
                zombie.setHealth(10);
                t.checkNear(5, TelekinesisChannel.disarmCost(zombie), "a wounded one");
                t.checkNear(10, TelekinesisChannel.disarmCost(target.entity()), "a fresh new mage");
                stats.setAffinity(MagicElement.RAUM, 2);
                t.checkNear(20, TelekinesisChannel.disarmCost(target.entity()), "a mage of Raum 2");
                stats.setStamina(0);
                stats.setComposure(0);
                t.checkNear(5, TelekinesisChannel.disarmCost(target.entity()), "the same, exhausted and broken");
            })
            .succeed();
    }

    @GameTest(description = "A channelled disarm pays what it needs, and a caster who cannot push it disarms nothing")
    public static void aDisarmPaysWhatItNeeds(TestContext t) {
        TestPlayer mage = mage(t, "Grip", 0, 0, SpellIds.TELEKINESIS, ModItems.NOVICE_WAND);
        TestPlayer strong = mage(t, "Firm", 3, 0, SpellIds.MAGIC_MISSILE);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(-3), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Whole, though the sun may have set it alight
                zombie.extinguish();
                zombie.setHealth(zombie.getMaxHealth());
                // The cast paid its 8; a zombie needs 10, within a new player's outflux of 10
                boolean disarms = TelekinesisChannel
                    .casting(mage.entity(), SpellElement.SORCERY, 8, () -> TelekinesisChannel.payToDisarm(zombie));
                t.check(disarms, "the zombie can be disarmed");
                t.checkNear(100 - 2, stats.getReserve(), "the disarm draws the 2 more it needs");
                // A mage of Raum 2 needs 20, past an outflux of 10
                MagicStats.getOrCreate(strong.entity())
                    .setAffinity(MagicElement.RAUM, 2);
                boolean beyond = TelekinesisChannel.casting(
                    mage.entity(),
                    SpellElement.SORCERY,
                    8,
                    () -> TelekinesisChannel.payToDisarm(strong.entity()));
                t.check(!beyond, "a stronger mage holds on");
                t.checkNear(100 - 2, stats.getReserve(), "and nothing more is drawn");
                t.check(TelekinesisChannel.payToDisarm(zombie), "outside a channelled cast, disarming is as it was");
            })
            .succeed();
    }

    @GameTest(description = "A spell forms only once the mage's outflux reaches its weakest shape")
    public static void aSpellFormsOnceOutfluxReachesItsWeakestShape(TestContext t) {
        TestPlayer mage = mage(t, "Novice", 0, 0, SpellIds.THUNDERBOLT, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .then(() -> {
                stats.setOutflux(10);
                t.check(
                    !ChanneledSpells.canForm(mage.entity(), SpellIds.THUNDERBOLT),
                    "Thunderbolt's weakest shape, 12 mana, is past an outflux of 10");
                t.check(ChanneledSpells.canForm(mage.entity(), SpellIds.MAGIC_MISSILE), "Light Bolt's 8 is within it");
                t.check(
                    ChanneledSpells.canForm(mage.entity(), SpellIds.CONJURE_ARMOUR),
                    "a spell of wand mana always can");
                stats.setOutflux(12);
                t.check(ChanneledSpells.canForm(mage.entity(), SpellIds.THUNDERBOLT), "an outflux of 12 forms it");
            })
            .succeed();
    }

    @GameTest(description = "The preview finds who a Telekinesis would disarm: someone in reach, holding something")
    public static void telekinesisFindsWhoItWouldDisarm(TestContext t) {
        TestPlayer mage = mage(t, "Aim", 0, 0, SpellIds.TELEKINESIS, ModItems.NOVICE_WAND);
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(4), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                mage.lookAt(zombie);
                t.check(
                    TelekinesisChannel.aimedTarget(mage.entity(), 0) == null,
                    "an empty-handed zombie has nothing to lose");
                zombie.setCurrentItemOrArmor(0, new ItemStack(net.minecraft.init.Items.iron_sword));
                t.check(
                    TelekinesisChannel.aimedTarget(mage.entity(), 0) == zombie,
                    "a zombie with a sword, 4 blocks off, is in the shortest reach of 8");
                zombie.setPosition(t.x(12), t.y(0), t.z(0));
                mage.lookAt(zombie);
                t.check(
                    TelekinesisChannel.aimedTarget(mage.entity(), 0) == null,
                    "at 12 blocks it is beyond the shortest reach");
                t.check(
                    TelekinesisChannel.aimedTarget(mage.entity(), 4) == zombie,
                    "and within the reach of 17 four notches up");
            })
            .succeed();
    }

    @GameTest(description = "A practice target with Raum 2 holds on against a new player, and turns on them")
    public static void aPracticeTargetResistsAndReacts(TestContext t) {
        TestPlayer mage = mage(t, "Practice", 0, 0, SpellIds.TELEKINESIS, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityPigZombie[] spawned = new net.minecraft.entity.monster.EntityPigZombie[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Facing east, so the target stands four blocks along
                mage.face(-90, 0);
                new CommandMagic().processCommand(mage.entity(), new String[] { "target", "2" });
                List<net.minecraft.entity.monster.EntityPigZombie> found = t.world()
                    .getEntitiesWithinAABB(
                        net.minecraft.entity.monster.EntityPigZombie.class,
                        mage.entity().boundingBox.expand(6, 3, 6));
                t.check(found.size() == 1, "one target should stand there, found " + found.size());
                spawned[0] = found.get(0);
                t.cleanup(spawned[0]::setDead);
                t.checkNear(
                    2,
                    industries.angelic.uraltezauber.common.magic.MobMagic.affinity(spawned[0], MagicElement.RAUM),
                    "its Raum affinity");
                t.checkNear(20, TelekinesisChannel.disarmCost(spawned[0]), "20 health at Raum 2 costs 20 to disarm");
                mage.lookAt(spawned[0]);
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.TELEKINESIS,
                    0,
                    ChanneledCasting.Action.TAP);
                t.check(result.isSuccess(), "the cast itself goes off, got " + result);
                t.check(spawned[0].getHeldItem() != null, "the target keeps its sword");
                t.checkNear(100 - 8, stats.getReserve(), "only the reach's 8 is drawn");
                int anger = cpw.mods.fml.relauncher.ReflectionHelper.getPrivateValue(
                    net.minecraft.entity.monster.EntityPigZombie.class,
                    spawned[0],
                    "angerLevel",
                    "field_70837_d");
                t.check(anger > 0, "and it is angry");
            })
            .succeed();
    }

    @GameTest(description = "A new player heals from their reserve: 4 health for 8 mana at the weakest form")
    public static void aNewPlayerHeals(TestContext t) {
        TestPlayer mage = mage(t, "Healer", 0, 0, SpellIds.HEAL, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                mage.health(10);
                tap(t, mage);
                t.checkNear(100 - 8, stats.getReserve(), "a Heal draws 8 mana");
                t.checkNear(14, mage.health(), "and heals 4");
            })
            .succeed();
    }

    @GameTest(description = "Every status the spell data names, to grow or to backfire with, is a real potion")
    public static void spellDataNamesRealStatuses(TestContext t) {
        t.sequence()
            .then(() -> {
                List<String> unknown = ChanneledSpells.unknownStatuses();
                t.check(unknown.isEmpty(), "unknown statuses: " + unknown);
            })
            .succeed();
    }

    @GameTest(description = "Agility from its data: Speed I for 30 seconds at its weakest, Speed II a doubling on")
    public static void agilityRisesALevelWithEachDoubling(TestContext t) {
        TestPlayer mage = apprentice(t, "Agile", SpellIds.AGILITY, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile agility = ChanneledSpells.get(SpellIds.AGILITY);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                launch(t, mage, SpellIds.AGILITY, 0);
                t.checkNear(1000 - 30, stats.getReserve(), "the weakest Agility takes 30");
                net.minecraft.potion.PotionEffect speed = mage.entity()
                    .getActivePotionEffect(net.minecraft.potion.Potion.moveSpeed),
                    jump = mage.entity()
                        .getActivePotionEffect(net.minecraft.potion.Potion.jump);
                t.check(speed != null && speed.getAmplifier() == 0, "Speed I at the weakest, got " + speed);
                t.check(speed != null && speed.getDuration() == 600, "for 30 seconds, got " + speed);
                t.check(jump != null && jump.getAmplifier() == 1, "Jump Boost stays II, got " + jump);
                mage.entity()
                    .clearActivePotions();
                launch(t, mage, SpellIds.AGILITY, 4);
                speed = mage.entity()
                    .getActivePotionEffect(net.minecraft.potion.Potion.moveSpeed);
                t.check(speed != null && speed.getAmplifier() == 1, "Speed II four notches up, got " + speed);
                t.check(
                    speed != null && speed.getDuration() == (int) Math.floor(agility.value(0, 4) * 20 + 1.0E-6),
                    "lasting as its dial says, got " + speed);
            })
            .succeed();
    }

    @GameTest(description = "Cure Effects lifts one effect at its weakest, the harmful first, and more with more mana")
    public static void cureEffectsLiftsMoreWithMoreMana(TestContext t) {
        TestPlayer mage = apprentice(t, "Cured", SpellIds.CURE_EFFECTS, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                net.minecraft.entity.player.EntityPlayerMP player = mage.entity();
                player.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.moveSpeed.id, 600, 3));
                player.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.weakness.id, 600, 0));
                player.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.poison.id, 600, 1));
                player.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.digSlowdown.id, 300, 1));
                launch(t, mage, SpellIds.CURE_EFFECTS, 0);
                t.check(
                    !player.isPotionActive(net.minecraft.potion.Potion.poison),
                    "the strongest, longest harmful effect goes first: Poison II");
                t.check(
                    player.isPotionActive(net.minecraft.potion.Potion.digSlowdown)
                        && player.isPotionActive(net.minecraft.potion.Potion.weakness),
                    "and only it");
                launch(t, mage, SpellIds.CURE_EFFECTS, 4);
                t.check(
                    !player.isPotionActive(net.minecraft.potion.Potion.digSlowdown)
                        && !player.isPotionActive(net.minecraft.potion.Potion.weakness),
                    "a doubling on, it lifts two");
                t.check(player.isPotionActive(net.minecraft.potion.Potion.moveSpeed), "leaving the kind one, Speed IV");
            })
            .succeed();
    }

    @GameTest(description = "Intimidate frightens a wild zombie in its radius, never the caster's own minion")
    public static void intimidateSparesTheCastersMinions(TestContext t) {
        TestPlayer mage = apprentice(t, "Growl", SpellIds.INTIMIDATE, ModItems.ADVANCED_WAND);
        net.minecraft.entity.monster.EntityZombie wild = new net.minecraft.entity.monster.EntityZombie(t.world());
        wild.setPosition(t.x(3), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(wild);
        industries.angelic.uraltezauber.common.entity.EntityZombieMinion minion = new industries.angelic.uraltezauber.common.entity.EntityZombieMinion(
            t.world(),
            mage.entity(),
            600,
            1,
            1);
        minion.setPosition(t.x(-3), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(minion);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                MagicStats.getOrCreate(mage.entity())
                    .setReserve(100);
                launch(t, mage, SpellIds.INTIMIDATE, 0);
                t.check(
                    wild.isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.fear),
                    "the wild zombie should flee");
                t.check(
                    !minion.isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.fear),
                    "the caster's own minion should stand by them");
            })
            .succeed();
    }

    @GameTest(description = "Summon Snow Golem calls one golem at its weakest, and one more a doubling on")
    public static void snowGolemsComeOneMoreADoubling(TestContext t) {
        TestPlayer mage = apprentice(t, "Frosty", SpellIds.SUMMON_SNOW_GOLEM, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                launch(t, mage, SpellIds.SUMMON_SNOW_GOLEM, 0);
                t.check(golems(t).size() == 1, "one golem at the weakest, found " + golems(t).size());
                launch(t, mage, SpellIds.SUMMON_SNOW_GOLEM, 4);
                t.check(golems(t).size() == 3, "two more four notches up, found " + golems(t).size());
            })
            .succeed();
    }

    private static List<industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion> golems(TestContext t) {
        List<industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion> golems = new java.util.ArrayList<>();
        for (Object entity : t.world().loadedEntityList)
            if (entity instanceof industries.angelic.uraltezauber.common.entity.EntitySnowGolemMinion golem
                && !golem.isDead
                && golem.getDistanceSq(t.x(0), t.y(0), t.z(0)) < 400) golems.add(golem);
        return golems;
    }

    @GameTest(
        timeout = 120,
        description = "A held Lightning Ray draws 8 mana a second from the reserve, hurts what it holds on, and stops when let go")
    public static void aHeldRayDrawsAsItGoes(TestContext t) {
        TestPlayer mage = apprentice(t, "Ray", SpellIds.LIGHTNING_RAY, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(0), t.y(0), t.z(3));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        double[] before = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // The daylight would burn it too; only the ray should hurt it
                zombie.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.fireResistance.id, 600));
                zombie.extinguish();
                zombie.setHealth(zombie.getMaxHealth());
                stats.setInflux(0);
                stats.setReserve(100);
                stats.setStamina(MagicConfig.maxStamina);
                mage.lookAt(zombie);
                SpellCastResult held = SpellCasting.beginHeldWandCast(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem());
                t.check(held.isSuccess(), "the ray should begin, got " + held);
            })
            .waitTicks(20)
            .then(() -> {
                t.check(
                    stats.getReserve() <= 100 - 7.5 && stats.getReserve() >= 100 - 8.5,
                    "a second of the ray draws about 8, reserve " + stats.getReserve());
                t.check(zombie.getHealth() < zombie.getMaxHealth(), "the ray should hurt the zombie");
                mage.entity()
                    .stopUsingItem();
                before[0] = stats.getReserve();
            })
            .waitTicks(10)
            // The land still trickles a little in, so only check that nothing more is drawn
            .then(
                () -> t.check(
                    stats.getReserve() >= before[0] - 1.0E-6,
                    "let go, it draws nothing more: " + before[0] + " then " + stats.getReserve()))
            .succeed();
    }

    @GameTest(description = "A held spell beyond the reserve does not begin, and one that runs dry stops")
    public static void aHeldRayStopsWhenTheReserveRunsDry(TestContext t) {
        TestPlayer mage = apprentice(t, "Dry", SpellIds.LIGHTNING_RAY, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setInflux(0);
                stats.setReserve(0);
                SpellCastResult empty = SpellCasting.beginHeldWandCast(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem());
                t.check(empty == SpellCastResult.INSUFFICIENT_RESERVE, "an empty reserve holds nothing, got " + empty);
                // Two ticks' worth: it begins, then runs dry
                stats.setReserve(0.8);
                SpellCastResult held = SpellCasting.beginHeldWandCast(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem());
                t.check(held.isSuccess(), "a little reserve begins it, got " + held);
            })
            .waitTicks(10)
            .then(
                () -> t.check(
                    !mage.entity()
                        .isUsingItem(),
                    "a ray that runs dry should stop"))
            .succeed();
    }

    @GameTest(description = "Ignite burns a target at home in Eldorn for less: half as long at Eldorn 2")
    public static void igniteBurnsTheEldornAffineLess(TestContext t) {
        TestPlayer mage = mage(t, "Igniter", 0, 0, SpellIds.IGNITE, ModItems.NOVICE_WAND);
        net.minecraft.entity.monster.EntityZombie plain = new net.minecraft.entity.monster.EntityZombie(t.world()),
            affine = new net.minecraft.entity.monster.EntityZombie(t.world());
        plain.setPosition(t.x(4), t.y(0), t.z(0));
        affine.setPosition(t.x(-4), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(plain);
        t.world()
            .spawnEntityInWorld(affine);
        t.cleanup(plain::setDead);
        t.cleanup(affine::setDead);
        industries.angelic.uraltezauber.common.magic.MobMagic.setAffinity(affine, MagicElement.ELDORN, 2);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Not yet alight, though the sun may have set them burning
                plain.extinguish();
                affine.extinguish();
                mage.lookAt(plain);
                tap(t, mage);
                mage.lookAt(affine);
                tap(t, mage);
                int plainFire = cpw.mods.fml.relauncher.ReflectionHelper
                    .getPrivateValue(net.minecraft.entity.Entity.class, plain, "fire", "field_70151_c");
                int affineFire = cpw.mods.fml.relauncher.ReflectionHelper
                    .getPrivateValue(net.minecraft.entity.Entity.class, affine, "fire", "field_70151_c");
                t.check(plainFire == 200, "10 seconds of fire, has " + plainFire);
                t.check(affineFire == 100, "5 seconds at Eldorn 2, has " + affineFire);
            })
            .succeed();
    }

    @GameTest(description = "A Telekinesis backfire makes its caster drop what they hold")
    public static void aTelekinesisBackfireDropsWhatIsHeld(TestContext t) {
        TestPlayer mage = mage(t, "Slip", 0, 0, SpellIds.TELEKINESIS, ModItems.NOVICE_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ChanneledSpells.get(SpellIds.TELEKINESIS)
                    .backfire(mage.entity(), 0);
                t.check(
                    mage.entity()
                        .getHeldItem() == null,
                    "the wand slips from the caster's hand");
            })
            .succeed();
    }

    @GameTest(description = "Channelled spells have no cooldown: stamina is what limits casting")
    public static void channelledSpellsHaveNoCooldown(TestContext t) {
        TestPlayer mage = apprentice(t, "Again", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.FIREBALL, 2);
                launch(t, mage, SpellIds.FIREBALL, 2);
                t.checkNear(100 - 2 * 25, stats.getReserve(), "both casts draw");
            })
            .succeed();
    }

    @GameTest(description = "Outflux is a hard limit: a Fireball needing more mana a tick is not cast at all")
    public static void aSpellBeyondTheOutfluxIsNotCast(TestContext t) {
        TestPlayer mage = apprentice(t, "Beyond", SpellIds.FIREBALL, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // 76 mana in one tick against an outflux of 30
                SpellCastResult result = request(mage, 7);
                t.check(result == SpellCastResult.INSUFFICIENT_OUTFLUX, "the cast should be refused, got " + result);
                t.checkNear(100, stats.getReserve(), "nothing is drawn");
                t.checkNear(100, stats.getStamina(), "nothing tires");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
            })
            .succeed();
    }

    @GameTest(description = "Stamina costs in proportion to the outflux a cast takes; when it runs out, health pays")
    public static void exhaustionIsPaidInHealth(TestContext t) {
        TestPlayer mage = apprentice(t, "Spent", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // 25 of an outflux of 30 costs 20 x 25 / 30 = 16.67 stamina; 5 are left, 11.67 are owed
                stats.setStamina(5);
                launch(t, mage, SpellIds.FIREBALL, 2);
                t.checkNear(0, stats.getStamina(), "stamina is spent");
                t.checkNear(20 - (20 * 25 / 30.0 - 5) / 5, mage.health(), "health pays 1 for every 5 stamina owed");
            })
            .succeed();
    }

    @GameTest(description = "Mana only comes from the reserve: a cast it cannot cover draws nothing and hurts no one")
    public static void aCastBeyondTheReserveDrawsNothing(TestContext t) {
        TestPlayer mage = apprentice(t, "Empty", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setReserve(10);
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL),
                    ChanneledCasting.Action.TAP);
                t.check(
                    result == SpellCastResult.INSUFFICIENT_RESERVE,
                    "16 mana from 10 should not cast, got " + result);
                t.checkNear(10, stats.getReserve(), "nothing is drawn");
                t.checkNear(100, stats.getStamina(), "stamina does not stand in for mana");
                t.checkNear(20, mage.health(), "nor does health");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
            })
            .succeed();
    }

    @GameTest(description = "A little more than the wand conducts chokes it: the mana is lost and nothing forms")
    public static void aWandChokesOnALittleTooMuch(TestContext t) {
        TestPlayer mage = apprentice(t, "Choke", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(1000);
                // 49 mana in one tick; an apprentice wand conducts 40, and bursts at 60
                t.check(request(mage, 5) == SpellCastResult.CONDUCTIVITY_EXCEEDED, "the wand should choke");
                t.checkNear(100 - 16 * Math.pow(1.25, 5), stats.getReserve(), "the mana pushed into the wand is lost");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
                t.check(
                    !mage.entity()
                        .isBurning(),
                    "a wand only a little overloaded should not burn");
            })
            .succeed();
    }

    @GameTest(description = "Far more than the wand conducts makes it combust, setting its wielder alight")
    public static void aWandCombustsUnderFarTooMuch(TestContext t) {
        TestPlayer mage = apprentice(t, "Combust", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(1000);
                // 76 mana in one tick, more than half again an apprentice wand's 40
                t.check(request(mage, 7) == SpellCastResult.CONDUCTIVITY_EXCEEDED, "the wand should give way");
                t.checkNear(100 - 16 * Math.pow(1.25, 7), stats.getReserve(), "the mana pushed into the wand is lost");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
                t.check(
                    mage.entity()
                        .isBurning(),
                    "the combusting wand should set its wielder alight");
                t.check(
                    mage.entity()
                        .getHeldItem() == null,
                    "the combusting wand should be destroyed");
            })
            .succeed();
    }

    @GameTest(description = "A novice wand cannot conduct an apprentice spell, however affine its wielder")
    public static void aLowerWandCannotConductAHigherSpell(TestContext t) {
        TestPlayer mage = apprentice(t, "Lower", SpellIds.FIREBALL, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Affinity widens the mage, not the wand: the weakest Fireball's 16 a tick is more than its 12
                stats.setAffinity(MagicElement.ELDORN, 2);
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL),
                    ChanneledCasting.Action.TAP);
                t.check(result == SpellCastResult.CONDUCTIVITY_EXCEEDED, "the novice wand should choke, got " + result);
                t.check(
                    mage.entity()
                        .getHeldItem() != null,
                    "a third more than it conducts only chokes the wand");
            })
            .succeed();
    }

    @GameTest(description = "A preset makes the player what so many days of full practice make a new player")
    public static void aPresetSetsDaysOfPractice(TestContext t) {
        TestPlayer mage = mage(t, "Preset", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                new CommandMagic().processCommand(mage.entity(), new String[] { "preset", "90" });
                // Three quarters of the way from 10 to 300, counted in multiples: 10 x 30^0.75
                t.checkNear(10 * Math.pow(30, 0.75), stats.getOutflux(), "the outflux of 90 days");
                t.checkNear(100 * Math.pow(30, 0.75), stats.getReserve(), "a full reserve of 90 days");
                t.check(stats.isPractised(90), "the preset should match");
                // The editor may only set, fill, pick presets and turn knobs
                CommandMagic.runForEditor(mage.entity(), new String[] { "reset" });
                t.check(stats.isPractised(90), "the editor must not reset");
            })
            .succeed();
    }

    @GameTest(description = "A novice cannot channel even the weakest Fireball, an apprentice spell; affinity helps")
    public static void aSpellBeyondTheOutfluxCannotForm(TestContext t) {
        TestPlayer mage = mage(t, "Weak", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL),
                    ChanneledCasting.Action.TAP);
                t.check(result == SpellCastResult.INSUFFICIENT_OUTFLUX, "the fireball should not form, got " + result);
                t.checkNear(100, stats.getReserve(), "nothing is drawn");
                t.checkNear(100, stats.getStamina(), "nothing tires");
                // Twice the affinity doubles a novice's Eldorn outflux to 20: enough for the weakest Fireball's 16
                stats.setAffinity(MagicElement.ELDORN, 2);
                tap(t, mage);
                t.checkNear(100 - 16, stats.getReserve(), "an affine novice casts its weakest form");
            })
            .succeed();
    }

    @GameTest(description = "An element's affinity widens the outflux for its spells: the same push hardly tires")
    public static void affinityWidensTheOutflux(TestContext t) {
        TestPlayer mage = mage(t, "Flow", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // A novice's Eldorn outflux of 30 forms the Fireball, and channels 25 mana of it without overdrawing
                stats.setAffinity(MagicElement.ELDORN, 3);
                launch(t, mage, SpellIds.FIREBALL, 2);
                t.checkNear(100 - 25, stats.getReserve(), "the mana is drawn");
                t.checkNear(100 - 20 * 25 / 30.0, stats.getStamina(), "stamina in proportion to the outflux taken");
                t.checkNear(20, mage.health(), "health is untouched");
            })
            .succeed();
    }

    @GameTest(
        timeout = 100,
        description = "A charged Fireball flies as charged, and a tap then casts at the same notch")
    public static void aTapCastsTheLastShape(TestContext t) {
        TestPlayer mage = apprentice(t, "Shape", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Plenty to draw on, so the casts are only about the notch
                stats.setOutflux(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                // Turning the dial leaves its notch on the wand at once, then casts it
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    4,
                    ChanneledCasting.Action.REMEMBER);
                launch(t, mage, SpellIds.FIREBALL, 4);
                t.checkNear(1000 - 16 * Math.pow(1.25, 4), stats.getReserve(), "four notches up costs 39");
                List<EntityMagicFireball> fireballs = fireballs(t, mage);
                t.check(fireballs.size() == 1, "one fireball should fly, found " + fireballs.size());
                if (!fireballs.isEmpty()) t.checkNear(
                    fireball.value(FireballChannel.DAMAGE, 4),
                    fireballs.get(0)
                        .getSpellDamage(),
                    "the fireball's damage, 5 and 7 for each of its doublings");
                t.check(
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL) == 4,
                    "the notch should be remembered");
                clearCooldown(mage);
                tap(t, mage);
                t.checkNear(1000 - 2 * 16 * Math.pow(1.25, 4), stats.getReserve(), "a tap casts at that notch again");
            })
            .succeed();
    }

    @GameTest(description = "Resetting a wand's dial returns it to the spell's weakest form")
    public static void resettingReturnsToTheWeakestForm(TestContext t) {
        TestPlayer mage = apprentice(t, "Reset", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ItemStack wand = mage.entity()
                    .getHeldItem();
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    3,
                    ChanneledCasting.Action.REMEMBER);
                t.check(WandShapes.of(wand, SpellIds.FIREBALL) == 3, "the dial is turned three notches");
                ChanneledCasting
                    .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.FIREBALL, 3, ChanneledCasting.Action.RESET);
                t.check(WandShapes.of(wand, SpellIds.FIREBALL) == 0, "back at the weakest form");
            })
            .succeed();
    }

    @GameTest(description = "Each wand keeps its own dial for a spell")
    public static void eachWandKeepsItsOwnTuning(TestContext t) {
        TestPlayer mage = apprentice(t, "Two", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ItemStack first = mage.entity()
                    .getHeldItem(), second = first.copy();
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    3,
                    ChanneledCasting.Action.REMEMBER);
                t.check(WandShapes.of(first, SpellIds.FIREBALL) == 3, "the turned wand keeps its notch");
                mage.entity().inventory.setInventorySlotContents(mage.entity().inventory.currentItem, second);
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    1,
                    ChanneledCasting.Action.REMEMBER);
                t.check(
                    WandShapes.of(first, SpellIds.FIREBALL) == 3,
                    "turning another wand leaves the first as it was");
                t.check(WandShapes.of(second, SpellIds.FIREBALL) == 1, "the other wand has its own notch");
            })
            .succeed();
    }

    @GameTest(description = "Leaving charge mode keeps the tuning without casting")
    public static void rememberingDoesNotCast(TestContext t) {
        TestPlayer mage = mage(t, "Keep", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    4,
                    ChanneledCasting.Action.REMEMBER);
                t.check(result.isSuccess(), "remembering should succeed, got " + result);
                t.checkNear(100, stats.getReserve(), "remembering costs nothing");
                t.check(
                    WandShapes.of(
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL) == 4,
                    "the notch is kept");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
            })
            .succeed();
    }

    @GameTest(description = "Any other way of casting from the wand casts its tuning")
    public static void otherCastsTapTheLastShape(TestContext t) {
        TestPlayer mage = apprentice(t, "Remember", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        double cost = fireball.cost(2);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    2,
                    ChanneledCasting.Action.REMEMBER);
                SpellCastResult tapped = SpellCasting.beginHeldWandCast(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem());
                t.check(tapped.isSuccess(), "a held-wand cast should tap, got " + tapped);
                t.checkNear(100 - cost, stats.getReserve(), "the cast uses the wand's tuning");
            })
            .succeed();
    }

    @GameTest(timeout = 120, description = "A forcefield turns an arrow it can pay for, from its caster's reserve")
    public static void forcefieldStopsWhatItCanPayFor(TestContext t) {
        TestPlayer mage = adept(t, "Field");
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double[] afterRaising = new double[1];
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                afterRaising[0] = stats.getReserve();
                t.checkNear(300 - 45, afterRaising[0], "raising the smallest field, radius 2, costs 45");
                shoot(t, mage, 8);
            })
            .waitUntil("the arrow meets the field", () -> "forcefield hit".equals(stats.getLastDrawLabel()), 60)
            .then(() -> {
                t.check(!field[0].isDead, "the field should hold");
                double paid = afterRaising[0] - stats.getReserve();
                t.check(
                    paid > 5 && paid < 7,
                    "stopping a 3 damage arrow should cost about 6 at radius 2, cost " + paid);
                t.check(mage.health() == 20, "the arrow should not get through, health " + mage.health());
            })
            .succeed();
    }

    @GameTest(timeout = 120, description = "A wide field is thin: the same arrow costs twice as much at radius 6")
    public static void aWideFieldPaysMoreForEachBlow(TestContext t) {
        TestPlayer mage = adept(t, "Wide");
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double[] afterRaising = new double[1];
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(200);
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FORCEFIELD,
                    3,
                    ChanneledCasting.Action.REMEMBER);
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a radius 6 field");
                afterRaising[0] = stats.getReserve();
                t.checkNear(
                    300 - 45 * Math.pow(1.25, 3),
                    afterRaising[0],
                    "raising a radius 6 field, three notches up, costs 88");
                shoot(t, mage, 10);
            })
            .waitUntil("the arrow meets the field", () -> "forcefield hit".equals(stats.getLastDrawLabel()), 60)
            .then(() -> {
                double paid = afterRaising[0] - stats.getReserve();
                t.check(paid > 15 && paid < 21, "a 3 damage arrow should cost about 18 at radius 6, cost " + paid);
            })
            .succeed();
    }

    @GameTest(timeout = 120, description = "A fire charge from a dispenser is stopped and paid for like an arrow")
    public static void forcefieldStopsAFireCharge(TestContext t) {
        TestPlayer mage = adept(t, "Charge");
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double[] afterRaising = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                t.check(EntityForcefield.sustainedBy(mage.entity()) != null, "a tap should raise a field");
                afterRaising[0] = stats.getReserve();
                // As a dispenser fires one: no shooter, flying west at the mage's chest
                net.minecraft.entity.projectile.EntitySmallFireball charge = new net.minecraft.entity.projectile.EntitySmallFireball(
                    t.world(),
                    t.x(8),
                    mage.entity().posY + 1.2,
                    t.z(0),
                    -1,
                    0,
                    0);
                t.track(charge);
                t.world()
                    .spawnEntityInWorld(charge);
            })
            .waitUntil("the charge meets the field", () -> "forcefield hit".equals(stats.getLastDrawLabel()), 80)
            .then(() -> {
                double paid = afterRaising[0] - stats.getReserve();
                t.check(paid > 8.5 && paid < 11.5, "a fire charge should cost about 10 at radius 2, cost " + paid);
                t.check(mage.health() == 20, "the charge should not get through, health " + mage.health());
            })
            .succeed();
    }

    @GameTest(
        timeout = 120,
        description = "A blow beyond the caster's throughput shatters the field and comes through weakened")
    public static void forcefieldShattersUnderTooMuch(TestContext t) {
        TestPlayer mage = adept(t, "Shatter");
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                stats.setOutflux(2);
                shoot(t, mage, 8);
            })
            .waitUntil("the field shatters", () -> field[0].isDead, 60)
            .then(() -> {
                MagicDraw.Result draw = stats.getLastDraw();
                t.check(draw != null && !draw.covers(), "the last draw should have fallen short");
                t.check(stats.getStamina() < 100 - draw.shortfall(), "the shatter should jolt stamina");
            })
            .succeed();
    }

    @GameTest(timeout = 60, description = "Casting Forcefield again lets the raised field go")
    public static void castingAgainLetsTheFieldGo(TestContext t) {
        TestPlayer mage = adept(t, "Dispel");
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                double reserve = MagicStats.getOrCreate(mage.entity())
                    .getReserve();
                tap(t, mage);
                t.check(!field[0].isSustained(), "a second tap should release the field");
                t.checkNear(
                    reserve,
                    MagicStats.getOrCreate(mage.entity())
                        .getReserve(),
                    "letting go costs nothing");
            })
            // It fades over half a second, always: never at once, never lingering
            .waitTicks(5)
            .then(() -> t.check(!field[0].isDead, "the released field fades rather than vanishing at once"))
            .waitTicks(7)
            .then(() -> t.check(field[0].isDead, "the released field is gone after its half second"))
            .succeed();
    }

    @GameTest(timeout = 60, description = "Casting from tuning mode replaces the field, even standing inside it")
    public static void tuningModeReplacesTheField(TestContext t) {
        TestPlayer mage = adept(t, "Replace");
        EntityForcefield[] fields = new EntityForcefield[2];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                fields[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(fields[0] != null, "a tap should raise a field");
                launch(t, mage, SpellIds.FORCEFIELD, 1);
                fields[1] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(
                    fields[1] != null && fields[1] != fields[0],
                    "a new field should stand where the old one fades");
                t.check(!fields[0].isSustained(), "the old field should be let go");
            })
            .succeed();
    }

    @GameTest(timeout = 60, description = "A field does not hold down a pressure plate it covers")
    public static void aFieldDoesNotHoldDownAPressurePlate(TestContext t) {
        TestPlayer mage = adept(t, "Plate");
        int x = (int) Math.floor(t.x(2)), y = (int) Math.floor(t.y(0)), z = (int) Math.floor(t.z(0));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.setBlock(2, 0, 0, net.minecraft.init.Blocks.wooden_pressure_plate);
                tap(t, mage);
                t.check(EntityForcefield.sustainedBy(mage.entity()) != null, "a tap should raise a field");
                // As if something had stepped off it: the plate looks for what still weighs on it
                t.world()
                    .setBlockMetadataWithNotify(x, y, z, 1, 2);
                t.world()
                    .scheduleBlockUpdate(x, y, z, net.minecraft.init.Blocks.wooden_pressure_plate, 2);
            })
            .waitTicks(10)
            .then(
                () -> t.check(
                    t.world()
                        .getBlockMetadata(x, y, z) == 0,
                    "the plate should spring back up under the field"))
            .succeed();
    }

    @GameTest(timeout = 80, description = "A field its caster can no longer pay for falls")
    public static void upkeepEndsAnUnpaidField(TestContext t) {
        TestPlayer mage = adept(t, "Upkeep");
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                MagicStats.getOrCreate(mage.entity())
                    .setReserve(0);
            })
            .waitUntil("the unpaid field falls", () -> field[0].isDead, 50)
            .succeed();
    }

    @GameTest(description = "Casting near the outflux trains the channel, which a night's sleep grows along its curve")
    public static void trainingSettlesIntoGrowthOvernight(TestContext t) {
        TestPlayer mage = apprentice(t, "Train", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setCapacity(1000);
                stats.setReserve(1000);
                // Five casts two notches up, each at load 0.83: 0.08 of training above the training load
                for (int i = 0; i < 5; i++) {
                    clearCooldown(mage);
                    launch(t, mage, SpellIds.FIREBALL, 2);
                    stats.setStamina(100);
                }
                double trained = stats.getChannelTraining(), practice = trained / 5;
                t.checkNear(5 * (25 / 30.0 - 0.75), trained, "the day's channel training");
                stats.dawn();
                t.checkNear(MagicGrowth.grow(30, 10, 300, practice), stats.getOutflux(), "outflux after a night");
                t.check(stats.getOutflux() > 30, "outflux grew, has " + stats.getOutflux());
                t.checkNear(MagicGrowth.grow(0.1, 0.1, 3, practice), stats.getInflux(), "influx grows alike");
                t.checkNear(0, stats.getChannelTraining(), "the night settles the training");
            })
            .succeed();
    }

    @GameTest(description = "Dawn settles the day's practice for every mage, asleep or not")
    public static void dawnSettlesPracticeForEveryone(TestContext t) {
        TestPlayer mage = apprentice(t, "Dawn", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        long time = t.world()
            .getWorldTime();
        t.cleanup(
            () -> t.world()
                .setWorldTime(time));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.FIREBALL, 2);
                t.check(stats.getChannelTraining() > 0, "the cast practises the channel");
                t.world()
                    .setWorldTime((time / 24000 + 1) * 24000);
            })
            .waitTicks(2)
            .then(() -> {
                t.checkNear(0, stats.getChannelTraining(), "dawn settles the practice");
                t.check(stats.getOutflux() > 30, "and the outflux grew, has " + stats.getOutflux());
            })
            .succeed();
    }

    @GameTest(description = "A night slept through refills stamina; leaving the bed at night does not")
    public static void onlyANightSleptThroughRefillsStamina(TestContext t) {
        TestPlayer mage = mage(t, "Sleeper", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        long time = t.world()
            .getWorldTime();
        t.cleanup(
            () -> t.world()
                .setWorldTime(time));
        t.sequence()
            .waitTicks(2)
            .then(
                () -> {
                    t.world()
                        .setWorldTime(time / 24000 * 24000 + 18000);
                })
            .waitTicks(2)
            .then(() -> {
                stats.setStamina(10);
                // Leaving the bed wakes the player as a night slept through does, but at night
                MinecraftForge.EVENT_BUS.post(new PlayerWakeUpEvent(mage.entity(), false, true, true));
                t.checkNear(10, stats.getStamina(), "leaving the bed at night refills nothing");
                // Everyone's sleep skipped the night
                MinecraftForge.EVENT_BUS.post(new PlayerWakeUpEvent(mage.entity(), false, false, true));
                t.checkNear(100, stats.getStamina(), "a night slept through refills stamina");
                stats.setStamina(10);
                t.world()
                    .setWorldTime(time / 24000 * 24000 + 24000 + 1000);
            })
            .waitTicks(2)
            .then(() -> {
                // Woken by daylight in bed
                MinecraftForge.EVENT_BUS.post(new PlayerWakeUpEvent(mage.entity(), false, true, true));
                t.checkNear(100, stats.getStamina(), "waking to daylight refills stamina");
            })
            .succeed();
    }

    @GameTest(description = "A wand that cannot strain its wielder cannot train them: practice needs a matching wand")
    public static void aWandTooSmallStopsPractice(TestContext t) {
        TestPlayer mage = apprentice(t, "Small", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // An outflux of 60 through a wand conducting 40: its strongest Fireball, 39 mana, is a load of 0.65
                stats.setOutflux(60);
                launch(t, mage, SpellIds.FIREBALL, 4);
                t.checkNear(0, stats.getChannelTraining(), "nothing trains below the training load");
                stats.dawn();
                t.checkNear(60, stats.getOutflux(), "and the outflux stays");
            })
            .succeed();
    }

    @GameTest(
        description = "Drawing an element's mana grows its affinity overnight, and the reserve; its rival is untouched")
    public static void affinityGrowsFromItsElementsUse(TestContext t) {
        TestPlayer mage = mage(t, "Affine", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(30);
                launch(t, mage, SpellIds.FIREBALL, 2);
                // 25 of a reserve of 100 drawn: a quarter of a full day's practice of both
                double drawn = 25 / 100.0;
                stats.dawn();
                t.checkNear(
                    MagicGrowth.valueAt(1, 2, drawn),
                    stats.getAffinity(MagicElement.ELDORN),
                    "Eldorn affinity grows from Fireball's use");
                t.checkNear(1, stats.getAffinity(MagicElement.QUELL), "Quell is untouched");
                t.checkNear(MagicGrowth.valueAt(100, 3000, drawn), stats.getCapacity(), "the reserve grows");
            })
            .succeed();
    }

    @GameTest(description = "Watching a player die nearby shakes the mind")
    public static void witnessingADeathShakesTheMind(TestContext t) {
        TestPlayer witness = t.player("Witness", -3, 0)
            .list();
        TestPlayer victim = t.player("Victim", 3, 0)
            .list();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                MagicStats stats = MagicStats.getOrCreate(witness.entity());
                stats.reset();
                victim.hurt(DamageSource.outOfWorld, 1000);
                t.checkNear(
                    stats.getMaxComposure() - MagicConfig.nearbyDeathComposureLoss,
                    stats.getComposure(),
                    "mental health after a death nearby");
            })
            .succeed();
    }

    @GameTest(timeout = 140, description = "The reserve refills from the land: Lys everywhere, more on the plains")
    public static void reserveRefillsFromTheLand(TestContext t) {
        TestPlayer mage = mage(t, "Refill", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                double[] weights = MagicEnvironment
                    .weights(t.world(), (int) Math.floor(t.x(0)), (int) Math.floor(t.y(0)), (int) Math.floor(t.z(0)));
                // Lys weighs 1 everywhere, more on the plains and by day
                t.check(weights[MagicElement.LYS.ordinal()] >= 1, "Lys should weigh at least 1 everywhere");
                stats.setReserve(50);
            })
            .waitUntil("the reserve refills", () -> stats.getReserve() > 50.2, 100)
            .succeed();
    }

    @GameTest(timeout = 140, description = "Pressure beyond the influx is not taken in: it strains the mage")
    public static void pressureBeyondTheInfluxStrains(TestContext t) {
        TestPlayer mage = mage(t, "Pressure", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double perWeight = MagicConfig.pressurePerWeight;
        MagicConfig.pressurePerWeight = 4;
        t.cleanup(() -> MagicConfig.pressurePerWeight = perWeight);
        double[] before = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> stats.setReserve(50))
            .waitUntil("the pressure strains", () -> stats.getStamina() < 99, 40)
            .then(() -> before[0] = stats.getReserve())
            .waitTicks(20)
            .then(() -> {
                // Twenty ticks of an influx of 0.1, give or take a tick; unchecked, the pressure would give 10
                t.checkBetween(1.5, 2.5, stats.getReserve() - before[0], "only the influx is taken in");
                t.check(stats.getStamina() < 90, "stamina should keep falling, has " + stats.getStamina());
            })
            .succeed();
    }

    @GameTest(description = "Each big knob scales its whole family at once, for a mage already grown, and back again")
    public static void theKnobsScaleTheirFamilies(TestContext t) {
        TestPlayer mage = apprentice(t, "Knobs", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        MagicKnob[] turned = { MagicKnob.SPELL_COST, MagicKnob.STAMINA_COST, MagicKnob.WAND_CONDUCTIVITY,
            MagicKnob.OUTFLUX, MagicKnob.INFLUX, MagicKnob.RESERVE };
        for (MagicKnob knob : turned) {
            double was = knob.get();
            t.cleanup(() -> knob.set(was));
        }
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                for (MagicKnob knob : turned) knob.set(2);
                t.checkNear(60, stats.getOutflux(), "the outflux knob doubles a grown mage's outflux");
                t.checkNear(0.2, stats.getInflux(), "the influx knob doubles their influx");
                t.checkNear(200, stats.getCapacity(), "the reserve knob doubles their reserve");
                t.checkNear(200, stats.getReserve(), "which stays full");
                t.checkNear(
                    80,
                    MagicChanneling.wandConductivity(
                        mage.entity()
                            .getHeldItem()),
                    "the wand conductivity knob doubles an apprentice wand's 40");
                t.checkNear(32, fireball.cost(0), "the spell cost knob doubles every spell's mana");
                // Twice the cost through twice the outflux: two notches up, 25 mana, now 50
                double cost = 2 * 25;
                launch(t, mage, SpellIds.FIREBALL, 2);
                t.checkNear(200 - cost, stats.getReserve(), "the cast draws twice the mana");
                t.checkNear(100 - 2 * 20 * cost / 60, stats.getStamina(), "and the stamina knob doubles its drain");
                for (MagicKnob knob : turned) knob.set(1);
                t.checkNear(30, stats.getOutflux(), "at 1 the outflux is as it was");
                t.checkNear((200 - cost) / 2, stats.getReserve(), "and the reserve is as full as it was");
            })
            .succeed();
    }

    @GameTest(description = "The health cost knob scales the health exhaustion takes for the stamina owed")
    public static void theHealthCostKnobScalesExhaustion(TestContext t) {
        TestPlayer mage = apprentice(t, "HealthKnob", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        turn(t, MagicKnob.HEALTH_COST, 2);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // 20 x 25 / 30 = 16.67 stamina; 5 are left, 11.67 are owed, and each 5 now take 2 health
                stats.setStamina(5);
                launch(t, mage, SpellIds.FIREBALL, 2);
                double owed = 20 * 25 / 30.0 - 5;
                t.checkNear(20 - 2 * owed / 5, mage.health(), "health pays twice as much for the stamina owed");
            })
            .succeed();
    }

    @GameTest(description = "The wand burst knob moves the point past its conductivity at which a wand combusts")
    public static void theWandBurstKnobMovesTheBurstingPoint(TestContext t) {
        TestPlayer mage = apprentice(t, "BurstKnob", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        turn(t, MagicKnob.WAND_BURST, 2);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.checkNear(3, MagicChanneling.wandBurstsAt(), "twice the 1.5 times its conductivity");
                stats.setOutflux(1000);
                // 61 mana in one tick, 1.53 times an apprentice wand's 40: it would combust at 1.5, but only chokes at
                // 3
                t.check(request(mage, 6) == SpellCastResult.CONDUCTIVITY_EXCEEDED, "the wand should choke");
                t.check(
                    mage.entity()
                        .getHeldItem() != null,
                    "the wand should survive");
                t.check(
                    !mage.entity()
                        .isBurning(),
                    "and not set its wielder alight");
                MagicKnob.WAND_BURST.set(0.1);
                t.checkNear(1, MagicChanneling.wandBurstsAt(), "the bursting point never falls below the conductivity");
            })
            .succeed();
    }

    /** Turns a knob for this test only. */
    private static void turn(TestContext t, MagicKnob knob, double value) {
        double was = knob.get();
        t.cleanup(() -> knob.set(was));
        knob.set(value);
    }

    /**
     * A novice with an apprentice wand holding only {@code spell}, and no wand mana. Misfires are off, so outcomes are
     * fixed.
     */
    private static TestPlayer mage(TestContext t, String name, double dx, double dz, ResourceLocation spell) {
        return mage(t, name, dx, dz, spell, ModItems.APPRENTICE_WAND);
    }

    /** As {@link #mage}, grown to an apprentice's outflux of 30, enough for apprentice spells, with this wand. */
    private static TestPlayer apprentice(TestContext t, String name, ResourceLocation spell,
        net.minecraft.item.Item wand) {
        TestPlayer mage = mage(t, name, 0, 0, spell, wand);
        MagicStats.getOrCreate(mage.entity())
            .setOutflux(30);
        return mage;
    }

    /** An advanced mage with an advanced wand holding Forcefield: an outflux of 80 and a full reserve of 300. */
    private static TestPlayer adept(TestContext t, String name) {
        TestPlayer mage = mage(t, name, 0, 0, SpellIds.FORCEFIELD, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.setOutflux(80);
        stats.setCapacity(300);
        stats.setReserve(300);
        return mage;
    }

    private static TestPlayer mage(TestContext t, String name, double dx, double dz, ResourceLocation spell,
        net.minecraft.item.Item wandItem) {
        double misfires = MagicKnobsConfig.misfires;
        MagicKnobsConfig.misfires = 0;
        t.cleanup(() -> MagicKnobsConfig.misfires = misfires);
        ItemStack stack = new ItemStack(wandItem);
        WandItem wand = (WandItem) stack.getItem();
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 0, spell);
        wand.setMana(stack, 0);
        TestPlayer mage = t.player(name, dx, dz)
            .list()
            .hold(0, stack);
        PlayerSpellData.getOrCreate(mage.entity())
            .discover(spell);
        MagicStats.getOrCreate(mage.entity())
            .reset();
        return mage;
    }

    /** Casts the Fireball shaped so from charge mode, returning how it went. */
    private static SpellCastResult request(TestPlayer mage, int notch) {
        return ChanneledCasting
            .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.FIREBALL, notch, ChanneledCasting.Action.LAUNCH);
    }

    /** A tap: the wand's notch, cast at once. */
    private static void tap(TestContext t, TestPlayer mage) {
        ResourceLocation spell = selected(mage);
        SpellCastResult result = ChanneledCasting.request(
            mage.entity(),
            CastingHand.MAIN_HAND,
            spell,
            WandShapes.of(
                mage.entity()
                    .getHeldItem(),
                spell),
            ChanneledCasting.Action.TAP);
        t.check(result.isSuccess(), "a tap should cast, got " + result);
    }

    /** Cast from charge mode at this notch. */
    private static void launch(TestContext t, TestPlayer mage, ResourceLocation spell, int notch) {
        SpellCastResult result = ChanneledCasting
            .request(mage.entity(), CastingHand.MAIN_HAND, spell, notch, ChanneledCasting.Action.LAUNCH);
        t.check(result.isSuccess(), "a launch should cast, got " + result);
    }

    private static ResourceLocation selected(TestPlayer mage) {
        ItemStack stack = mage.entity()
            .getHeldItem();
        WandItem wand = (WandItem) stack.getItem();
        return WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack));
    }

    private static void clearCooldown(TestPlayer mage) {
        ItemStack stack = mage.entity()
            .getHeldItem();
        WandItem wand = (WandItem) stack.getItem();
        int slots = wand.getSpellSlotCount(stack);
        WandData.setCooldown(stack, wand.getManaCapacity(stack), slots, WandData.getSelectedSlot(stack, slots), 0);
    }

    private static int mana(TestPlayer mage) {
        ItemStack stack = mage.entity()
            .getHeldItem();
        return WandData.getMana(stack, ((WandItem) stack.getItem()).getManaCapacity(stack));
    }

    /** An arrow from {@code distance} blocks east, flying at the mage's chest. */
    private static void shoot(TestContext t, TestPlayer mage, double distance) {
        EntityArrow arrow = t.spawn(EntityArrow::new, distance, 0);
        double y = mage.entity().posY + 1.2;
        arrow.setPosition(t.x(distance), y, t.z(0));
        arrow.setDamage(2);
        arrow.setThrowableHeading(-1, 0.05, 0, 1.5F, 0);
    }

    @SuppressWarnings("unchecked")
    private static List<EntityMagicFireball> fireballs(TestContext t, TestPlayer mage) {
        return t.world()
            .getEntitiesWithinAABB(
                EntityMagicFireball.class,
                AxisAlignedBB.getBoundingBox(
                    mage.entity().posX - 4,
                    mage.entity().posY - 2,
                    mage.entity().posZ - 4,
                    mage.entity().posX + 4,
                    mage.entity().posY + 4,
                    mage.entity().posZ + 4));
    }
}
