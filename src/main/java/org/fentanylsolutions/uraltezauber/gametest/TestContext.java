package org.fentanylsolutions.uraltezauber.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

/**
 * What a game test works with: an arena, the entities and test players it spawns, and a sequence of steps.
 *
 * <p>
 * Coordinates are relative to the arena's centre. {@code dy = 0} is the first layer of air above the floor, so the
 * floor itself is {@code dy = -1}. Entities spawn standing on the floor.
 */
public final class TestContext {

    private final String name;
    private final WorldServer world;
    private final int originX;
    private final int originY;
    private final int originZ;
    private final List<Entity> spawned = new ArrayList<>();
    private final List<TestPlayer> players = new ArrayList<>();
    private final List<Check> checks = new ArrayList<>();
    private final List<Runnable> cleanups = new ArrayList<>();
    private Sequence sequence;
    private long ticks;

    TestContext(String name, WorldServer world, int originX, int originY, int originZ) {
        this.name = name;
        this.world = world;
        this.originX = originX;
        this.originY = originY;
        this.originZ = originZ;
    }

    public String name() {
        return name;
    }

    public WorldServer world() {
        return world;
    }

    /** Ticks since the test started. */
    public long tick() {
        return ticks;
    }

    public double x(double dx) {
        return originX + 0.5 + dx;
    }

    public double y(double dy) {
        return originY + dy;
    }

    public double z(double dz) {
        return originZ + 0.5 + dz;
    }

    public void setBlock(int dx, int dy, int dz, Block block) {
        world.setBlock(originX + dx, originY + dy, originZ + dz, block);
    }

    /** Fills the box between two corners, inclusive. */
    public void fill(int dx1, int dy1, int dz1, int dx2, int dy2, int dz2, Block block) {
        for (int x = Math.min(dx1, dx2); x <= Math.max(dx1, dx2); x++) {
            for (int y = Math.min(dy1, dy2); y <= Math.max(dy1, dy2); y++) {
                for (int z = Math.min(dz1, dz2); z <= Math.max(dz1, dz2); z++) {
                    setBlock(x, y, z, block);
                }
            }
        }
    }

    /** Spawns an entity on the floor, facing {@code yaw}; it is removed when the test ends. */
    public <E extends Entity> E spawn(Function<World, E> factory, double dx, double dz, float yaw) {
        E entity = factory.apply(world);
        entity.setLocationAndAngles(x(dx), originY, z(dz), yaw, 0f);
        world.spawnEntityInWorld(entity);
        spawned.add(entity);
        return entity;
    }

    public <E extends Entity> E spawn(Function<World, E> factory, double dx, double dz) {
        return spawn(factory, dx, dz, 0f);
    }

    /** Tracks an entity the test created some other way, such as a spell, so it is removed afterwards. */
    public <E extends Entity> E track(E entity) {
        spawned.add(entity);
        return entity;
    }

    /** A scripted survival player standing on the floor. */
    public TestPlayer player(String playerName, double dx, double dz) {
        TestPlayer player = TestPlayer.spawn(world, playerName, x(dx), originY, z(dz));
        players.add(player);
        return player;
    }

    /** Takes over a player the server made from a test player, e.g. on respawn, so it is ticked and removed. */
    public TestPlayer adopt(EntityPlayerMP entity) {
        TestPlayer player = TestPlayer.adopt(entity);
        players.add(player);
        return player;
    }

    /** Runs when the test ends, passed or not, e.g. to restore a config value the test changed. */
    public void cleanup(Runnable action) {
        cleanups.add(action);
    }

