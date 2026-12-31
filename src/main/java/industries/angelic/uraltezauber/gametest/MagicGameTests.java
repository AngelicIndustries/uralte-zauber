package industries.angelic.uraltezauber.gametest;

import java.util.List;

import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerWakeUpEvent;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.transportation.TransportationDestination;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.command.CommandMagic;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.entity.EntityArrowRain;
import industries.angelic.uraltezauber.common.entity.EntityForceArrow;
import industries.angelic.uraltezauber.common.entity.EntityForcefield;
import industries.angelic.uraltezauber.common.entity.EntityHailstorm;
import industries.angelic.uraltezauber.common.entity.EntityIceShard;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMeteor;
import industries.angelic.uraltezauber.common.entity.EntityPhoenix;
import industries.angelic.uraltezauber.common.entity.EntityRainArrow;
import industries.angelic.uraltezauber.common.entity.EntitySilverfishMinion;
import industries.angelic.uraltezauber.common.entity.EntitySpellBoulder;
import industries.angelic.uraltezauber.common.entity.EntityTimeBubble;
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
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.TelekinesisChannel;
import industries.angelic.uraltezauber.common.magic.WandShapes;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.behavior.MeteorBehavior;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;
import industries.angelic.uraltezauber.config.MagicProgressionConfig;

/** In-world tests of the channelled magic prototype, run with {@code /uztest magic}. */
public final class MagicGameTests {

    private MagicGameTests() {}

