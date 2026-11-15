package org.fentanylsolutions.uraltezauber.gametest;

import java.util.List;

import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.command.CommandMagic;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledCasting;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledSpells;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicEnvironment;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStage;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.magic.WandShapes;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/** In-world tests of the channelled magic prototype, run with {@code /uztest magic}. */
public final class MagicGameTests {

    private MagicGameTests() {}

    @GameTest(description = "An untuned wand taps Fireball at the caster's sweet spot, paid from their reserve")
    public static void tapCastsFromTheReserve(TestContext t) {
        TestPlayer mage = apprentice(t, "Tap", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // The strongest Fireball within an apprentice's outflow of 30: 11 damage for 29 mana
                int[] sweetSpot = WandShapes.of(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem(),
                    SpellIds.FIREBALL);
                t.check(java.util.Arrays.equals(new int[] { 6, 0 }, sweetSpot), "the sweet spot");
                MagicDraw.Result expected = stats.preview(fireball, sweetSpot, SpellElement.FIRE);
                t.checkNear(29.15, expected.need(), "the sweet spot's cost");
                t.check(expected.load() <= 1, "the sweet spot does not overdraw");
                tap(t, mage);
                t.checkNear(100 - expected.covered(), stats.getReserve(), "reserve after a tap");
                t.checkNear(100 - expected.staminaDrain(), stats.getStamina(), "stamina after a tap");
                t.check(mana(mage) == 0, "the wand's mana should be untouched");
            })
            .succeed();
    }

    @GameTest(
        description = "A Fireball pushed far past an apprentice's outflow tires them out, and health pays the rest")
    public static void pushingPastTheOutflowOverdrawsIntoHealth(TestContext t) {
        TestPlayer mage = apprentice(t, "Overdraw", SpellIds.FIREBALL, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // 88 mana in one tick against an outflow of 30: 135 stamina, 35 more than there is
                launch(t, mage, SpellIds.FIREBALL, 17, 0);
                t.checkNear(100 - 87.58, stats.getReserve(), "reserve after the push");
                t.checkNear(0, stats.getStamina(), "stamina after the push");
                t.checkNear(20 - 7.03, mage.health(), "health pays what stamina could not");
            })
            .succeed();
    }

    @GameTest(
        description = "There is no ceiling on overdrawing: an apprentice pouring everything into one Fireball dies")
    public static void aDesperateMageCanKillThemselves(TestContext t) {
        TestPlayer mage = apprentice(t, "Desperate", SpellIds.FIREBALL, ModItems.MASTER_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setCapacity(1000);
                stats.setReserve(1000);
                launch(t, mage, SpellIds.FIREBALL, 28, 0);
            })
            .then(
                () -> t.check(
                    !mage.entity()
                        .isEntityAlive(),
                    "263 mana in one tick through an outflow of 30 should kill"))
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
                        mage.entity(),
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

    @GameTest(description = "A little more than the wand carries chokes it: the mana is lost and nothing is cast")
    public static void aWandChokesOnALittleTooMuch(TestContext t) {
        TestPlayer mage = apprentice(t, "Choke", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflow(1000);
                // 43 mana in one tick; an apprentice wand lets 40 through
                t.check(request(mage, 10, 0) == SpellCastResult.WAND_OUTFLOW_EXCEEDED, "the wand should choke");
                t.checkNear(100 - 43.49, stats.getReserve(), "the mana pushed into the wand is lost");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
                t.check(
                    !mage.entity()
                        .isBurning(),
                    "a wand only a little overloaded should not burn");
            })
            .succeed();
    }

    @GameTest(description = "Far more than the wand carries makes it combust, setting its wielder alight")
    public static void aWandCombustsUnderFarTooMuch(TestContext t) {
        TestPlayer mage = apprentice(t, "Combust", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                stats.setOutflow(1000);
                // 65 mana in one tick, more than half again an apprentice wand's 40
                t.check(request(mage, 14, 0) == SpellCastResult.WAND_OUTFLOW_EXCEEDED, "the wand should give way");
                t.checkNear(100 - 64.88, stats.getReserve(), "the mana pushed into the wand is lost");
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

    @GameTest(description = "A higher-tier spell bound to a lower wand casts while the wand carries it")
    public static void aHigherSpellCastsFromALowerWand(TestContext t) {
        TestPlayer mage = apprentice(t, "Lower", SpellIds.FIREBALL, ModItems.NOVICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // A novice wand lets 12 through: an affine apprentice's sweet spot through it costs 11.9
                stats.setAffinity(SpellElement.FIRE, 2);
                tap(t, mage);
                t.checkNear(100 - 11.93, stats.getReserve(), "the apprentice spell is cast through the novice wand");
            })
            .succeed();
    }

    @GameTest(description = "A preset makes the player a mage of that stage, with a full reserve")
    public static void aPresetSetsAStage(TestContext t) {
        TestPlayer mage = mage(t, "Preset", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                new CommandMagic().processCommand(mage.entity(), new String[] { "preset", "advanced" });
                t.check(MagicStage.ADVANCED.matches(stats), "the player should be an advanced mage");
                t.checkNear(800, stats.getReserve(), "an advanced mage's full reserve");
                t.checkNear(80, stats.getOutflow(), "an advanced mage's outflow");
                // The editor may only set, fill and pick presets
                CommandMagic.runForEditor(mage.entity(), new String[] { "reset" });
                t.check(MagicStage.ADVANCED.matches(stats), "the editor must not reset");
            })
            .succeed();
    }

    @GameTest(description = "A novice cannot channel even the weakest Fireball, an apprentice spell; affinity helps")
    public static void aSpellBeyondTheOutflowCannotForm(TestContext t) {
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
                        mage.entity(),
                        mage.entity()
                            .getHeldItem(),
                        SpellIds.FIREBALL),
                    ChanneledCasting.Action.TAP);
                t.check(result == SpellCastResult.INSUFFICIENT_OUTFLOW, "the fireball should not form, got " + result);
                t.checkNear(100, stats.getReserve(), "nothing is drawn");
                t.checkNear(100, stats.getStamina(), "nothing tires");
                // With twice the affinity, the weakest fireball needs only 8 mana, within a novice's 10; their sweet
                // spot, 9.8
                stats.setAffinity(SpellElement.FIRE, 2);
                tap(t, mage);
                t.checkNear(100 - 9.77, stats.getReserve(), "an affine novice casts it");
            })
            .succeed();
    }

    @GameTest(description = "An element's flow widens the outflow for its spells: the same push hardly tires")
    public static void elementalFlowWidensTheOutflow(TestContext t) {
        TestPlayer mage = mage(t, "Flow", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // A novice's fire outflow of 30 forms the Fireball, and channels 26 mana of it without overdrawing
                stats.setFlow(SpellElement.FIRE, 3);
                launch(t, mage, SpellIds.FIREBALL, 5, 0);
                t.checkNear(100 - 26.38, stats.getReserve(), "the mana is drawn");
                t.checkNear(100 - 14.79, stats.getStamina(), "within the outflow, a fair toll");
                t.checkNear(20, mage.health(), "health is untouched");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "A charged Fireball flies as charged, and a tap then casts the same shape")
    public static void aTapCastsTheLastShape(TestContext t) {
        TestPlayer mage = apprentice(t, "Shape", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Plenty to draw on, so the casts are only about the shape
                stats.setOutflow(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                // Tuning leaves its shape on the wand step by step, then casts it
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    new int[] { 5, 4 },
                    ChanneledCasting.Action.REMEMBER);
                launch(t, mage, SpellIds.FIREBALL, 5, 4);
                t.checkNear(1000 - 34.38, stats.getReserve(), "10 damage over 60 blocks costs 34");
                List<EntityMagicFireball> fireballs = fireballs(t, mage);
                t.check(fireballs.size() == 1, "one fireball should fly, found " + fireballs.size());
                if (!fireballs.isEmpty()) t.checkNear(
                    10,
                    fireballs.get(0)
                        .getSpellDamage(),
                    "the fireball's damage");
                t.check(
                    java.util.Arrays.equals(
                        new int[] { 5, 4 },
                        WandShapes.of(
                            mage.entity(),
                            mage.entity()
                                .getHeldItem(),
                            SpellIds.FIREBALL)),
                    "the shape should be remembered");
                clearCooldown(mage);
                tap(t, mage);
                t.checkNear(1000 - 2 * 34.38, stats.getReserve(), "a tap casts the remembered shape again");
            })
            .succeed();
    }

    @GameTest(description = "Resetting a wand's tuning returns it to its wielder's sweet spot, which grows with them")
    public static void resettingFollowsTheSweetSpot(TestContext t) {
        TestPlayer mage = apprentice(t, "Reset", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ItemStack wand = mage.entity()
                    .getHeldItem();
                for (ChanneledCasting.Action action : new ChanneledCasting.Action[] { ChanneledCasting.Action.REMEMBER,
                    ChanneledCasting.Action.RESET })
                    ChanneledCasting
                        .request(mage.entity(), CastingHand.MAIN_HAND, SpellIds.FIREBALL, new int[] { 3, 1 }, action);
                t.check(
                    java.util.Arrays.equals(new int[] { 6, 0 }, WandShapes.of(mage.entity(), wand, SpellIds.FIREBALL)),
                    "back at an apprentice's sweet spot");
                // A stronger mage, but an apprentice wand: the wand's 40 a tick now limits the sweet spot
                stats.setOutflow(80);
                t.check(
                    java.util.Arrays.equals(new int[] { 9, 0 }, WandShapes.of(mage.entity(), wand, SpellIds.FIREBALL)),
                    "the sweet spot grows, up to what the wand carries");
            })
            .succeed();
    }

    @GameTest(description = "Each wand keeps its own tuning of a spell")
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
                    new int[] { 3, 1 },
                    ChanneledCasting.Action.REMEMBER);
                t.check(
                    java.util.Arrays.equals(new int[] { 3, 1 }, WandShapes.of(mage.entity(), first, SpellIds.FIREBALL)),
                    "the tuned wand keeps its tuning");
                mage.entity().inventory.setInventorySlotContents(mage.entity().inventory.currentItem, second);
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    new int[] { 0, 2 },
                    ChanneledCasting.Action.REMEMBER);
                t.check(
                    java.util.Arrays.equals(new int[] { 3, 1 }, WandShapes.of(mage.entity(), first, SpellIds.FIREBALL)),
                    "tuning another wand leaves the first as it was");
                t.check(
                    java.util.Arrays
                        .equals(new int[] { 0, 2 }, WandShapes.of(mage.entity(), second, SpellIds.FIREBALL)),
                    "the other wand has its own tuning");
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
                    new int[] { 4, 2 },
                    ChanneledCasting.Action.REMEMBER);
                t.check(result.isSuccess(), "remembering should succeed, got " + result);
                t.checkNear(100, stats.getReserve(), "remembering costs nothing");
                t.check(
                    java.util.Arrays.equals(
                        new int[] { 4, 2 },
                        WandShapes.of(
                            mage.entity(),
                            mage.entity()
                                .getHeldItem(),
                            SpellIds.FIREBALL)),
                    "the tuning is kept");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
            })
            .succeed();
    }

    @GameTest(description = "Any other way of casting from the wand casts its tuning")
    public static void otherCastsTapTheLastShape(TestContext t) {
        TestPlayer mage = apprentice(t, "Remember", SpellIds.FIREBALL, ModItems.APPRENTICE_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        double cost = fireball.baseCost(new int[] { 2, 1 });
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FIREBALL,
                    new int[] { 2, 1 },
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
                t.checkNear(300 - 55, afterRaising[0], "raising a radius 3 field costs 55");
                shoot(t, mage, 8);
            })
            .waitUntil("the arrow meets the field", () -> "forcefield hit".equals(stats.getLastDrawLabel()), 60)
            .then(() -> {
                t.check(!field[0].isDead, "the field should hold");
                double paid = afterRaising[0] - stats.getReserve();
                t.check(paid > 7.5 && paid < 10.5, "stopping a 3 damage arrow should cost about 9, cost " + paid);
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
                stats.setOutflow(200);
                ChanneledCasting.request(
                    mage.entity(),
                    CastingHand.MAIN_HAND,
                    SpellIds.FORCEFIELD,
                    new int[] { 4 },
                    ChanneledCasting.Action.REMEMBER);
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a radius 6 field");
                afterRaising[0] = stats.getReserve();
                t.checkNear(300 - 85, afterRaising[0], "raising a radius 6 field costs 85");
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
                t.check(paid > 13 && paid < 17, "a fire charge should cost about 15 at radius 3, cost " + paid);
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
                stats.setOutflow(2);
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
            .waitUntil("the released field fades", () -> field[0].isDead, 30)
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
                    stats.getMaxMental() - MagicConfig.nearbyDeathMentalLoss,
                    stats.getMental(),
                    "mental health after a death nearby");
            })
            .succeed();
    }

    @GameTest(timeout = 140, description = "The reserve refills from the land: magic everywhere, healing on the plains")
    public static void reserveRefillsFromTheLand(TestContext t) {
        TestPlayer mage = mage(t, "Refill", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                double[] weights = MagicEnvironment
                    .weights(t.world(), (int) Math.floor(t.x(0)), (int) Math.floor(t.y(0)), (int) Math.floor(t.z(0)));
                t.checkNear(1, weights[SpellElement.MAGIC.ordinal()], "magic weighs 1 everywhere");
                stats.setReserve(50);
            })
            .waitUntil("the reserve refills", () -> stats.getReserve() > 50.2, 100)
            .succeed();
    }

    @GameTest(timeout = 140, description = "Pressure beyond the inflow is not taken in: it strains the mage")
    public static void pressureBeyondTheInflowStrains(TestContext t) {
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
                // Twenty ticks of an inflow of 0.1, give or take a tick; unchecked, the pressure would give 10
                t.checkBetween(1.5, 2.5, stats.getReserve() - before[0], "only the inflow is taken in");
                t.check(stats.getStamina() < 90, "stamina should keep falling, has " + stats.getStamina());
            })
            .succeed();
    }

    /**
     * A novice with an apprentice wand holding only {@code spell}, and no wand mana. Misfires are off, so outcomes are
     * fixed.
     */
    private static TestPlayer mage(TestContext t, String name, double dx, double dz, ResourceLocation spell) {
        return mage(t, name, dx, dz, spell, ModItems.APPRENTICE_WAND);
    }

    /** As {@link #mage}, grown to an apprentice's outflow of 30, enough for apprentice spells, with this wand. */
    private static TestPlayer apprentice(TestContext t, String name, ResourceLocation spell,
        net.minecraft.item.Item wand) {
        TestPlayer mage = mage(t, name, 0, 0, spell, wand);
        MagicStats.getOrCreate(mage.entity())
            .setOutflow(30);
        return mage;
    }

    /** An advanced mage with an advanced wand holding Forcefield: an outflow of 80 and a full reserve of 300. */
    private static TestPlayer adept(TestContext t, String name) {
        TestPlayer mage = mage(t, name, 0, 0, SpellIds.FORCEFIELD, ModItems.ADVANCED_WAND);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        stats.setOutflow(80);
        stats.setCapacity(300);
        stats.setReserve(300);
        return mage;
    }

    private static TestPlayer mage(TestContext t, String name, double dx, double dz, ResourceLocation spell,
        net.minecraft.item.Item wandItem) {
        double instability = MagicConfig.instabilityScale;
        MagicConfig.instabilityScale = 0;
        t.cleanup(() -> MagicConfig.instabilityScale = instability);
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
    private static SpellCastResult request(TestPlayer mage, int power, int reach) {
        return ChanneledCasting.request(
            mage.entity(),
            CastingHand.MAIN_HAND,
            SpellIds.FIREBALL,
            new int[] { power, reach },
            ChanneledCasting.Action.LAUNCH);
    }

    /** A tap: the shape last used, cast at once. */
    private static void tap(TestContext t, TestPlayer mage) {
        ResourceLocation spell = selected(mage);
        SpellCastResult result = ChanneledCasting.request(
            mage.entity(),
            CastingHand.MAIN_HAND,
            spell,
            WandShapes.of(
                mage.entity(),
                mage.entity()
                    .getHeldItem(),
                spell),
            ChanneledCasting.Action.TAP);
        t.check(result.isSuccess(), "a tap should cast, got " + result);
    }

    /** Cast from charge mode with these steps. */
    private static void launch(TestContext t, TestPlayer mage, ResourceLocation spell, int... steps) {
        SpellCastResult result = ChanneledCasting
            .request(mage.entity(), CastingHand.MAIN_HAND, spell, steps, ChanneledCasting.Action.LAUNCH);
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