    /** Fails the test unless {@code condition} holds. */
    public void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestFailure(message);
        }
    }

    /** Fails the test unless {@code actual} is within 0.01 of {@code expected}. */
    public void checkNear(double expected, double actual, String what) {
        if (Math.abs(expected - actual) > 0.01) {
            throw new GameTestFailure(what + ": expected " + expected + ", got " + actual);
        }
    }

    /** Fails the test unless {@code value} is within {@code [min, max]}. */
    public void checkBetween(double min, double max, double value, String what) {
        if (value < min || value > max) {
            throw new GameTestFailure(what + ": expected " + min + " to " + max + ", got " + value);
        }
    }

    public void fail(String message) {
        throw new GameTestFailure(message);
    }

    /** Checked every tick for the whole test; the test fails the first time it doesn't hold. */
    public void always(String what, BooleanSupplier condition) {
        checks.add(new Check(what, condition));
    }

    /** The test's steps. A test has exactly one sequence, which must end with {@link Sequence#succeed()}. */
    public Sequence sequence() {
        if (sequence != null) {
            throw new IllegalStateException("A test has one sequence");
        }
        sequence = new Sequence();
        return sequence;
    }

    List<Entity> spawned() {
        return Collections.unmodifiableList(spawned);
    }

    List<TestPlayer> players() {
        return Collections.unmodifiableList(players);
    }

    List<Runnable> cleanups() {
        return Collections.unmodifiableList(cleanups);
    }

    Sequence currentSequence() {
        return sequence;
    }

    /** Advances one tick; returns true once the sequence succeeded. */
    boolean advance() {
        ticks++;
        for (TestPlayer player : players) {
            player.tick();
        }
        for (Check check : checks) {
            if (!check.condition.getAsBoolean()) {
                throw new GameTestFailure("no longer true: " + check.what);
            }
        }
        return sequence.advance(ticks);
    }

    private static final class Check {

        final String what;
        final BooleanSupplier condition;

        Check(String what, BooleanSupplier condition) {
            this.what = what;
            this.condition = condition;
        }
    }

    /**
     * Steps run in order. Waits and conditions take ticks; actions run at once, so several can run in one tick. A
     * condition can have its own deadline.
     */
    public static final class Sequence {

        private final List<Step> steps = new ArrayList<>();
        private int index;
        private long stepStartedAt = -1;
        private boolean complete;

        public Sequence waitTicks(int ticks) {
            steps.add(new Step("waiting " + ticks + " ticks", null, null, ticks, false));
            return this;
        }

        public Sequence then(Runnable action) {
            steps.add(new Step("an action", action, null, 0, false));
            return this;
        }

        public Sequence waitUntil(String what, BooleanSupplier condition) {
            return waitUntil(what, condition, 0);
        }

        /** Fails if {@code condition} doesn't hold within {@code withinTicks}; 0 means only the test's timeout. */
        public Sequence waitUntil(String what, BooleanSupplier condition, int withinTicks) {
            steps.add(new Step(what, null, condition, withinTicks, false));
            return this;
        }

        public void succeed() {
            steps.add(new Step("success", null, null, 0, true));
        }

        /** What the sequence is waiting for, for timeout messages. */
        String waitingFor() {
            return index < steps.size() ? steps.get(index).what : "nothing";
        }

        boolean advance(long now) {
            while (index < steps.size()) {
                Step step = steps.get(index);
                if (stepStartedAt < 0) {
                    stepStartedAt = now;
                }
                long waited = now - stepStartedAt;
                if (step.succeed) {
                    complete = true;
                    return true;
                } else if (step.action != null) {
                    step.action.run();
                } else if (step.condition != null) {
                    if (!step.condition.getAsBoolean()) {
                        if (step.ticks > 0 && waited >= step.ticks) {
                            throw new GameTestFailure("not within " + step.ticks + " ticks: " + step.what);
                        }
                        return false;
                    }
                } else if (waited < step.ticks) {
                    return false;
                }
                index++;
                stepStartedAt = -1;
            }
            if (!complete) {
                throw new GameTestFailure("the sequence ended without succeed()");
            }
            return true;
        }

        private static final class Step {

            final String what;
            final Runnable action;
            final BooleanSupplier condition;
            final int ticks;
            final boolean succeed;

            Step(String what, Runnable action, BooleanSupplier condition, int ticks, boolean succeed) {
                this.what = what;
                this.action = action;
                this.condition = condition;
                this.ticks = ticks;
                this.succeed = succeed;
            }
        }
    }
}
