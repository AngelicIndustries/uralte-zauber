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
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.entity.EntityForcefield;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMagicFireball;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.magic.ChannelProfile;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledCasting;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledSpells;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicEnvironment;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

/** In-world tests of the channelled magic prototype, run with {@code /uztest magic}. */
public final class MagicGameTests {

    private MagicGameTests() {}

    @GameTest(description = "A tapped Fireball is paid from the caster's reserve, not the wand")
    public static void tapCastsFromTheReserve(TestContext t) {
        TestPlayer mage = mage(t, "Tap", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                MagicDraw.Result expected = stats.preview(SpellElement.FIRE, fireball.baseCost(fireball.defaults()));
                t.checkNear(10, expected.need(), "a tap's cost");
                tap(t, mage);
                t.checkNear(100 - expected.covered(), stats.getReserve(), "reserve after a tap");
                t.checkNear(100 - expected.staminaDrain(), stats.getStamina(), "stamina after a tap");
                t.check(mana(mage) == 0, "the wand's mana should be untouched");
            })
            .succeed();
    }

    @GameTest(
        description = "A Fireball charged to full power overdraws a novice: past the reserve and stamina, health pays")
    public static void fullPowerOverdrawsIntoHealth(TestContext t) {
        TestPlayer mage = mage(t, "Overdraw", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.FIREBALL, 10, 1);
                // 50 mana against 30 throughput: 30 covered at the very edge, 20 overdrawn
                t.checkNear(70, stats.getReserve(), "reserve after the full draw");
                t.checkNear(0, stats.getStamina(), "stamina after the full draw");
                t.check(mage.health() < 20, "health should pay what stamina could not, has " + mage.health());
                t.check(
                    mage.entity()
                        .isEntityAlive(),
                    "a single full fireball should not kill a healthy novice");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "A charged Fireball flies as charged, and a tap then casts the same shape")
    public static void aTapCastsTheLastShape(TestContext t) {
        TestPlayer mage = mage(t, "Shape", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Plenty to draw on, so the casts are only about the shape
                stats.setThroughput(1000);
                stats.setCapacity(1000);
                stats.setReserve(1000);
                launch(t, mage, SpellIds.FIREBALL, 10, 5);
                t.checkNear(1000 - 62, stats.getReserve(), "full power and reach cost 62");
                List<EntityMagicFireball> fireballs = fireballs(t, mage);
                t.check(fireballs.size() == 1, "one fireball should fly, found " + fireballs.size());
                if (!fireballs.isEmpty()) t.checkNear(
                    15,
                    fireballs.get(0)
                        .getSpellDamage(),
                    "a full fireball's damage");
                t.check(
                    java.util.Arrays.equals(new int[] { 10, 5 }, stats.shapeOf(SpellIds.FIREBALL)),
                    "the shape should be remembered");
                clearCooldown(mage);
                tap(t, mage);
                t.checkNear(1000 - 124, stats.getReserve(), "a tap casts the remembered shape again");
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
                    java.util.Arrays.equals(new int[] { 4, 2 }, stats.shapeOf(SpellIds.FIREBALL)),
                    "the tuning is kept");
                t.check(fireballs(t, mage).isEmpty(), "nothing should be cast");
            })
            .succeed();
    }

    @GameTest(description = "Any other way of casting from the wand taps the shape last cast")
    public static void otherCastsTapTheLastShape(TestContext t) {
        TestPlayer mage = mage(t, "Remember", 0, 0, SpellIds.FIREBALL);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        ChannelProfile fireball = ChanneledSpells.get(SpellIds.FIREBALL);
        double cost = fireball.baseCost(new int[] { 4, 2 });
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                launch(t, mage, SpellIds.FIREBALL, 4, 2);
                t.checkNear(100 - cost, stats.getReserve(), "the launch's cost");
                clearCooldown(mage);
                stats.setReserve(100);
                SpellCastResult tapped = SpellCasting.beginHeldWandCast(
                    mage.entity(),
                    mage.entity()
                        .getHeldItem());
                t.check(tapped.isSuccess(), "a held-wand cast should tap, got " + tapped);
                t.checkNear(100 - cost, stats.getReserve(), "the tap casts the same shape");
            })
            .succeed();
    }

    @GameTest(timeout = 120, description = "A forcefield turns an arrow it can pay for, from its caster's reserve")
    public static void forcefieldStopsWhatItCanPayFor(TestContext t) {
        TestPlayer mage = mage(t, "Field", 0, 0, SpellIds.FORCEFIELD);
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
                t.checkNear(100 - 24, afterRaising[0], "raising a radius 3 field costs 24");
                shoot(t, mage, 8);
            })
            .waitUntil("the arrow meets the field", () -> stats.getReserve() < afterRaising[0] - 10, 60)
            .then(() -> {
                t.check(!field[0].isDead, "the field should hold");
                t.check(mage.health() == 20, "the arrow should not get through, health " + mage.health());
            })
            .succeed();
    }

    @GameTest(
        timeout = 120,
        description = "A blow beyond the caster's throughput shatters the field and comes through weakened")
    public static void forcefieldShattersUnderTooMuch(TestContext t) {
        TestPlayer mage = mage(t, "Shatter", 0, 0, SpellIds.FORCEFIELD);
        MagicStats stats = MagicStats.getOrCreate(mage.entity());
        EntityForcefield[] field = new EntityForcefield[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                tap(t, mage);
                field[0] = t.track(EntityForcefield.sustainedBy(mage.entity()));
                t.check(field[0] != null, "a tap should raise a sustained field");
                stats.setThroughput(2);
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
        TestPlayer mage = mage(t, "Dispel", 0, 0, SpellIds.FORCEFIELD);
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

    @GameTest(timeout = 80, description = "A field its caster can no longer pay for falls")
    public static void upkeepEndsAnUnpaidField(TestContext t) {
        TestPlayer mage = mage(t, "Upkeep", 0, 0, SpellIds.FORCEFIELD);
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

    @GameTest(timeout = 100, description = "The reserve refills from the land: magic everywhere, healing on the plains")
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
            .waitUntil("the reserve refills", () -> stats.getReserve() > 50.5, 60)
            .succeed();
    }

    /** A novice with a wand holding only {@code spell}, and no wand mana. Misfires are off, so outcomes are fixed. */
    private static TestPlayer mage(TestContext t, String name, double dx, double dz, ResourceLocation spell) {
        double instability = MagicConfig.instabilityScale;
        MagicConfig.instabilityScale = 0;
        t.cleanup(() -> MagicConfig.instabilityScale = instability);
        ItemStack stack = new ItemStack(ModItems.APPRENTICE_WAND);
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

    /** A tap: the shape last used, cast at once. */
    private static void tap(TestContext t, TestPlayer mage) {
        ResourceLocation spell = selected(mage);
        SpellCastResult result = ChanneledCasting.request(
            mage.entity(),
            CastingHand.MAIN_HAND,
            spell,
            MagicStats.getOrCreate(mage.entity())
                .shapeOf(spell),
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