    @GameTest(description = "Both Master curses hit immediately, sparing their caster and creatures outside the wave")
    public static void masterCursesHitInsideTheirRadius(TestContext t) {
        var mage = t.player("Curse", 0, 0)
            .entity();
        var near = t.spawn(net.minecraft.entity.monster.EntityIronGolem::new, 3, 0);
        var far = t.spawn(net.minecraft.entity.monster.EntityIronGolem::new, 4, 4);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                for (var spell : new ResourceLocation[] { SpellIds.FORESTS_CURSE, SpellIds.PLAGUE_OF_DARKNESS }) {
                    var status = spell.equals(SpellIds.FORESTS_CURSE) ? net.minecraft.potion.Potion.poison
                        : net.minecraft.potion.Potion.wither;
                    t.check(
                        SpellCasting.castCommand(mage, spell)
                            .isSuccess(),
                        "cast " + spell);
                    t.check(near.isPotionActive(status), spell + " hits inside its radius on the cast tick");
                    t.check(!mage.isPotionActive(status), spell + " spares its caster");
                    t.check(!far.isPotionActive(status), spell + " spares the corner of the bounding box");
                }
            })
            .succeed();
    }

    @GameTest(description = "Tornado draws in a creature inside the dust skirt and spares one just outside")
    public static void tornadoPull(TestContext t) {
        TestPlayer mage = t.player("Wind", -4, -4);
        var definition = SpellDataManager.current()
            .require(SpellIds.TORNADO);
        var modifiers = ChanneledSpells.get(SpellIds.TORNADO)
            .modifiers(4);
        var profile = industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile.resolve(definition, modifiers);
        var stats = industries.angelic.uraltezauber.common.spell.TornadoStats.resolve(profile);
        var storm = t.spawn(
            world -> new industries.angelic.uraltezauber.common.entity.EntityTornado(
                world,
                OwnerIdentity.of(mage.entity()),
                t.x(0),
                t.y(0),
                t.z(0),
                stats,
                0,
                0),
            0,
            0);
        double edge = storm.getPullRadius();
        var inside = t.spawn(net.minecraft.entity.monster.EntityCreeper::new, edge - .5, 0);
        var outside = t.spawn(net.minecraft.entity.monster.EntityCreeper::new, -edge - .5, 0);
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                t.check(inside.getHealth() < inside.getMaxHealth() && inside.posY > t.y(0), "the inner creature rises");
                t.check(
                    outside.getHealth() == outside.getMaxHealth() && outside.posY == t.y(0),
                    "the outer creature is untouched");
            })
            .succeed();
    }

    @GameTest(description = "A Lightning Sigil waits for a footfall, then strikes and chains outside its circle")
    public static void sigilStrike(TestContext t) {
        TestPlayer mage = t.player("Sigil", 0, 0);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                mage.lookAt(t.x(0), t.y(0), t.z(5));
                SpellCasting.castCommand(mage.entity(), SpellIds.LIGHTNING_SIGIL);
                var traps = near(t, industries.angelic.uraltezauber.common.entity.EntityLightningSigil.class);
                t.check(traps.size() == 1, "a single armed sigil");
                t.track(traps.get(0));
                t.spawn(net.minecraft.entity.monster.EntityCreeper::new, 1.5, 5);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityLightningSigil.class).size() == 1,
                    "a creature beyond the edge cannot trip the sigil");
                t.spawn(net.minecraft.entity.monster.EntityCreeper::new, .6, 5);
            })
            .waitTicks(2)
            .then(() -> {
                t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityLightningSigil.class).isEmpty(),
                    "the strike consumes the sigil");
                var targets = near(t, net.minecraft.entity.monster.EntityCreeper.class);
                t.check(
                    targets.size() == 2 && targets.stream()
                        .allMatch(mob -> mob.getHealth() < mob.getMaxHealth()),
                    "the primary hit and the nearby chain both land");
            })
            .succeed();
    }

    @GameTest(description = "Ice rays form only the permitted blocks and Ice Age freezes water at once")
    public static void iceSpellsShapeTheGround(TestContext t) {
        TestPlayer mage = t.player("Ice", 0, 0);
        int x = (int) Math.floor(t.x(0)), y = (int) t.y(0), z = (int) Math.floor(t.z(0));
        boolean allowed = industries.angelic.uraltezauber.config.GameplayConfig.playerBlockDamage;
        t.cleanup(() -> industries.angelic.uraltezauber.config.GameplayConfig.playerBlockDamage = allowed);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                var world = t.world();
                mage.lookAt(t.x(0), t.y(0), t.z(5));
                industries.angelic.uraltezauber.config.GameplayConfig.playerBlockDamage = false;
                SpellCasting.castCommand(mage.entity(), SpellIds.WALL_OF_FROST);
                SpellCasting.castCommand(mage.entity(), SpellIds.PERMAFROST);
                t.check(
                    world.isAirBlock(x, y, z + 5) && world.isAirBlock(x, y + 1, z + 5),
                    "protected ground stays clear");
                industries.angelic.uraltezauber.config.GameplayConfig.playerBlockDamage = true;
                SpellCasting.castCommand(mage.entity(), SpellIds.WALL_OF_FROST);
                for (int i = 0; i < 2; i++) {
                    t.check(
                        world.getBlock(x, y + i, z + 5)
                            == industries.angelic.uraltezauber.common.block.ModBlocks.DRY_FROSTED_ICE,
                        "the wall rises two blocks on flat ground");
                }
                mage.lookAt(t.x(5), t.y(0), t.z(0));
                SpellCasting.castCommand(mage.entity(), SpellIds.PERMAFROST);
                t.check(
                    world.getBlock(x + 5, y, z) == industries.angelic.uraltezauber.common.block.ModBlocks.PERMAFROST,
                    "Permafrost covers the hit block");
                t.check(world.isAirBlock(x + 5, y, z + 1), "the basic cast leaves the adjacent block alone");
                t.setBlock(0, -1, -2, Blocks.water);
                SpellCasting.castCommand(mage.entity(), SpellIds.ICE_AGE);
                t.check(world.getBlock(x, y - 1, z - 2) == Blocks.ice, "ice is solid before the wave arrives");
            })
            .succeed();
    }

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

    @GameTest(timeout = 100, description = "A statue skips its mob's whole update, what its own onUpdate adds too")
    public static void statuesSkipTheirMobsOwnUpdate(TestContext t) {
        int[] ownUpdates = new int[1];
        net.minecraft.entity.monster.EntityIronGolem golem = t
            .spawn(world -> new net.minecraft.entity.monster.EntityIronGolem(world) {

                @Override
                public void onUpdate() {
                    super.onUpdate();
                    // As a fiery mutant zombie spawns its flames
                    ownUpdates[0]++;
                }
            }, 0, 3);
        int[] before = new int[1];
        t.sequence()
            .waitTicks(3)
            .then(() -> {
                t.check(ownUpdates[0] > 0, "the mob updates before it freezes");
                t.check(FrozenEntityState.freeze(golem, 400), "the golem freezes");
                before[0] = ownUpdates[0];
            })
            .waitTicks(10)
            .then(() -> {
                t.check(FrozenEntityState.isFrozen(golem), "still frozen");
                t.checkNear(before[0], ownUpdates[0], "updates the mob's own onUpdate ran while frozen");
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "A mob standing on a statue bobbing in water rides it, never sinking in")
    public static void floatingStatuesCarryWhatStandsOnThem(TestContext t) {
        t.fill(-2, -1, 5, 2, 4, 9, net.minecraft.init.Blocks.glass);
        t.fill(-1, 0, 6, 1, 4, 8, net.minecraft.init.Blocks.water);
        net.minecraft.entity.monster.EntityIronGolem golem = t
            .spawn(net.minecraft.entity.monster.EntityIronGolem::new, 0, 7);
        net.minecraft.entity.monster.EntityZombie rider = new net.minecraft.entity.monster.EntityZombie(t.world());
        boolean[] riding = { false };
        double[] lowest = { Double.MAX_VALUE }, highest = { -Double.MAX_VALUE };
        t.always("the zombie's feet never sink into the statue", () -> {
            if (!riding[0]) return true;
            double top = golem.boundingBox.maxY;
            lowest[0] = Math.min(lowest[0], top);
            highest[0] = Math.max(highest[0], top);
            return rider.boundingBox.minY > top - 0.02;
        });
        t.sequence()
            .waitTicks(2)
            .then(() -> t.check(FrozenEntityState.freeze(golem, 1000), "the golem freezes"))
            // Floats up to its waterline first
            .waitTicks(80)
            .then(() -> {
                rider.setLocationAndAngles(golem.posX, golem.boundingBox.maxY, golem.posZ, 0, 0);
                rider.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.moveSlowdown.id, 1000, 9));
                t.world()
                    .spawnEntityInWorld(rider);
                t.track(rider);
                riding[0] = true;
            })
            // A whole bob
            .waitTicks(115)
            .then(() -> {
                t.check(FrozenEntityState.isFrozen(golem), "still frozen");
                t.check(highest[0] - lowest[0] > 0.1, "the statue bobbed: " + (highest[0] - lowest[0]));
                t.check(
                    Math.abs(rider.boundingBox.minY - golem.boundingBox.maxY) < 0.05,
                    "the zombie still stands on top");
            })
            .succeed();
    }

    @GameTest(description = "A floating multipart statue keeps its parts' shapes and carries what stands on a part")
    public static void floatingStatuesCarryWhatStandsOnTheirParts(TestContext t) {
        t.fill(-2, -1, 5, 7, 4, 9, net.minecraft.init.Blocks.glass);
        t.fill(-1, 0, 6, 6, 4, 8, net.minecraft.init.Blocks.water);
        TailedGolem golem = t.spawn(TailedGolem::new, 0, 7);
        net.minecraft.entity.monster.EntityZombie rider = new net.minecraft.entity.monster.EntityZombie(t.world());
        boolean[] riding = { false };
        double[] lowest = { Double.MAX_VALUE }, highest = { -Double.MAX_VALUE };
        t.always("the zombie's feet never sink into the tail", () -> {
            if (!riding[0]) return true;
            double top = golem.tail.boundingBox.maxY;
            lowest[0] = Math.min(lowest[0], top);
            highest[0] = Math.max(highest[0], top);
            return rider.boundingBox.minY > top - 0.02;
        });
        t.sequence()
            .waitTicks(2)
            .then(() -> t.check(FrozenEntityState.freeze(golem, 1000), "the golem freezes"))
            .waitTicks(80)
            .then(() -> {
                AxisAlignedBB tail = golem.tail.boundingBox;
                t.checkNear(TailedGolem.LENGTH, tail.maxX - tail.minX, "the frozen tail keeps its length");
                t.checkNear(TailedGolem.BREADTH, tail.maxZ - tail.minZ, "and its breadth");
                rider.setLocationAndAngles(tail.maxX - 1, tail.maxY, golem.posZ, 0, 0);
                rider.addPotionEffect(
                    new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.moveSlowdown.id, 1000, 9));
                t.world()
                    .spawnEntityInWorld(rider);
                t.track(rider);
                riding[0] = true;
            })
            .waitTicks(115)
            .then(() -> {
                t.check(FrozenEntityState.isFrozen(golem), "still frozen");
                t.check(highest[0] - lowest[0] > 0.1, "the statue bobbed: " + (highest[0] - lowest[0]));
                t.check(
                    Math.abs(rider.boundingBox.minY - golem.tail.boundingBox.maxY) < 0.05,
                    "the zombie still stands on the tail");
            })
            .succeed();
    }

    @GameTest(description = "A multipart statue saved and loaded again takes the shape its own update gives its parts")
    public static void reloadedStatuesTakeTheirPartsShape(TestContext t) {
        LateTailGolem golem = t.spawn(LateTailGolem::new, 0, 7);
        LateTailGolem[] loaded = { null };
        t.sequence()
            .waitTicks(2)
            .then(() -> t.check(FrozenEntityState.freeze(golem, 1000), "the golem freezes"))
            .waitTicks(5)
            .then(() -> {
                // As a chunk saves it and loads it again: its parts are built anew and not saved
                net.minecraft.nbt.NBTTagCompound saved = new net.minecraft.nbt.NBTTagCompound();
                golem.writeToNBT(saved);
                golem.setDead();
                LateTailGolem copy = new LateTailGolem(t.world());
                copy.readFromNBT(saved);
                t.world()
                    .spawnEntityInWorld(copy);
                loaded[0] = t.track(copy);
            })
            .waitTicks(5)
            .then(() -> {
                LateTailGolem copy = loaded[0];
                t.check(FrozenEntityState.isFrozen(copy), "the loaded golem is still a statue");
                AxisAlignedBB tail = copy.tail.boundingBox;
                t.checkNear(copy.posX + 0.7, tail.minX, "its tail is placed beside it");
                t.checkNear(copy.posY + 2.0, tail.minY, "at its height");
                t.checkNear(TailedGolem.LENGTH, tail.maxX - tail.minX, "and keeps its length");
            })
            .succeed();
    }

    /** A golem that places its tail only in its own update, as a fish whose tail trails its path. */
    static final class LateTailGolem extends TailedGolem {

        private boolean updating;

        LateTailGolem(net.minecraft.world.World world) {
            super(world);
        }

        @Override
        public void onUpdate() {
            updating = true;
            try {
                super.onUpdate();
            } finally {
                updating = false;
            }
        }

        @Override
        void placeTail() {
            if (updating) super.placeTail();
        }
    }

    /** A golem with a long, narrow tail held as a part, placed by its own box as a big fish places its parts. */
    static class TailedGolem extends net.minecraft.entity.monster.EntityIronGolem
        implements net.minecraft.entity.IEntityMultiPart {

        static final double LENGTH = 4, BREADTH = 1;
        final net.minecraft.entity.boss.EntityDragonPart tail;

        TailedGolem(net.minecraft.world.World world) {
            super(world);
            tail = new net.minecraft.entity.boss.EntityDragonPart(this, "tail", 1, 1);
            placeTail();
        }

        @Override
        public net.minecraft.entity.Entity[] getParts() {
            return new net.minecraft.entity.Entity[] { tail };
        }

        @Override
        public net.minecraft.world.World func_82194_d() {
            return worldObj;
        }

        @Override
        public boolean attackEntityFromPart(net.minecraft.entity.boss.EntityDragonPart part, DamageSource source,
            float amount) {
            return attackEntityFrom(source, amount);
        }

        @Override
        public void setPosition(double x, double y, double z) {
            super.setPosition(x, y, z);
            placeTail();
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            placeTail();
        }

        /** Sideways from its body, its top above the waterline the golem floats at. */
        void placeTail() {
            if (tail == null) return;
            double minX = posX + 0.7, minY = posY + 2.0;
            tail.posX = minX + LENGTH / 2;
            tail.posY = minY;
            tail.posZ = posZ;
            tail.boundingBox.setBounds(minX, minY, posZ - BREADTH / 2, minX + LENGTH, minY + 0.6, posZ + BREADTH / 2);
        }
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
                    !ChanneledSpells.canForm(mage.entity(), SpellIds.FONT_OF_VITALITY),
                    "Font of Vitality is beyond a novice's outflux");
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

    @GameTest(description = "Every playable built-in spell has a channel and a valid weakest cast")
    public static void everySpellChannels(TestContext t) {
        t.sequence()
            .then(() -> {
                for (var spell : SpellDataManager.current()
                    .values()) {
                    ResourceLocation id = spell.getId();
                    if (!"uraltezauber".equals(id.getResourceDomain()) || SpellIds.NONE.equals(id)) continue;
                    ChannelProfile profile = ChanneledSpells.get(id);
                    t.check(profile != null, id + " still uses wand mana");
                    t.check(profile.cost(0) > 0 && Double.isFinite(profile.cost(0)), id + " has an invalid mana cost");
                    t.check(profile.formationTicks() > 0, id + " has no formation time");
                    for (int i = 0; i < profile.propertyCount(); i++) {
                        double base = profile.value(i, 0), top = profile.value(i, profile.topNotch());
                        t.check(
                            Double.isFinite(base) && Double.isFinite(top) && top >= base,
                            id + " invalid growth for "
                                + profile.property(i)
                                    .key());
                    }
                }
            })
            .succeed();
    }

    private static TestPlayer master(TestContext t, ResourceLocation spell) {
        TestPlayer mage = mage(t, "Master", 0, 0, spell, ModItems.MASTER_WAND);
        ItemStack stack = new WandParts(
            SpellElement.MAGIC,
            WandMaterial.PRISMATIC,
            WandMaterial.STARFIRE,
            WandMaterial.STAR).fused();
        WandItem wand = (WandItem) stack.getItem();
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 0, spell);
        mage.hold(0, stack);
        return mage;
    }

    @GameTest(description = "A trained mage with a prismatic Starfire wand strikes a ten-block circle")
    public static void masterSmite(TestContext t) {
        TestPlayer mage = master(t, SpellIds.CELESTIAL_SMITE);
        var stats = MagicStats.getOrCreate(mage.entity());
        var channel = ChanneledSpells.get(SpellIds.CELESTIAL_SMITE);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                t.check(
                    !ChanneledCasting.conducts(
                        new WandParts(
                            SpellElement.MAGIC,
                            WandMaterial.PRISMATIC,
                            WandMaterial.DIAMOND,
                            WandMaterial.GOLD).fused(),
                        stats,
                        channel,
                        6,
                        SpellElement.HEALING),
                    "an ordinary prismatic wand cannot carry the full strike");
                // Exercise the new progression even in a test world that retained a pre-upgrade config.
                double previous = MagicProgressionConfig.masterOutflux;
                try {
                    MagicProgressionConfig.masterOutflux = 900;
                    stats.practised(360);
                } finally {
                    MagicProgressionConfig.masterOutflux = previous;
                }
                t.check(stats.getOutflux() > channel.cost(6), "training can reach the sixth notch");
                var inside = t.spawn(net.minecraft.entity.monster.EntityZombie::new, 9, 6);
                var outside = t.spawn(net.minecraft.entity.monster.EntityZombie::new, -11, 6);
                mage.lookAt(t.x(0), t.y(0), t.z(6));
                launch(t, mage, SpellIds.CELESTIAL_SMITE, 6);
                t.check(inside.getHealth() < inside.getMaxHealth(), "hit nine blocks from the centre");
                t.check(outside.getHealth() == outside.getMaxHealth(), "spared beyond ten");
            })
            .succeed();
    }

    @GameTest(description = "Hailstorm accepts a horizontal surface from the wand")
    public static void masterHailstorm(TestContext t) {
        TestPlayer mage = master(t, SpellIds.HAILSTORM);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.lookAt(t.x(0), t.y(0), t.z(6));
                launch(t, mage, SpellIds.HAILSTORM, 1);
                var storms = near(t, EntityHailstorm.class);
                t.check(storms.size() == 1, "a storm forms over the ground");
                storms.get(0)
                    .setDead();
            })
            .succeed();
    }

    @GameTest(description = "Wide storms fire a volley and only the extra arrows fade soon after landing")
    public static void stormVolley(TestContext t) {
        var mage = t.player("Storm", -10, -10);
        var owner = OwnerIdentity.of(mage.entity());
        t.sequence()
            .then(() -> {
                // Tick each storm just once, then let the world handle flight, impact and expiry.
                var rain = new EntityArrowRain(t.world());
                rain.initialize(owner, t.x(0), t.y(2), t.z(-5), 120, 6, 7, 0);
                rain.onUpdate();
                var hail = new EntityHailstorm(t.world());
                hail.initialize(owner, t.x(0), t.y(2), t.z(-5), 120, 6, 4, 0);
                hail.onUpdate();
                var arrows = near(t, EntityRainArrow.class);
                var shards = near(t, EntityIceShard.class);
                t.check(arrows.size() == 4 && shards.size() == 4, "each storm fires four shots");
                for (var arrow : arrows) {
                    t.track(arrow);
                    t.check(
                        owner.getId()
                            .equals(arrow.getSpellOwnerId()),
                        "arrow keeps its owner");
                    t.checkNear(7, arrow.getDamage(), "arrow damage");
                    t.checkNear(1, arrow.motionZ, "arrow heading");
                }
                for (var shard : shards) {
                    t.track(shard);
                    t.check(
                        owner.getId()
                            .equals(shard.getSpellOwnerId()),
                        "shard keeps its owner");
                    t.checkNear(4, shard.getSpellDamage(), "shard damage");
                    t.checkNear(1, shard.motionZ, "shard heading");
                }
            })
            .waitTicks(60)
            .then(() -> t.check(near(t, EntityRainArrow.class).size() == 1, "only the usual arrow remains"))
            .succeed();
    }

    @GameTest(description = "Fire Breath reports the held dial strength to observers only for that spell")
    public static void masterBreath(TestContext t) {
        TestPlayer mage = master(t, SpellIds.FIRE_BREATH);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandShapes.remember(wand, SpellIds.FIRE_BREATH, 6);
                t.check(
                    SpellCasting.beginHeldWandCast(mage.entity(), wand)
                        .isSuccess(),
                    "breathing fire");
                t.check(SpellCasting.rayScale(mage.entity(), SpellIds.FIRE_BREATH) > 2, "strong breath opens wider");
                t.check(SpellCasting.rayScale(mage.entity(), SpellIds.FLAME_RAY) == 1, "unrelated rays are unaffected");
                SpellCasting.stopContinuousHeldItem(mage.entity());
                mage.entity()
                    .clearItemInUse();
                t.check(SpellCasting.rayScale(mage.entity(), SpellIds.FIRE_BREATH) == 1, "no lingering scale");
            })
            .succeed();
    }

    @GameTest(description = "Charging Boulder increases its collision diameter as well as its damage")
    public static void masterBoulder(TestContext t) {
        TestPlayer mage = master(t, SpellIds.BOULDER);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.BOULDER, 5);
                var rock = near(t, EntitySpellBoulder.class).get(0);
                t.check(rock.getRadius() > 3 && rock.width > 6, "the wider rock has a matching hitbox");
                rock.setDead();
            })
            .succeed();
    }

    @GameTest(description = "A strong Phoenix cast summons a single tougher bird")
    public static void masterPhoenix(TestContext t) {
        TestPlayer mage = master(t, SpellIds.SUMMON_PHOENIX);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SUMMON_PHOENIX, 4);
                var birds = near(t, EntityPhoenix.class);
                t.check(
                    birds.size() == 1 && birds.get(0)
                        .getHealth() > 60,
                    "one phoenix with over twice the health");
            })
            .succeed();
    }

    @GameTest(description = "A charged zombie swarm gains both numbers and strength")
    public static void masterUndead(TestContext t) {
        TestPlayer mage = master(t, SpellIds.SUMMON_ZOMBIE);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SUMMON_ZOMBIE, 4);
                var zombies = near(t, industries.angelic.uraltezauber.common.entity.EntityZombieMinion.class);
                t.check(zombies.size() == 2, "two zombies four notches up");
                t.check(
                    zombies.stream()
                        .allMatch(
                            zombie -> zombie.getMaxHealth() > 20
                                && zombie.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage)
                                    .getBaseValue() > 3),
                    "both zombies gain attack and health");
            })
            .succeed();
    }

    @GameTest(description = "Silverfish hatched after a kill share their swarm's upkeep and dismissal")
    public static void masterSwarm(TestContext t) {
        TestPlayer mage = mage(t, "Swarm", 0, 0, SpellIds.SILVERFISH_SWARM, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SILVERFISH_SWARM, 0);
                List<EntitySilverfishMinion> swarm = near(t, EntitySilverfishMinion.class);
                t.check(swarm.size() == 20, "the initial swarm");
                var victim = t.spawn(net.minecraft.entity.monster.EntityZombie::new, 6, 0);
                victim.setHealth(.1F);
                t.check(
                    swarm.get(0)
                        .attackEntityAsMob(victim) && !victim.isEntityAlive(),
                    "the swarm killed its prey");
            })
            .waitTicks(45)
            .then(() -> {
                t.check(
                    near(t, EntitySilverfishMinion.class).stream()
                        .anyMatch(fish -> fish.getGeneration() == 2),
                    "the second generation stayed while the swarm was sustained");
                dispel(t, mage);
            })
            .waitTicks(25)
            .then(() -> t.check(near(t, EntitySilverfishMinion.class).isEmpty(), "all generations left together"))
            .succeed();
    }

    @GameTest(description = "A stronger Slow Time draws from the mage and slows time within a nearly fixed bubble")
    public static void masterTimeBubble(TestContext t) {
        TestPlayer mage = mage(t, "Clock", 0, 0, SpellIds.SLOW_TIME, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SLOW_TIME, 1);
                t.checkNear(
                    1000 - ChanneledSpells.get(SpellIds.SLOW_TIME)
                        .cost(1),
                    stats.getReserve(),
                    "paid the dial");
                t.check(mana(mage) == 0, "wand remains empty");
                List<EntityTimeBubble> fields = near(t, EntityTimeBubble.class);
                t.check(fields.size() == 1, "one bubble");
                EntityTimeBubble field = fields.get(0);
                t.check(
                    field.getRadius() > 8 && field.getRadius() <= 9 && field.getLifetime() == 300,
                    "a small change in reach");
                t.check(field.interval() == 10, "one tick in ten instead of one in six");
                field.setDead();
            })
            .succeed();
    }

    @GameTest(description = "Speed Time increases the number of ticks in the field")
    public static void masterSpeedTime(TestContext t) {
        TestPlayer mage = mage(t, "Fast", 0, 0, SpellIds.SPEED_TIME, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SPEED_TIME, 1);
                var field = near(t, EntityTimeBubble.class).get(0);
                t.check(field.extraTicks() == 2 && field.getLifetime() == 300, "three ticks instead of two");
                field.setDead();
            })
            .succeed();
    }

    @GameTest(description = "Font of Vitality sustains both blessings and dismisses them together")
    public static void masterVitality(TestContext t) {
        TestPlayer mage = mage(t, "Vital", 0, 0, SpellIds.FONT_OF_VITALITY, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(500);
                stats.setCapacity(500);
                stats.setReserve(500);
                stats.setInflux(0);
                launch(t, mage, SpellIds.FONT_OF_VITALITY, 4);
                for (var potion : new net.minecraft.potion.Potion[] { net.minecraft.potion.Potion.field_76444_x,
                    net.minecraft.potion.Potion.regeneration }) {
                    var effect = mage.entity()
                        .getActivePotionEffect(potion);
                    t.check(
                        effect != null && effect.getAmplifier() > 1 && effect.getDuration() > 1200,
                        "sustained " + potion.getName());
                }
            })
            .waitTicks(23)
            .then(() -> {
                var profile = ChanneledSpells.get(SpellIds.FONT_OF_VITALITY);
                t.check(stats.getReserve() <= 500 - profile.cost(4) - profile.upkeep(4) + 1, "the pair draws upkeep");
                dispel(t, mage);
                t.check(
                    !mage.entity()
                        .isPotionActive(net.minecraft.potion.Potion.field_76444_x)
                        && !mage.entity()
                            .isPotionActive(net.minecraft.potion.Potion.regeneration),
                    "both effects ended");
            })
            .succeed();
    }

    @GameTest(description = "Master holds require a capable wand and mage even before their first effect tick")
    public static void masterHoldRequirements(TestContext t) {
        TestPlayer mage = mage(t, "Initiate", 0, 0, SpellIds.FLIGHT, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ItemStack novice = new ItemStack(ModItems.NOVICE_WAND);
        ItemStack grand = new WandParts(SpellElement.MAGIC, WandMaterial.GRAND, WandMaterial.DIAMOND, WandMaterial.IRON)
            .fused();
        ItemStack wand = mage.entity()
            .getHeldItem();
        WandItem item = (WandItem) wand.getItem();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                for (ResourceLocation id : new ResourceLocation[] { SpellIds.FLIGHT, SpellIds.FIRE_BREATH,
                    SpellIds.LIGHTNING_WEB, SpellIds.WALL_OF_FROST }) {
                    ChannelProfile channel = ChanneledSpells.get(id);
                    SpellElement element = SpellDataManager.current()
                        .require(id)
                        .getElement();
                    double rate = id.equals(SpellIds.FLIGHT) ? 16 : 24;
                    double flux = channel.requiredFlux(0);
                    t.check(channel.formationTicks() == 20 && channel.cost(0) == rate, id + " changed held rate");
                    t.check(channel.requiredFlux(1) == flux * 1.25, id + " dial did not scale flux");
                    t.check(ChanneledCasting.conducts(grand, stats, channel, 0, element), id + " needs a rarer rod");
                    t.check(!ChanneledCasting.conducts(novice, stats, channel, 0, element), id + " bound to novice");
                    WandData.setSpell(wand, item.getManaCapacity(wand), item.getSpellSlotCount(wand), 0, id);
                    stats.practised(0);
                    double reserve = stats.getReserve();
                    t.check(
                        SpellCasting.beginHeldWandCast(mage.entity(), wand) == SpellCastResult.INSUFFICIENT_OUTFLUX,
                        id + " accepted a fresh mage");
                    t.check(stats.getReserve() == reserve, id + " charged a refused cast");
                    stats.setOutflux(flux - 1);
                    t.check(!stats.canChannel(channel, 0, element), id + " accepted insufficient flux");
                    stats.setOutflux(flux);
                    t.check(stats.canChannel(channel, 0, element), id + " refused its minimum flux");
                    t.check(!stats.canChannel(channel, 1, element), id + " ignored the dial");
                    stats.setReserve(rate / 40);
                    t.check(
                        SpellCasting.beginHeldWandCast(mage.entity(), wand) == SpellCastResult.INSUFFICIENT_RESERVE,
                        id + " accepted less than one tick");
                    stats.setReserve(rate / 20);
                    t.check(
                        SpellCasting.beginHeldWandCast(mage.entity(), wand)
                            .isSuccess(),
                        id + " refused a single tick");
                    t.check(stats.getReserve() == rate / 20, id + " charged before the first tick");
                    SpellCasting.stopContinuousHeldItem(mage.entity());
                    mage.entity()
                        .clearItemInUse();
                }
            })
            .succeed();
    }

    @GameTest(description = "Flight needs 120 flux at step one but spends just one mana per tick from the start")
    public static void masterFlight(TestContext t) {
        TestPlayer mage = mage(t, "Flyer", 0, 0, SpellIds.FLIGHT, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double[] released = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflux(120);
                stats.setReserve(20);
                stats.setInflux(0);
                var wand = mage.entity()
                    .getHeldItem();
                WandShapes.remember(wand, SpellIds.FLIGHT, 1);
                t.check(
                    SpellCasting.beginHeldWandCast(mage.entity(), wand)
                        .isSuccess(),
                    "flight started");
                SpellCasting.tickHeldWandCast(mage.entity(), wand);
                t.check(Math.abs(stats.getReserve() - 19) < 1e-6, "first tick costs one mana");
            })
            .waitTicks(10)
            .then(() -> {
                t.check(
                    Math.abs(stats.getReserve() - 9) < 1.1,
                    "ten more ticks at 20 mana per second, reserve " + stats.getReserve());
                mage.entity()
                    .stopUsingItem();
                released[0] = stats.getReserve();
            })
            .waitTicks(8)
            .then(() -> t.check(stats.getReserve() >= released[0] - 1e-6, "no drain after release"))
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

    @GameTest(
        description = "Agility from its data: Speed I at its weakest, Speed II a doubling on, kept while paid for")
    public static void agilityRisesALevelWithEachDoubling(TestContext t) {
        TestPlayer mage = apprentice(t, "Agile", SpellIds.AGILITY, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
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
                t.check(speed != null && speed.getDuration() > 600, "sustained, it lasts while paid for, got " + speed);
                t.check(jump != null && jump.getAmplifier() == 1, "Jump Boost stays II, got " + jump);
                mage.entity()
                    .clearActivePotions();
                launch(t, mage, SpellIds.AGILITY, 4);
                speed = mage.entity()
                    .getActivePotionEffect(net.minecraft.potion.Potion.moveSpeed);
                t.check(speed != null && speed.getAmplifier() == 1, "Speed II four notches up, got " + speed);
                t.check(speed != null && speed.getDuration() > 600, "sustained, however far the dial, got " + speed);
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

    @GameTest(description = "More mana empowers one snow golem")
    public static void snowGolemGainsHealthAndPower(TestContext t) {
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
                float health = golems(t).get(0)
                    .getMaxHealth();
                launch(t, mage, SpellIds.SUMMON_SNOW_GOLEM, 4);
                var summons = golems(t);
                t.check(summons.size() == 2, "one more golem for the second cast");
                t.check(
                    summons.stream()
                        .anyMatch(
                            golem -> golem.getHealth() > health
                                && golem.getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage)
                                    .getAttributeValue() > 1),
                    "stronger snowballs and more health");
            })
            .succeed();
    }

    @GameTest(description = "Summon Blaze calls one blaze at its weakest, two four notches up, kept while paid for")
    public static void blazesComeOneMoreADoubling(TestContext t) {
        TestPlayer mage = mage(t, "Blazer", 0, 0, SpellIds.SUMMON_BLAZE, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.SUMMON_BLAZE, 0);
                var blazes = near(t, industries.angelic.uraltezauber.common.entity.EntityBlazeMinion.class);
                t.check(blazes.size() == 1, "one blaze at the weakest, found " + blazes.size());
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.holds(
                        mage.entity()
                            .getUniqueID(),
                        blazes.get(0)),
                    "the blaze is kept by its sustained cast");
                // Turning the dial casts a new group in place of the old
                launch(t, mage, SpellIds.SUMMON_BLAZE, 4);
            })
            .waitTicks(25)
            .then(() -> {
                var blazes = near(t, industries.angelic.uraltezauber.common.entity.EntityBlazeMinion.class);
                t.check(blazes.size() == 2, "two four notches up, in place of the one, found " + blazes.size());
                dispel(t, mage);
            })
            .waitTicks(25)
            .then(
                () -> t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityBlazeMinion.class).isEmpty(),
                    "a sneaking cast sends them away"))
            .succeed();
    }

    @GameTest(description = "A channelled Withering Totem drains more targets, and harder, four notches up")
    public static void witheringTotemGrowsItsTargetsAndDamage(TestContext t) {
        TestPlayer mage = mage(t, "Totem", 0, 0, SpellIds.WITHERING_TOTEM, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.WITHERING_TOTEM, 0);
                var totems = near(t, industries.angelic.uraltezauber.common.entity.EntitySpellTotem.class);
                t.check(totems.size() == 1, "one totem, found " + totems.size());
                t.check(
                    totems.get(0)
                        .getMaxTargets() == 1,
                    "one target at the weakest");
                t.checkNear(
                    1,
                    totems.get(0)
                        .getPower(),
                    "damage at the weakest");
                totems.get(0)
                    .setDead();
            })
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.WITHERING_TOTEM, 4);
                var totems = near(t, industries.angelic.uraltezauber.common.entity.EntitySpellTotem.class);
                t.check(totems.size() == 1, "one totem, found " + totems.size());
                t.check(
                    totems.get(0)
                        .getMaxTargets() == 2,
                    "two targets four notches up, got " + totems.get(0)
                        .getMaxTargets());
                // 2 damage for each of the 1.29 doublings
                t.check(
                    totems.get(0)
                        .getPower() > 3.5F,
                    "harder four notches up, got " + totems.get(0)
                        .getPower());
            })
            .succeed();
    }

    @GameTest(description = "A channelled Blizzard hurts more, and wider, four notches up")
    public static void blizzardGrowsItsDamageAndRadius(TestContext t) {
        TestPlayer mage = mage(t, "Blizzard", 0, 0, SpellIds.BLIZZARD, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.BLIZZARD, 0);
                var blizzards = near(t, industries.angelic.uraltezauber.common.entity.EntityBlizzard.class);
                t.check(blizzards.size() == 1, "one blizzard, found " + blizzards.size());
                t.checkNear(
                    1,
                    blizzards.get(0)
                        .getDamage(),
                    "damage at the weakest");
                t.checkNear(
                    3,
                    blizzards.get(0)
                        .getEffectRadius(),
                    "radius at the weakest");
                blizzards.get(0)
                    .setDead();
            })
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.BLIZZARD, 4);
                var blizzards = near(t, industries.angelic.uraltezauber.common.entity.EntityBlizzard.class);
                t.check(blizzards.size() == 1, "one blizzard, found " + blizzards.size());
                t.check(
                    blizzards.get(0)
                        .getDamage() > 3.5F,
                    "harder four notches up, got " + blizzards.get(0)
                        .getDamage());
                // Radii grow along the eased curve: 3 x (1 + 0.5 x doublings^0.75)
                double doublings = industries.angelic.uraltezauber.common.magic.ChannelProfile.doublings(4);
                t.checkNear(
                    3 * (1 + MagicConfig.radiusGrowthShare * Math.pow(doublings, MagicConfig.easedGrowthExponent)),
                    blizzards.get(0)
                        .getEffectRadius(),
                    "wider four notches up along the radius curve");
            })
            .succeed();
    }

    @GameTest(description = "Conjure Armour clothes its caster, and a sneaking cast dismisses it for nothing")
    public static void conjuredArmourIsDismissedForNothing(TestContext t) {
        TestPlayer mage = mage(t, "Armoured", 0, 0, SpellIds.CONJURE_ARMOUR, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ItemStack[] armour = mage.entity().inventory.armorInventory;
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 0);
                t.check(
                    armour[2] != null && armour[2].getItem() == ModItems.SPECTRAL_CHESTPLATE,
                    "a conjured chestplate, got " + armour[2]);
                double reserve = stats.getReserve();
                mage.entity()
                    .setSneaking(true);
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 0);
                mage.entity()
                    .setSneaking(false);
                t.checkNear(reserve, stats.getReserve(), "the reserve after dismissing");
            })
            .waitTicks(12)
            .then(() -> t.check(armour[2] == null, "the chestplate fades, got " + armour[2]))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "A channelled Ring of Fire stands while its caster pays a tenth of its mana a second, until let go")
    public static void ringOfFireStandsWhileItsUpkeepIsPaid(TestContext t) {
        TestPlayer mage = mage(t, "Ring", 0, 0, SpellIds.RING_OF_FIRE, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double[] reserve = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.RING_OF_FIRE, 0);
                var rings = near(t, industries.angelic.uraltezauber.common.entity.EntityRingOfFire.class);
                t.check(rings.size() == 1, "one ring, found " + rings.size());
                t.check(
                    rings.get(0)
                        .isSustainedCast()
                        && rings.get(0)
                            .getLifetime() > 600,
                    "it stands past the 30 seconds it would last uncast, lifetime " + rings.get(0)
                        .getLifetime());
                reserve[0] = stats.getReserve();
            })
            // Two upkeeps: a tenth of its 48 mana each second
            .waitTicks(45)
            .then(() -> {
                double drawn = reserve[0] - stats.getReserve();
                t.check(Math.abs(drawn - 2 * 4.8) < 0.2, "two seconds draw 9.6 mana, drew " + drawn);
                dispelLooked(
                    t,
                    mage,
                    near(t, industries.angelic.uraltezauber.common.entity.EntityRingOfFire.class).get(0));
            })
            .waitTicks(15)
            .then(
                () -> t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityRingOfFire.class).isEmpty(),
                    "looking at it lets it go"))
            .succeed();
    }

    @GameTest(timeout = 200, description = "A sustained Healing Aura fades once its caster has no mana left for it")
    public static void healingAuraFadesWhenTheReserveRunsDry(TestContext t) {
        TestPlayer mage = mage(t, "Aura", 0, 0, SpellIds.HEALING_AURA, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.HEALING_AURA, 0);
                t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityHealingAura.class).size() == 1,
                    "an aura stands");
                stats.setReserve(0);
            })
            .waitTicks(40)
            .then(
                () -> t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityHealingAura.class).isEmpty(),
                    "with nothing to pay its upkeep, it fades"))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "A channelled Frost Barrier's whole wall is one sustained cast, with one upkeep")
    public static void frostBarrierIsOneSustainedCast(TestContext t) {
        TestPlayer mage = mage(t, "Wall", 0, 0, SpellIds.FROST_BARRIER, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.FROST_BARRIER, 0);
                var pieces = near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class);
                t.check(pieces.size() == 3, "three pieces at the weakest, found " + pieces.size());
                for (var piece : pieces) {
                    t.check(piece.isSustainedCast(), "every piece is sustained");
                    // A float can't count half a tick against a sustained lifetime, and the wall then never rises
                    t.checkNear(0.5, piece.age(0.5F) - piece.age(0), "its age counts the partial tick");
                    t.check(piece.age(0) < 2, "it has only just been raised, at " + piece.age(0));
                }
                var active = industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                    mage.entity()
                        .getUniqueID());
                t.check(active.size() == 1, "one sustained cast, found " + active.size());
                t.checkNear(3, active.get(0).upkeep, "a tenth of its 30 mana a second");
                dispelLooked(t, mage, pieces.get(1));
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                        mage.entity()
                            .getUniqueID())
                        .isEmpty(),
                    "looking at one piece lets the whole wall go");
            })
            // It sinks as it rose, the middle first, each piece over a second
            .waitTicks(35)
            .then(
                () -> t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class).isEmpty(),
                    "every piece fades"))
            .succeed();
    }

    @GameTest(timeout = 200, description = "A recast that fails leaves the spell standing; one that works replaces it")
    public static void aFailedRecastLeavesTheSpellStanding(TestContext t) {
        TestPlayer mage = mage(t, "Recast", 0, 0, SpellIds.FROST_BARRIER, ModItems.MASTER_WAND);
        var old = new java.util.ArrayList<industries.angelic.uraltezauber.common.entity.EntityIceBarrier>();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.FROST_BARRIER, 0);
                old.addAll(near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class));
                t.check(!old.isEmpty(), "a wall rises");
                // Off the ground, a Frost Barrier can't be cast
                mage.entity().onGround = false;
                clearCooldown(mage);
                SpellCastResult airborne = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FROST_BARRIER,
                    0,
                    ChanneledCasting.Action.TAP);
                t.check(!airborne.isSuccess(), "in the air it fails, got " + airborne);
                for (var piece : old) t.check(piece.isSustainedCast(), "and the old wall stands");
                mage.entity().onGround = true;
                clearCooldown(mage);
                tap(t, mage);
                for (var piece : old) t.check(!piece.isSustainedCast(), "a recast that works lets the old wall go");
                var fresh = near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class);
                fresh.removeIf(piece -> !piece.isSustainedCast());
                t.check(!fresh.isEmpty(), "and raises a new one in its place, found " + fresh.size());
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "An arrow breaks on a sustained wall, costing one blow, not one a tick")
    public static void anArrowBreaksOnTheFrostBarrier(TestContext t) {
        TestPlayer mage = mage(t, "Archery", 0, 0, SpellIds.FROST_BARRIER, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.projectile.EntityArrow[] arrow = new net.minecraft.entity.projectile.EntityArrow[1];
        double[] before = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.FROST_BARRIER, 0);
            })
            .waitTicks(15)
            .then(() -> {
                var middle = near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class).stream()
                    .min(java.util.Comparator.comparingDouble(piece -> piece.getDistanceSqToEntity(mage.entity())))
                    .orElse(null);
                t.check(middle != null, "the wall stands");
                double dx = middle.posX - mage.entity().posX, dz = middle.posZ - mage.entity().posZ,
                    length = Math.sqrt(dx * dx + dz * dz);
                // From four blocks beyond the wall, flying back at it, shot by a stranger
                net.minecraft.entity.monster.EntityZombie archer = new net.minecraft.entity.monster.EntityZombie(
                    t.world());
                archer.setPosition(middle.posX + dx / length * 6, middle.posY, middle.posZ + dz / length * 6);
                arrow[0] = new net.minecraft.entity.projectile.EntityArrow(
                    t.world(),
                    middle.posX + dx / length * 4,
                    middle.posY + 0.8,
                    middle.posZ + dz / length * 4);
                arrow[0].shootingEntity = archer;
                arrow[0].motionX = -dx / length * 1.5;
                arrow[0].motionZ = -dz / length * 1.5;
                arrow[0].setDamage(2);
                t.track(arrow[0]);
                t.world()
                    .spawnEntityInWorld(arrow[0]);
            })
            .waitUntil("the arrow strikes the wall", () -> "frost barrier hit".equals(stats.getLastDrawLabel()), 60)
            .then(() -> before[0] = stats.getReserve())
            // Striking again each tick, it would cost a blow a tick; at most an upkeep may come in between
            .waitTicks(10)
            .then(() -> {
                double paid = before[0] - stats.getReserve();
                t.check(arrow[0].isDead, "the arrow breaks on the wall");
                t.check(paid < 4, "after its one blow it strikes no more, paid " + paid + " since");
            })
            .succeed();
    }

    @GameTest(timeout = 300, description = "A zombie after the caster, pressed against a sustained wall, strikes it")
    public static void aZombieStrikesTheFrostBarrier(TestContext t) {
        TestPlayer mage = mage(t, "Behind", 0, 0, SpellIds.FROST_BARRIER, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie[] zombie = new net.minecraft.entity.monster.EntityZombie[1];
        double[] before = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.FROST_BARRIER, 0);
            })
            // Risen, so that it stands in the way
            .waitTicks(15)
            .then(() -> {
                var middle = near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class).stream()
                    .min(java.util.Comparator.comparingDouble(piece -> piece.getDistanceSqToEntity(mage.entity())))
                    .orElse(null);
                t.check(middle != null, "the wall stands");
                // Just beyond the middle piece, coming for the mage through it
                double dx = middle.posX - mage.entity().posX, dz = middle.posZ - mage.entity().posZ,
                    length = Math.sqrt(dx * dx + dz * dz);
                zombie[0] = new net.minecraft.entity.monster.EntityZombie(t.world());
                zombie[0].setPosition(middle.posX + dx / length * 0.8, middle.posY, middle.posZ + dz / length * 0.8);
                t.world()
                    .spawnEntityInWorld(zombie[0]);
                t.cleanup(zombie[0]::setDead);
                zombie[0].setAttackTarget(mage.entity());
                before[0] = stats.getReserve();
            })
            .waitUntil("the zombie strikes the wall", () -> {
                zombie[0].extinguish();
                return "frost barrier hit".equals(stats.getLastDrawLabel());
            }, 200)
            .then(() -> {
                t.check(stats.getReserve() < before[0], "its strike costs the caster mana");
                t.check(mage.health() == 20, "and never reaches the mage, health " + mage.health());
            })
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "A channelled Light Sword stays while paid for, and a sneaking cast dismisses it")
    public static void lightSwordStaysWhilePaidFor(TestContext t) {
        TestPlayer mage = mage(t, "Sword", 0, 0, SpellIds.CONJURE_SWORD, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity().inventory.setInventorySlotContents(1, null);
                launch(t, mage, SpellIds.CONJURE_SWORD, 0);
                t.check(sword(mage) != null, "a Light Sword is conjured");
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedParts.isSustainedItem(sword(mage)),
                    "it lasts while paid for");
            })
            .waitTicks(12)
            .then(() -> {
                ItemStack stack = sword(mage);
                int duration = industries.angelic.uraltezauber.api.item.ConjuredItemData
                    .getDuration(stack, industries.angelic.uraltezauber.common.item.ItemSpectralSword.DEFAULT_LIFETIME);
                int consumed = industries.angelic.uraltezauber.api.item.ConjuredItemData.getConsumedLifetime(
                    stack,
                    t.world()
                        .getTotalWorldTime(),
                    industries.angelic.uraltezauber.common.item.ItemSpectralSword.DEFAULT_LIFETIME);
                // Stuck at none consumed, it would show its first conjuring frame, a sliver, for good
                t.check(
                    industries.angelic.uraltezauber.api.item.ConjuredItemData.getAnimationFrame(
                        consumed,
                        duration,
                        industries.angelic.uraltezauber.common.item.ItemSpectralSword.TRANSITION_TICKS) < 0,
                    "it has finished forming, " + consumed + " ticks in");
                t.check(
                    !industries.angelic.uraltezauber.api.item.ConjuredItemData.showsTimer(stack),
                    "and shows no timer");
                dispel(t, mage);
            })
            .waitTicks(15)
            .then(() -> t.check(sword(mage) == null, "a sneaking cast dismisses it"))
            .succeed();
    }

    @GameTest(timeout = 200, description = "A Light Sword cast with more mana is more potent")
    public static void lightSwordGrowsWithTheMana(TestContext t) {
        TestPlayer mage = mage(t, "Blade", 0, 0, SpellIds.CONJURE_SWORD, ModItems.MASTER_WAND);
        double[] weakest = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity().inventory.setInventorySlotContents(1, null);
                launch(t, mage, SpellIds.CONJURE_SWORD, 0);
                weakest[0] = industries.angelic.uraltezauber.api.item.ConjuredItemData.getPotency(sword(mage));
                dispel(t, mage);
            })
            .waitTicks(15)
            .then(() -> {
                t.check(sword(mage) == null, "the first sword is gone");
                clearCooldown(mage);
                launch(t, mage, SpellIds.CONJURE_SWORD, 8);
                double grown = industries.angelic.uraltezauber.api.item.ConjuredItemData.getPotency(sword(mage));
                t.check(grown > weakest[0] * 1.3, "eight notches up, " + grown + " against " + weakest[0]);
                // No cap: its damage grows along the eased curve
                var sword = industries.angelic.uraltezauber.common.magic.ChanneledSpells.get(SpellIds.CONJURE_SWORD);
                t.checkNear(weakest[0] * sword.value(0, 8) / sword.value(0, 0), grown, "along the eased curve");
            })
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "Casting a standing Light Sword or Armour again replaces it with the new one")
    public static void recastingConjuredItemsReplacesThem(TestContext t) {
        TestPlayer mage = mage(t, "Reforged", 0, 0, SpellIds.CONJURE_SWORD, ModItems.MASTER_WAND);
        double[] weakest = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity().inventory.setInventorySlotContents(1, null);
                launch(t, mage, SpellIds.CONJURE_SWORD, 0);
                weakest[0] = industries.angelic.uraltezauber.api.item.ConjuredItemData.getPotency(sword(mage));
                // Turned up, the recast replaces the standing sword rather than failing beside it
                launch(t, mage, SpellIds.CONJURE_SWORD, 8);
                int swords = 0;
                for (ItemStack stack : mage.entity().inventory.mainInventory)
                    if (stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD) swords++;
                t.check(swords == 1, "one sword, found " + swords);
                t.check(
                    industries.angelic.uraltezauber.api.item.ConjuredItemData.getPotency(sword(mage)) > weakest[0],
                    "and it is the stronger one");
                // Armour too, though all four slots are taken by the standing set
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandItem item = (WandItem) wand.getItem();
                WandData.setSpell(
                    wand,
                    item.getManaCapacity(wand),
                    item.getSpellSlotCount(wand),
                    0,
                    SpellIds.CONJURE_ARMOUR);
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 0);
                ItemStack first = mage.entity().inventory.armorInventory[3];
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 4);
                ItemStack second = mage.entity().inventory.armorInventory[3];
                t.check(second != null && second != first, "the armour is replaced too");
            })
            .succeed();
    }

    @GameTest(
        description = "A ray with nothing in its line is refused before any mana is drawn; one striking a target costs")
    public static void raysAtNothingAreRefusedForFree(TestContext t) {
        TestPlayer mage = mage(t, "Aimless", 0, 0, SpellIds.ARC, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(4), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                // At the open sky
                mage.entity().rotationPitch = -90;
                mage.entity().prevRotationPitch = -90;
                double before = stats.getReserve();
                SpellCastResult result = ChanneledCasting
                    .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.ARC, 0, ChanneledCasting.Action.LAUNCH);
                t.check(result == SpellCastResult.FAILED, "at nothing it fails, got " + result);
                t.checkNear(before, stats.getReserve(), "and draws nothing");
                mage.lookAt(zombie);
                launch(t, mage, SpellIds.ARC, 0);
                t.check(stats.getReserve() < before, "at the zombie it casts and costs");
            })
            .succeed();
    }

    private static void choose(TestPlayer mage, ResourceLocation spell) {
        ItemStack stack = mage.entity()
            .getHeldItem();
        WandItem wand = (WandItem) stack.getItem();
        WandData.setSpell(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), 0, spell);
        PlayerSpellData.getOrCreate(mage.entity())
            .discover(spell);
    }

    private static void refusedForFree(TestContext t, TestPlayer mage, ResourceLocation spell) {
        choose(mage, spell);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        double mana = stats.getReserve(), stamina = stats.getStamina();
        var profile = ChanneledSpells.get(spell);
        SpellCastResult result = profile.continuous()
            ? ChanneledCasting.beginHold(
                mage.entity(),
                CastingHand.MAIN_HAND,
                mage.entity()
                    .getHeldItem(),
                SpellDataManager.current()
                    .get(spell),
                profile,
                0)
            : ChanneledCasting.request(mage.entity(), CastingHand.MAIN_HAND, spell, 0, ChanneledCasting.Action.LAUNCH);
        t.check(result == SpellCastResult.FAILED, spell + " should refuse this target, got " + result);
        t.checkNear(mana, stats.getReserve(), spell + " must leave the reserve alone");
        t.checkNear(stamina, stats.getStamina(), spell + " must leave stamina alone");
    }

    @GameTest(description = "Empty targets and landing sites are checked before charging the wand")
    public static void castingNeedsATargetBeforeDrawing(TestContext t) {
        TestPlayer mage = mage(t, "Aim", 0, 0, SpellIds.METEOR, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity().rotationPitch = mage.entity().prevRotationPitch = -90;
                refusedForFree(t, mage, SpellIds.METEOR);
                refusedForFree(t, mage, SpellIds.LIGHTNING_HAMMER);
                refusedForFree(t, mage, SpellIds.ARROW_RAIN);
                refusedForFree(t, mage, SpellIds.STORMCLOUD);
                refusedForFree(t, mage, SpellIds.RESURRECTION);
                refusedForFree(t, mage, SpellIds.GUARDIAN_BEAM);
                refusedForFree(t, mage, SpellIds.GREATER_TELEKINESIS);
                t.fill(-1, 4, -1, 5, 4, 1, Blocks.stone);
                mage.lookAt(t.x(3), t.y(0), t.z(0));
                refusedForFree(t, mage, SpellIds.THUNDERSTORM);
                refusedForFree(t, mage, SpellIds.METEOR);
                refusedForFree(t, mage, SpellIds.LIGHTNING_HAMMER);
                t.setBlock(0, -1, 0, Blocks.air);
                refusedForFree(t, mage, SpellIds.EARTHQUAKE);
                t.setBlock(0, -1, 0, Blocks.stone);
                t.fill(-1, 4, -1, 5, 4, 1, Blocks.air);
                choose(mage, SpellIds.ARROW_RAIN);
                launch(t, mage, SpellIds.ARROW_RAIN, 0);
                refusedForFree(t, mage, SpellIds.ARROW_RAIN);
            })
            .succeed();
    }

    @GameTest(description = "An overlapping area costs nothing, but the caster may replace a sustained aura")
    public static void castingOverlappingAreas(TestContext t) {
        TestPlayer mage = mage(t, "First", 0, 0, SpellIds.HEALING_AURA, ModItems.MASTER_WAND);
        TestPlayer other = mage(t, "Second", 0, 1, SpellIds.HEALING_AURA, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                plenty(other);
                launch(t, mage, SpellIds.HEALING_AURA, 0);
                refusedForFree(t, other, SpellIds.HEALING_AURA);
                clearCooldown(mage);
                launch(t, mage, SpellIds.HEALING_AURA, 0);
                mage.lookAt(t.x(4), t.y(0), t.z(0));
                for (ResourceLocation spell : new ResourceLocation[] { SpellIds.HAILSTORM,
                    SpellIds.ZOMBIE_APOCALYPSE }) {
                    choose(mage, spell);
                    launch(t, mage, spell, 0);
                    refusedForFree(t, mage, spell);
                }
            })
            .succeed();
    }

    @GameTest(description = "Invisibility and Transience can be dismissed separately, in either order")
    public static void castingSharedInvisibility(TestContext t) {
        TestPlayer mage = mage(t, "Veil", 0, 0, SpellIds.INVISIBILITY, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                for (ResourceLocation first : new ResourceLocation[] { SpellIds.INVISIBILITY, SpellIds.TRANSIENCE }) {
                    ResourceLocation second = first.equals(SpellIds.INVISIBILITY) ? SpellIds.TRANSIENCE
                        : SpellIds.INVISIBILITY;
                    choose(mage, SpellIds.INVISIBILITY);
                    launch(t, mage, SpellIds.INVISIBILITY, 0);
                    choose(mage, SpellIds.TRANSIENCE);
                    launch(t, mage, SpellIds.TRANSIENCE, 0);
                    choose(mage, second);
                    double before = MagicStats.getOrCreate(mage.entity())
                        .getReserve();
                    dispel(t, mage);
                    t.check(
                        mage.entity()
                            .isPotionActive(net.minecraft.potion.Potion.invisibility),
                        "first spell must still conceal the caster");
                    choose(mage, first);
                    dispel(t, mage);
                    t.check(
                        !mage.entity()
                            .isPotionActive(net.minecraft.potion.Potion.invisibility),
                        "last dismissal must reveal the caster");
                    t.checkNear(
                        before,
                        MagicStats.getOrCreate(mage.entity())
                            .getReserve(),
                        "both dismissals are free");
                }
            })
            .succeed();
    }

    @GameTest(description = "An anchored player resists a paid attempt to move or disarm them")
    public static void castingAgainstAnAnchor(TestContext t) {
        TestPlayer mage = mage(t, "Pull", 0, 0, SpellIds.BANISH, ModItems.MASTER_WAND);
        TestPlayer target = t.player("Anchor", 0, 3)
            .equip(ModItems.AMULET_ANCHORING)
            .hold(0, new ItemStack(net.minecraft.init.Items.iron_sword));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.lookAt(target.entity());
                double z = target.entity().posZ;
                for (ResourceLocation spell : new ResourceLocation[] { SpellIds.BANISH, SpellIds.CONTAINMENT,
                    SpellIds.TELEKINESIS }) {
                    choose(mage, spell);
                    double mana = MagicStats.getOrCreate(mage.entity())
                        .getReserve();
                    launch(t, mage, spell, 0);
                    t.checkNear(
                        ChanneledSpells.get(spell)
                            .cost(0),
                        mana - MagicStats.getOrCreate(mage.entity())
                            .getReserve(),
                        "resisted " + spell);
                }
                t.checkNear(z, target.entity().posZ, "anchor blocked Banish");
                t.check(
                    target.entity()
                        .getHeldItem() != null,
                    "anchor blocked disarming");
                t.check(
                    !target.entity()
                        .isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.containment),
                    "anchor blocked containment");
            })
            .succeed();
    }

    @GameTest(description = "A ring-launched meteor strikes where the arc meets the ground")
    public static void castingMeteorArc(TestContext t) {
        TestPlayer mage = mage(t, "Stone", 0, 0, SpellIds.METEOR, ModItems.MASTER_WAND).equip(ModItems.RING_METEOR);
        EntityMeteor[] rock = new EntityMeteor[1];
        Vec3[] landing = new Vec3[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.lookAt(t.x(8), t.y(0), t.z(0));
                List<Vec3> arc = MeteorBehavior.ringPath(
                    mage.entity(),
                    SpellDataManager.current()
                        .get(SpellIds.METEOR),
                    ChanneledSpells.get(SpellIds.METEOR),
                    0,
                    1);
                t.check(arc.size() > 1, "the meteor should have a landing");
                landing[0] = arc.get(arc.size() - 1);
                launch(t, mage, SpellIds.METEOR, 0);
                rock[0] = near(t, EntityMeteor.class).get(0);
            })
            .waitUntil("impact", () -> rock[0].isDead, 20)
            .then(() -> {
                t.checkNear(landing[0].xCoord, rock[0].posX, "meteor landing x");
                t.checkNear(landing[0].yCoord, rock[0].posY, "meteor landing y");
                t.checkNear(landing[0].zCoord, rock[0].posZ, "meteor landing z");
            })
            .succeed();
    }

    @GameTest(description = "An impossible cast cannot overload even a novice wand")
    public static void castingInvalidTargetCannotOverload(TestContext t) {
        TestPlayer mage = mage(t, "Safe", 0, 0, SpellIds.METEOR, ModItems.NOVICE_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity().rotationPitch = mage.entity().prevRotationPitch = -90;
                refusedForFree(t, mage, SpellIds.METEOR);
                t.check(
                    mage.entity()
                        .getHeldItem() != null,
                    "the wand did not combust");
            })
            .succeed();
    }

    @GameTest(description = "A resisted spell costs the full amount, as does an arrow released into open air")
    public static void castingResistanceAndMissArePaid(TestContext t) {
        TestPlayer mage = mage(t, "Miss", 0, 0, SpellIds.FREEZE, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                var stats = MagicStats.getOrCreate(mage.entity());
                EntitySnowman target = t.spawn(EntitySnowman::new, 0, 3);
                mage.lookAt(target);
                double mana = stats.getReserve(), stamina = stats.getStamina();
                launch(t, mage, SpellIds.FREEZE, 0);
                t.checkNear(
                    ChanneledSpells.get(SpellIds.FREEZE)
                        .cost(0),
                    mana - stats.getReserve(),
                    "resisted frost");
                t.check(stats.getStamina() < stamina, "resistance costs effort");
                mage.entity().rotationPitch = mage.entity().prevRotationPitch = -90;
                for (var spell : new ResourceLocation[] { SpellIds.FORCE_ARROW, SpellIds.LIGHTNING_ARROW }) {
                    choose(mage, spell);
                    mana = stats.getReserve();
                    launch(t, mage, spell, 0);
                    var profile = ChanneledSpells.get(spell);
                    t.checkNear(profile.cost(0), mana - stats.getReserve(), "an arrow sent into the sky");
                    var arrow = spell.equals(SpellIds.FORCE_ARROW) ? near(t, EntityForceArrow.class).get(0)
                        : near(t, EntityLightningArrow.class).get(0);
                    t.check(
                        Math.abs(arrow.motionY * 20 - profile.reach(0)) < .001,
                        "a second of flight should cover the indicated reach");
                    arrow.setDead();
                }
            })
            .succeed();
    }

    @GameTest(description = "Conjured armour needs room, but can replace itself and be dismissed with no mana")
    public static void castingArmourNeedsRoom(TestContext t) {
        TestPlayer mage = mage(t, "Suit", 0, 0, SpellIds.CONJURE_ARMOUR, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                var worn = mage.entity().inventory.armorInventory;
                for (int i = 0; i < worn.length; i++) worn[i] = new ItemStack(Items.iron_helmet);
                refusedForFree(t, mage, SpellIds.CONJURE_ARMOUR);
                worn[3] = null;
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 0);
                var helmet = worn[3];
                t.check(helmet != null, "the helmet should form");
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 0);
                t.check(worn[3] != null && worn[3] != helmet, "a fresh helmet takes its place");
                var stats = MagicStats.getOrCreate(mage.entity());
                stats.setReserve(0);
                double stamina = stats.getStamina();
                dispel(t, mage);
                t.checkNear(stamina, stats.getStamina(), "releasing the armour costs no effort");
            })
            .succeed();
    }

    @GameTest(description = "Healing at full health is refused before any mana is drawn")
    public static void healingTheUnhurtDrawsNothing(TestContext t) {
        TestPlayer mage = mage(t, "Unhurt", 0, 0, SpellIds.HEAL, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                mage.entity()
                    .setHealth(
                        mage.entity()
                            .getMaxHealth());
                double before = stats.getReserve();
                SpellCastResult result = ChanneledCasting
                    .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.HEAL, 0, ChanneledCasting.Action.LAUNCH);
                t.check(result == SpellCastResult.FAILED, "it fails, got " + result);
                t.checkNear(before, stats.getReserve(), "and draws nothing");
                mage.entity()
                    .setHealth(5);
                launch(t, mage, SpellIds.HEAL, 0);
                t.check(stats.getReserve() < before, "hurt, it heals and costs");
            })
            .succeed();
    }

    @GameTest(description = "A Fireskin burns attackers for as long as the cast's dial gave it")
    public static void fireskinKeepsItsDial(TestContext t) {
        TestPlayer mage = mage(t, "Ember", 0, 0, SpellIds.FIRESKIN, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.FIRESKIN, 6);
                double weakest = industries.angelic.uraltezauber.common.spell.SpellDataManager.current()
                    .require(SpellIds.FIRESKIN)
                    .getBaseProperties()
                    .require(industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.BURN_DURATION);
                double kept = industries.angelic.uraltezauber.common.spell.CastValues.of(
                    mage.entity(),
                    SpellIds.FIRESKIN,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.BURN_DURATION);
                t.check(kept > weakest, "six notches up it burns longer, " + kept + " against " + weakest);
                industries.angelic.uraltezauber.common.magic.SustainedCasts
                    .release(mage.entity(), SpellIds.FIRESKIN, null);
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "Light Armour cast with more mana protects more, up to its cap")
    public static void lightArmourGrowsWithTheMana(TestContext t) {
        TestPlayer mage = mage(t, "Plate", 0, 0, SpellIds.CONJURE_ARMOUR, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.CONJURE_ARMOUR, 4);
                ItemStack helmet = mage.entity().inventory.armorInventory[3];
                t.check(
                    helmet != null
                        && helmet.getItem() instanceof industries.angelic.uraltezauber.common.item.ItemSpectralArmour,
                    "a Light Helmet is worn");
                var item = (industries.angelic.uraltezauber.common.item.ItemSpectralArmour) helmet.getItem();
                double protection = item.protection(helmet);
                t.check(protection > item.damageReduceAmount, "more than iron's, " + protection);
                t.check(
                    protection <= item.damageReduceAmount
                        * industries.angelic.uraltezauber.common.item.ItemSpectralArmour.MAX_POTENCY + 1.0E-6,
                    "within the cap, " + protection);
            })
            .succeed();
    }

    private static ItemStack sword(TestPlayer mage) {
        for (ItemStack stack : mage.entity().inventory.mainInventory)
            if (stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD) return stack;
        return null;
    }

    @GameTest(description = "Old wand settings and raw cast requests pay the first price for each Ward level")
    public static void dialSkipsDuplicateWards(TestContext t) {
        TestPlayer mage = mage(t, "Dial", 0, 0, SpellIds.WARD, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                var stats = MagicStats.getOrCreate(mage.entity());
                var profile = ChanneledSpells.get(SpellIds.WARD);
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandShapes.remember(wand, SpellIds.WARD, 6);
                t.check(WandShapes.of(wand, SpellIds.WARD) == 4, "the wand remembers the first Ward II");
                wand.getTagCompound()
                    .getCompoundTag("UralteZauberNotches")
                    .setInteger(SpellIds.WARD.toString(), 3);
                t.check(WandShapes.of(wand, SpellIds.WARD) == 0, "old Ward I settings still give Ward I");
                stats.setOutflux(profile.cost(0));
                double before = stats.getReserve();
                launch(t, mage, SpellIds.WARD, 3);
                t.checkNear(profile.cost(0), before - stats.getReserve(), "minimum Ward I price");
                clearCooldown(mage);
                t.check(
                    ChanneledCasting.request(
                        mage.entity(),
                        CastingHand.MAIN_HAND,
                        SpellIds.WARD,
                        profile.turn(0, 1),
                        ChanneledCasting.Action.LAUNCH) == SpellCastResult.INSUFFICIENT_OUTFLUX,
                    "progression still gates Ward II");
                plenty(mage);
                before = stats.getReserve();
                launch(t, mage, SpellIds.WARD, 6);
                t.checkNear(profile.cost(4), before - stats.getReserve(), "minimum Ward II price");
                var ward = mage.entity()
                    .getActivePotionEffect(industries.angelic.uraltezauber.common.effect.ModPotions.ward);
                t.check(ward != null && ward.getAmplifier() == 1, "the cheaper equivalent must still grant Ward II");
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "A channelled Ward stays up while paid for, past its old minute")
    public static void wardStaysWhilePaidFor(TestContext t) {
        TestPlayer mage = mage(t, "Warded", 0, 0, SpellIds.WARD, ModItems.MASTER_WAND);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.WARD, 0);
                var ward = mage.entity()
                    .getActivePotionEffect(industries.angelic.uraltezauber.common.effect.ModPotions.ward);
                t.check(ward != null && ward.getDuration() > 60 * 20, "warded for as long as it is paid, got " + ward);
            })
            .waitTicks(25)
            .then(() -> {
                t.check(
                    mage.entity()
                        .isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.ward),
                    "still warded after an upkeep");
                dispel(t, mage);
                t.check(
                    !mage.entity()
                        .isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.ward),
                    "a sneaking cast ends it");
            })
            .succeed();
    }

    @GameTest(timeout = 200, description = "When the reserve can't pay every sustained cast, all of them fade at once")
    public static void sustainedCastsAllFadeWhenTheReserveRunsShort(TestContext t) {
        TestPlayer mage = mage(t, "Short", 0, 0, SpellIds.WARD, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.WARD, 0);
                PlayerSpellData.getOrCreate(mage.entity())
                    .discover(SpellIds.SUMMON_SKELETON);
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandItem item = (WandItem) wand.getItem();
                WandData.setSpell(
                    wand,
                    item.getManaCapacity(wand),
                    item.getSpellSlotCount(wand),
                    0,
                    SpellIds.SUMMON_SKELETON);
                launch(t, mage, SpellIds.SUMMON_SKELETON, 0);
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                        mage.entity()
                            .getUniqueID())
                        .size() == 2,
                    "two sustained casts");
                // Enough for one upkeep, not for both
                stats.setReserve(2);
            })
            .waitTicks(25)
            .then(() -> {
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                        mage.entity()
                            .getUniqueID())
                        .isEmpty(),
                    "both fade together");
                t.check(
                    !mage.entity()
                        .isPotionActive(industries.angelic.uraltezauber.common.effect.ModPotions.ward),
                    "the ward is gone");
            })
            .waitTicks(25)
            .then(
                () -> t.check(
                    near(t, industries.angelic.uraltezauber.common.entity.EntitySkeletonMinion.class).isEmpty(),
                    "and so is the skeleton"))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "A channelled Spectral Pathway stands while paid for, and looking at one block takes it away")
    public static void spectralPathwayStandsWhilePaidFor(TestContext t) {
        TestPlayer mage = mage(t, "Path", 0, 0, SpellIds.SPECTRAL_PATHWAY, ModItems.MASTER_WAND);
        // A trench ahead, for the pathway to bridge
        t.fill(2, -1, -1, 6, -1, 0, net.minecraft.init.Blocks.air);
        t.sequence()
            .waitTicks(5)
            .then(() -> {
                plenty(mage);
                mage.face(270, 0);
                launch(t, mage, SpellIds.SPECTRAL_PATHWAY, 0);
                var blocks = spellBlocks(t);
                t.check(!blocks.isEmpty(), "a pathway is laid");
                for (var block : blocks) t.check(block.isPermanent(), "every block stays while paid for");
                dispelLooked(t, mage, blocks.get(0));
            })
            .waitTicks(5)
            .then(() -> t.check(spellBlocks(t).isEmpty(), "looking at one block takes the whole pathway away"))
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "A placed spell goes when its caster looks at it, with any spell; not by selection, nor for another")
    public static void aPlacedSpellGoesWhenLookedAt(TestContext t) {
        TestPlayer mage = mage(t, "Looker", 0, 0, SpellIds.HEALING_AURA, ModItems.MASTER_WAND);
        TestPlayer other = mage(t, "Other", 3, 0, SpellIds.WARD, ModItems.MASTER_WAND);
        var auras = new java.util.ArrayList<industries.angelic.uraltezauber.common.entity.EntityHealingAura>();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.HEALING_AURA, 0);
                auras.addAll(near(t, industries.angelic.uraltezauber.common.entity.EntityHealingAura.class));
                t.check(auras.size() == 1, "one aura, found " + auras.size());
                // A plain tap casts it anew, in place of the one standing
                tap(t, mage);
                var now = near(t, industries.angelic.uraltezauber.common.entity.EntityHealingAura.class);
                now.removeIf(aura -> !aura.isSustainedCast());
                t.check(now.size() == 1 && now.get(0) != auras.get(0), "a tap raises a new aura");
                t.check(
                    !auras.get(0)
                        .isSustainedCast(),
                    "and lets the old one go");
                var aura = now.get(0);
                mage.entity()
                    .setSneaking(true);
                SpellCastResult selected = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.HEALING_AURA,
                    0,
                    ChanneledCasting.Action.TAP);
                mage.entity()
                    .setSneaking(false);
                t.check(
                    !selected.isSuccess(),
                    "with the spell selected, a sneaking cast does nothing, got " + selected);
                t.check(aura.isSustainedCast(), "and the aura stands");
                t.check(
                    !industries.angelic.uraltezauber.common.magic.SustainedCasts.dispelLooked(other.entity(), aura),
                    "another player's look leaves it");
                // Any spell selected will do
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandItem item = (WandItem) wand.getItem();
                WandData.setSpell(wand, item.getManaCapacity(wand), item.getSpellSlotCount(wand), 0, SpellIds.WARD);
                dispelLooked(t, mage, aura);
                t.check(!aura.isSustainedCast(), "looked at, the aura goes");
            })
            .succeed();
    }

    @GameTest(
        timeout = 200,
        description = "Blows a sustained Frost Barrier stops cost its caster mana; one they can't pay shatters it")
    public static void frostBarrierBlowsCostManaAndShatterIt(TestContext t) {
        TestPlayer mage = mage(t, "Ice", 0, 0, SpellIds.FROST_BARRIER, ModItems.MASTER_WAND);
        TestPlayer stranger = t.player("Stranger", -3, 0);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        var pieces = new java.util.ArrayList<industries.angelic.uraltezauber.common.entity.EntityIceBarrier>();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                launch(t, mage, SpellIds.FROST_BARRIER, 0);
                pieces.addAll(near(t, industries.angelic.uraltezauber.common.entity.EntityIceBarrier.class));
                t.check(pieces.size() == 3, "three pieces, found " + pieces.size());
            })
            // Risen, so that it stands in the way
            .waitTicks(15)
            .then(() -> {
                double before = stats.getReserve();
                pieces.get(0)
                    .attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(mage.entity()), 5);
                t.checkNear(before, stats.getReserve(), "the caster's own blow costs nothing");
                pieces.get(0)
                    .attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(stranger.entity()), 5);
                double paid = before - stats.getReserve();
                double expected = 5 * MagicConfig.forcefield.manaPerDamage * MagicKnobsConfig.spellCost;
                t.check(
                    Math.abs(paid - expected) < expected * 0.05,
                    "a blow of 5 on a three-piece wall costs " + expected + ", cost " + paid);
                for (var piece : pieces) t.check(!piece.isDead, "a paid blow leaves the wall standing");
                stats.setReserve(1);
                pieces.get(1)
                    .attackEntityFrom(net.minecraft.util.DamageSource.causePlayerDamage(stranger.entity()), 5);
                for (var piece : pieces) t.check(piece.isDead, "a blow beyond the reserve shatters every piece");
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                        mage.entity()
                            .getUniqueID())
                        .isEmpty(),
                    "and the cast is over");
            })
            .succeed();
    }

    private static List<industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock> spellBlocks(
        TestContext t) {
        List<industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock> found = new java.util.ArrayList<>();
        for (Object tile : t.world().loadedTileEntityList)
            if (tile instanceof industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock block
                && !block.isInvalid()
                && block.getDistanceFrom(t.x(0), t.y(0), t.z(0)) < 64 * 64) found.add(block);
        return found;
    }

    @GameTest(
        timeout = 200,
        description = "Font of Mana on a totem leeches its harm into its ring's allies as mana, within their influx")
    public static void fontOfManaLeechesATotemsHarm(TestContext t) {
        TestPlayer mage = mage(t, "Font", 0, 0, SpellIds.WITHERING_TOTEM, ModItems.MASTER_WAND);
        TestPlayer stranger = t.player("Outsider", 0, 3);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        var found = new java.util.ArrayList<industries.angelic.uraltezauber.common.entity.EntitySpellTotem>();
        double[] start = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.WITHERING_TOTEM, 0);
                found.addAll(near(t, industries.angelic.uraltezauber.common.entity.EntitySpellTotem.class));
                t.check(found.size() == 1, "one totem, found " + found.size());
                var totem = found.get(0);
                // Font of Mana in the wand's place, cast looking at the totem
                ItemStack wand = mage.entity()
                    .getHeldItem();
                WandItem item = (WandItem) wand.getItem();
                WandData
                    .setSpell(wand, item.getManaCapacity(wand), item.getSpellSlotCount(wand), 0, SpellIds.FONT_OF_MANA);
                mage.lookAt(totem);
                launch(t, mage, SpellIds.FONT_OF_MANA, 0);
                t.check(totem.hasFont(), "the totem bears a Font");
                t.checkNear(5, totem.getFontRadius(), "its ring is 5 blocks at the weakest");
                t.check(
                    industries.angelic.uraltezauber.common.magic.SustainedCasts.holds(
                        mage.entity()
                            .getUniqueID(),
                        totem),
                    "and stands while paid for");
                // Inside the ring, an ally takes in a quarter of the harm; a stranger beside it nothing
                mage.teleport(totem.posX + 2, mage.entity().posY, totem.posZ);
                stranger.teleport(totem.posX - 2, mage.entity().posY, totem.posZ);
                stats.setReserve(500);
                start[0] = stats.getReserve();
                totem.leechFrom(10);
                t.checkNear(2.5, stats.getLeeching(), "a quarter of 10 harm waits to come in");
                t.checkNear(
                    0,
                    MagicStats.getOrCreate(stranger.entity())
                        .getLeeching(),
                    "a stranger takes in nothing");
            })
            .waitTicks(10)
            .then(() -> {
                t.check(stats.getLeeching() < 2.5, "it comes in over the ticks, " + stats.getLeeching() + " left");
                t.check(
                    2.5 - stats.getLeeching() <= stats.getInflux() * 11 + 1.0E-6,
                    "no faster than the influx, " + (2.5 - stats.getLeeching()) + " so far");
                dispelLooked(t, mage, found.get(0));
                t.check(
                    !found.get(0)
                        .hasFont(),
                    "looking at the totem lifts the Font");
                t.check(!found.get(0).isDead, "and leaves the totem");
            })
            .succeed();
    }

    @GameTest(
        description = "Remove Curse costs more for each curse level it lifts; Possession costs by a creature's health")
    public static void curseAndPossessionCostsScale(TestContext t) {
        TestPlayer mage = mage(t, "Cursed", 0, 0, SpellIds.REMOVE_CURSE, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(4), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                stats.setInflux(0);
                mage.entity()
                    .addPotionEffect(
                        new net.minecraft.potion.PotionEffect(
                            industries.angelic.uraltezauber.common.effect.ModPotions.curseOfUndeath.id,
                            6000,
                            0));
                mage.entity()
                    .addPotionEffect(
                        new net.minecraft.potion.PotionEffect(
                            industries.angelic.uraltezauber.common.effect.ModPotions.curseOfEnfeeblement.id,
                            6000,
                            1));
                double before = stats.getReserve(),
                    expected = (80 + 3 * MagicConfig.removeCurseManaPerLevel) * MagicKnobsConfig.spellCost;
                launch(t, mage, SpellIds.REMOVE_CURSE, 0);
                t.checkNear(expected, before - stats.getReserve(), "the dial's 80 and three curse levels");
                t.check(
                    industries.angelic.uraltezauber.common.spell.behavior.RemoveCurseBehavior.curseLevels(mage.entity())
                        == 0,
                    "every curse is lifted");
                zombie.setHealth(20);
                t.checkNear(
                    MagicConfig.possessionManaPerHealth * 20
                        * industries.angelic.uraltezauber.common.magic.MobMagic
                            .affinity(zombie, industries.angelic.uraltezauber.common.magic.MagicElement.RAUM)
                        * MagicKnobsConfig.spellCost,
                    industries.angelic.uraltezauber.common.spell.behavior.PossessionBehavior.cost(zombie),
                    "Possession reads the zombie's 20 health");
                double full = industries.angelic.uraltezauber.common.spell.behavior.PossessionBehavior.cost(zombie);
                zombie.setHealth(10);
                t.checkNear(
                    full / 2,
                    industries.angelic.uraltezauber.common.spell.behavior.PossessionBehavior.cost(zombie),
                    "and half as much for one at half health");
            })
            .succeed();
    }

    @GameTest(
        description = "A spell priced by what it acts on is refused before drawing anything: with nothing to act on, or a price past the outflux")
    public static void pricedCastsAreRefusedBeforeDrawing(TestContext t) {
        TestPlayer mage = mage(t, "Unburdened", 0, 0, SpellIds.REMOVE_CURSE, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                double before = stats.getReserve();
                SpellCastResult none = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.REMOVE_CURSE,
                    0,
                    ChanneledCasting.Action.LAUNCH);
                t.check(none == SpellCastResult.FAILED, "with no curse it fails, got " + none);
                t.checkNear(before, stats.getReserve(), "and draws nothing");
                // Thirty-one levels: 80 and 31 x 40 is past an outflux of 1000
                mage.entity()
                    .addPotionEffect(
                        new net.minecraft.potion.PotionEffect(
                            industries.angelic.uraltezauber.common.effect.ModPotions.curseOfEnfeeblement.id,
                            6000,
                            30));
                SpellCastResult heavy = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.REMOVE_CURSE,
                    0,
                    ChanneledCasting.Action.LAUNCH);
                t.check(heavy == SpellCastResult.INSUFFICIENT_OUTFLUX, "a curse too heavy is refused, got " + heavy);
                t.checkNear(before, stats.getReserve(), "and draws nothing either");
                t.check(
                    industries.angelic.uraltezauber.common.spell.behavior.RemoveCurseBehavior.curseLevels(mage.entity())
                        == 31,
                    "the curse stays");
            })
            .succeed();
    }

    private static TransportationDestination circle(TestContext t, int dx) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x != 0 || z != 0) t.setBlock(dx + x, 0, z, ModBlocks.TRANSPORTATION_STONE);
        }
        return new TransportationDestination(
            t.world().provider.dimensionId,
            (int) Math.floor(t.x(dx)),
            (int) t.y(0),
            (int) Math.floor(t.z(0)));
    }

    @GameTest(description = "Transportation pays for one circle and cannot be redirected during the countdown")
    public static void transportationKeepsItsPriceAndDestination(TestContext t) {
        TestPlayer mage = mage(t, "Voyager", 0, 0, SpellIds.TRANSPORTATION, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        TransportationDestination near = circle(t, 4), far = circle(t, -10);
        ChannelProfile profile = ChanneledSpells.get(SpellIds.TRANSPORTATION);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                data.setTransportationDestination(near);
                double expected = profile.cost(0)
                    + 4 * MagicConfig.transportationManaPerBlock * MagicKnobsConfig.spellCost;
                t.checkNear(
                    expected,
                    PricedSpell.of(mage.entity(), SpellIds.TRANSPORTATION, profile, 0)
                        .mana(),
                    "quoted fare");
                stats.setReserve(profile.cost(0));
                SpellCastResult result = ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.TRANSPORTATION,
                    0,
                    ChanneledCasting.Action.LAUNCH);
                t.check(result == SpellCastResult.INSUFFICIENT_RESERVE, "the distance must be affordable too");
                t.checkNear(profile.cost(0), stats.getReserve(), "no draw for a refused journey");
                t.check(data.getTransportationCountdown() == 0, "no journey started");
                stats.setReserve(1000);
                launch(t, mage, SpellIds.TRANSPORTATION, 0);
                t.checkNear(expected, 1000 - stats.getReserve(), "paid once for the four-block trip");
                t.check(mana(mage) == 0, "an empty wand can carry the spell");
                data.setTransportationDestination(far);
            })
            .waitUntil("arrival", () -> data.getTransportationCountdown() == 0, 100)
            .then(() -> {
                t.checkNear(t.x(4), mage.entity().posX, "arrived at the paid circle");
                t.check(data.hasTransportationDestination(far), "the next trip can use the new circle");
            })
            .succeed();
    }

    @GameTest(description = "Transportation cannot land in a circle blocked during the countdown")
    public static void transportationChecksTheLanding(TestContext t) {
        TestPlayer mage = mage(t, "Traveller", 0, 0, SpellIds.TRANSPORTATION, ModItems.MASTER_WAND);
        PlayerSpellData data = PlayerSpellData.getOrCreate(mage.entity());
        data.setTransportationDestination(circle(t, 6));
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                launch(t, mage, SpellIds.TRANSPORTATION, 0);
                t.check(data.getTransportationCountdown() > 0, "journey started");
                t.setBlock(6, 1, 0, Blocks.stone);
            })
            .waitUntil("arrival", () -> data.getTransportationCountdown() == 0, 100)
            .then(() -> t.checkNear(t.x(0), mage.entity().posX, "stayed at the origin"))
            .succeed();
    }

    @GameTest(description = "Possession lasts while it is paid for, its upkeep a share of the creature's price")
    public static void possessionLastsWhilePaid(TestContext t) {
        TestPlayer mage = mage(t, "Possessor", 0, 0, SpellIds.POSSESSION, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(t.world());
        zombie.setPosition(t.x(3), t.y(0), t.z(0));
        t.world()
            .spawnEntityInWorld(zombie);
        t.cleanup(zombie::setDead);
        t.cleanup(() -> industries.angelic.uraltezauber.common.spell.Possession.end(mage.entity()));
        double perHealth = MagicConfig.possessionManaPerHealth;
        t.cleanup(() -> MagicConfig.possessionManaPerHealth = perHealth);
        double[] price = new double[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                plenty(mage);
                // Dearer than the dial's 160, so that its price, not the dial, sets the upkeep; within the wand's 300
                MagicConfig.possessionManaPerHealth = 12;
                zombie.setHealth(20);
                price[0] = industries.angelic.uraltezauber.common.spell.behavior.PossessionBehavior.cost(zombie);
                t.check(price[0] > 160 && price[0] < 300, "the zombie costs more than the dial, " + price[0]);
                mage.lookAt(zombie);
                double before = stats.getReserve();
                launch(t, mage, SpellIds.POSSESSION, 0);
                t.checkNear(price[0], before - stats.getReserve(), "the cast costs the zombie's price");
                t.check(
                    industries.angelic.uraltezauber.common.spell.Possession.body(mage.entity()) == zombie,
                    "and takes the zombie over");
                var entries = industries.angelic.uraltezauber.common.magic.SustainedCasts.active(
                    mage.entity()
                        .getUniqueID());
                t.check(
                    entries.size() == 1 && entries.get(0).spell.equals(SpellIds.POSSESSION),
                    "it stands as sustained");
                t.checkNear(
                    MagicConfig.sustainedUpkeepShare * price[0],
                    entries.get(0).upkeep,
                    "its upkeep is a share of what it cost");
            })
            .waitTicks(30)
            .then(() -> {
                t.check(
                    industries.angelic.uraltezauber.common.spell.Possession.body(mage.entity()) == zombie,
                    "it holds while paid for");
                industries.angelic.uraltezauber.common.magic.SustainedCasts
                    .release(mage.entity(), SpellIds.POSSESSION, null);
                t.check(
                    !industries.angelic.uraltezauber.common.spell.Possession.active(mage.entity()),
                    "letting it go ends the possession");
            })
            .succeed();
    }

    @GameTest(
        description = "The Arcane Workbench's panel parts load on a dedicated server, which builds but never draws")
    public static void workbenchPanelPartsLoadOnTheServer(TestContext t) {
        t.sequence()
            .then(() -> {
                String outer = industries.angelic.uraltezauber.common.gui.ArcaneWorkbenchGui.class.getName();
                // Those a panel holds; the client-only ItemIcons is left out, as only drawing touches it
                for (String part : new String[] { "AnimatedWorkbenchBackground", "FadingTexture",
                    "ProgressionBarDrawable", "ElementIconDrawable", "SpellTextDrawable", "UpgradeIconDrawable",
                    "BoundSpellSlotDrawable" }) {
                    try {
                        Class.forName(
                            outer + "$" + part,
                            true,
                            industries.angelic.uraltezauber.common.gui.ArcaneWorkbenchGui.class.getClassLoader());
                    } catch (Throwable failure) {
                        t.check(false, part + " can't load on the server: " + failure);
                    }
                }
            })
            .succeed();
    }

    @GameTest(description = "The console runs a player's command for them with /uzas")
    public static void theConsoleRunsCommandsAsAPlayer(TestContext t) {
        TestPlayer mage = t.player("Puppet", 0, 0)
            .list();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                net.minecraft.server.MinecraftServer server = net.minecraft.server.MinecraftServer.getServer();
                // The command runs with the player's own permissions, as an operator's would
                var profile = mage.entity()
                    .getGameProfile();
                server.getConfigurationManager()
                    .func_152605_a(profile);
                t.cleanup(
                    () -> server.getConfigurationManager()
                        .func_152610_b(profile));
                server.getCommandManager()
                    .executeCommand(
                        server,
                        "uzas " + mage.entity()
                            .getCommandSenderName() + " uzmagic set reserve 50");
                t.checkNear(
                    50,
                    MagicStats.getOrCreate(mage.entity())
                        .getReserve(),
                    "the reserve /uzmagic set for the player");
            })
            .succeed();
    }

    /** Mana to spare, so a test is only about the notch. */
    private static void plenty(TestPlayer mage) {
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.setOutflux(1000);
        stats.setCapacity(1000);
        stats.setReserve(1000);
    }

    /** Live entities of a kind within 32 blocks of the arena's centre. */
    private static <E extends net.minecraft.entity.Entity> List<E> near(TestContext t, Class<E> type) {
        List<E> found = new java.util.ArrayList<>();
        for (Object entity : t.world().loadedEntityList)
            if (type.isInstance(entity) && !((net.minecraft.entity.Entity) entity).isDead
                && ((net.minecraft.entity.Entity) entity).getDistanceSq(t.x(0), t.y(0), t.z(0)) < 1024)
                found.add(type.cast(entity));
        return found;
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
                // Three quarters of the way from novice to master, counted in multiples
                t.checkNear(
                    10 * Math.pow(MagicProgressionConfig.masterOutflux / 10, 0.75),
                    stats.getOutflux(),
                    "the outflux of 90 days");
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
        double[] beforeHit = new double[1];
        EntityArrow[] arrow = new EntityArrow[1];
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                beforeHit[0] = stats.getReserve();
                t.checkNear(300 - 45, beforeHit[0], "raising the smallest field, radius 2, costs 45");
                arrow[0] = shoot(t, mage, 8);
            })
            .waitUntil("the arrow meets the field", () -> {
                // Other projectiles, including fireworks, can strike the field before this arrow.
                if (arrow[0].motionX > 0) return true;
                beforeHit[0] = stats.getReserve();
                return false;
            }, 60)
            .then(() -> {
                t.check(!field[0].isDead, "the field should hold");
                double paid = beforeHit[0] - stats.getReserve();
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
        double[] beforeHit = new double[1];
        EntityArrow[] arrow = new EntityArrow[1];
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
                beforeHit[0] = stats.getReserve();
                t.checkNear(
                    300 - 45 * Math.pow(1.25, 3),
                    beforeHit[0],
                    "raising a radius 6 field, three notches up, costs 88");
                arrow[0] = shoot(t, mage, 10);
            })
            .waitUntil("the arrow meets the field", () -> {
                // Other projectiles, including fireworks, can strike the field before this arrow.
                if (arrow[0].motionX > 0) return true;
                beforeHit[0] = stats.getReserve();
                return false;
            }, 60)
            .then(() -> {
                double paid = beforeHit[0] - stats.getReserve();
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

    @GameTest(timeout = 60, description = "Looking at the raised field and clicking while sneaking lets it go")
    public static void lookingAtTheFieldLetsItGo(TestContext t) {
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
                dispelLooked(t, mage, field[0]);
                t.check(!field[0].isSustained(), "a sneaking click at the field should release it");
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

    @GameTest(timeout = 60, description = "Casting again replaces the field, even standing inside it")
    public static void castingAgainReplacesTheField(TestContext t) {
        TestPlayer mage = adept(t, "Replace");
        EntityForcefield[] fields = new EntityForcefield[3];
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
                tap(t, mage);
                fields[2] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(fields[2] != null && fields[2] != fields[1], "a plain tap replaces it too");
                t.check(!fields[1].isSustained(), "and lets the field before go");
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
                t.checkNear(
                    MagicGrowth.grow(30, 10, MagicProgressionConfig.masterOutflux, practice),
                    stats.getOutflux(),
                    "outflux after a night");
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

    /** A sneaking tap, which lets the selected spell's sustained cast go. */
    private static void dispel(TestContext t, TestPlayer mage) {
        mage.entity()
            .setSneaking(true);
        try {
            tap(t, mage);
        } finally {
            mage.entity()
                .setSneaking(false);
        }
    }

    /** A sneaking click at {@code target}, part of one of the mage's sustained spells, with a wand in hand. */
    private static void dispelLooked(TestContext t, TestPlayer mage, Object target) {
        t.check(
            industries.angelic.uraltezauber.common.magic.SustainedCasts.dispelLooked(mage.entity(), target),
            "looking at it, a sneaking click lets it go");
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
    private static EntityArrow shoot(TestContext t, TestPlayer mage, double distance) {
        EntityArrow arrow = t.spawn(EntityArrow::new, distance, 0);
        double y = mage.entity().posY + 1.2;
        arrow.setPosition(t.x(distance), y, t.z(0));
        arrow.setDamage(2);
        arrow.setThrowableHeading(-1, 0.05, 0, 1.5F, 0);
        return arrow;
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
