package org.fentanylsolutions.uraltezauber.gametest;

import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.carried;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.droppedItems;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.revived;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.wand;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;

import org.dimdev.dimdoors.DimDoors;
import org.dimdev.dimdoors.config.DDProperties;
import org.dimdev.dimdoors.config.DDWorldProperties;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * In-world tests of the Dimensional Doors integration, run with {@code /uztest dimdoors}. Registered only when
 * Dimensional Doors is loaded.
 */
public final class DimDoorsGameTests {

    private DimDoorsGameTests() {}

    @GameTest(timeout = 400, description = "Where Limbo takes the dead, the Immortal still offers its revival")
    public static void immortalKeepsItsRevivalWhereLimboTakesTheDead(TestContext t) {
        limboTakesEveryDeath(t);
        AmuletGameTests.withoutGraves(t);
        EntityPlayerMP dead = immortalDies(t);
        EntityPlayerMP[] alive = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> die(t, dead))
            .waitTicks(205)
            .then(() -> {
                AmuletResurrection.request(dead);
                alive[0] = revived(t, dead);
                t.check(alive[0] != null, "the player should be revived");
                t.adopt(alive[0]);
            })
            .waitTicks(5)
            .then(() -> {
                t.check(alive[0].dimension == 0, "a resurrected player should not be sent to Limbo");
                t.check(carried(alive[0], ModItems.MASTER_WAND).size() == 1, "the wand should come back");
            })
            .succeed();
    }

    @GameTest(timeout = 100, description = "Respawning instead of using the Immortal's revival leads to Limbo")
    public static void respawningInsteadOfRevivingLeadsToLimbo(TestContext t) {
        limboTakesEveryDeath(t);
        AmuletGameTests.withoutGraves(t);
        EntityPlayerMP dead = immortalDies(t);
        EntityPlayerMP[] respawned = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                die(t, dead);
                respawned[0] = MinecraftServer.getServer()
                    .getConfigurationManager()
                    .respawnPlayer(dead, 0, false);
                t.adopt(respawned[0]);
            })
            .waitUntil(
                "the respawned player arrives in Limbo",
                () -> respawned[0].dimension == DimDoors.properties.LimboDimensionID,
                5)
            .then(() -> t.check(droppedItems(t, ModItems.MASTER_WAND) == 1, "the held-back wand should be dropped"))
            .succeed();
    }

    @GameTest(description = "Limbo takes an Immortal wearer whose wand can't pay for Resurrection at once")
    public static void limboTakesImmortalWearersWithoutUsableWand(TestContext t) {
        limboTakesEveryDeath(t);
        AmuletGameTests.withoutGraves(t);
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        ItemStack drained = wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION);
        ((WandItem) drained.getItem()).setMana(drained, 100);
        player.carry(1, drained)
            .equip(ModItems.AMULET_RESURRECTION);
        EntityPlayerMP entity = player.entity();
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                entity.attackEntityFrom(DamageSource.generic, 1000);
                t.check(entity.isEntityAlive(), "Limbo should take the place of death at once");
            })
            .waitUntil("the player arrives in Limbo", () -> entity.dimension == DimDoors.properties.LimboDimensionID, 5)
            .succeed();
    }

    /** An Immortal wearer carrying a charged Resurrection wand and some dirt, on the server's player list. */
    private static EntityPlayerMP immortalDies(TestContext t) {
        TestPlayer player = t.player("Immortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .carry(5, new ItemStack(Blocks.dirt))
            .equip(ModItems.AMULET_RESURRECTION);
        return player.entity();
    }

    private static void die(TestContext t, EntityPlayerMP player) {
        player.attackEntityFrom(DamageSource.generic, 1000);
        t.check(!player.isEntityAlive(), "the player should die, with a death screen, rather than go to Limbo");
        t.check(
            droppedItems(t, Item.getItemFromBlock(Blocks.dirt)) == 1,
            "the other items should drop as in an ordinary death");
        t.check(droppedItems(t, ModItems.MASTER_WAND) == 0, "the Resurrection wand should be held back");
    }

    @GameTest(description = "With Universal Limbo, a player without the Immortal still goes to Limbo")
    public static void limboTakesPlayersWithoutTheImmortal(TestContext t) {
        limboTakesEveryDeath(t);
        AmuletGameTests.withoutGraves(t);
        TestPlayer player = t.player("Mortal", 0, 0)
            .list();
        player.carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION));
        EntityPlayerMP entity = player.entity();
        t.sequence()
            .waitTicks(2)
            .then(() -> entity.attackEntityFrom(DamageSource.generic, 1000))
            .waitUntil("the player arrives in Limbo", () -> entity.dimension == DimDoors.properties.LimboDimensionID, 5)
            .then(() -> {
                t.check(entity.isEntityAlive(), "Limbo should take the place of death");
                t.check(droppedItems(t, ModItems.MASTER_WAND) == 1, "the wand should drop where the player died");
            })
            .succeed();
    }

    /**
     * Limbo as Adventura Arcana sets it up: every death outside Limbo goes there, and the inventory stays behind.
     * With Limbo returning the inventory, Universal Limbo leaves deaths outside pockets alone.
     */
    static void limboTakesEveryDeath(TestContext t) {
        universalLimbo(t, true);
        set(t, DDProperties.class, DimDoors.properties, "LimboReturnsInventoryEnabled", false);
    }

    /** Sets the world's Universal Limbo for one test. */
    static void universalLimbo(TestContext t, boolean enabled) {
        set(t, DDWorldProperties.class, DimDoors.worldProperties, "UniversalLimboEnabled", enabled);
    }

    /** Dimensional Doors reads its settings once, into final fields, so a test changes them reflectively. */
    private static <T> void set(TestContext t, Class<? super T> type, T settings, String field, boolean value) {
        boolean previous = ReflectionHelper.getPrivateValue(type, settings, field);
        ReflectionHelper.setPrivateValue(type, settings, value, field);
        t.cleanup(() -> ReflectionHelper.setPrivateValue(type, settings, previous, field));
    }
}
