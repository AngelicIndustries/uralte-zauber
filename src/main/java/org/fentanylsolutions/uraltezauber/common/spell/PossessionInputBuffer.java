package org.fentanylsolutions.uraltezauber.common.spell;

import java.util.ArrayDeque;

/** Preserve client simulation steps across packet batching without permitting faster-than-tick movement. */
public final class PossessionInputBuffer {

    @com.github.bsideup.jabel.Desugar
    public record Frame(int sequence, PossessionMovement.Input input) {}

    private final ArrayDeque<Frame> pending = new ArrayDeque<>();
    private long budgetTick = Long.MIN_VALUE;
    private int credits = 2;

    public void add(int sequence, PossessionMovement.Input input) {
        // A disconnected/overproducing client cannot accumulate an unbounded or arbitrarily old backlog.
        if (pending.size() == 40) pending.removeFirst();
        pending.addLast(new Frame(sequence, input));
    }

    public Frame poll(long tick) {
        if (budgetTick == Long.MIN_VALUE) budgetTick = tick;
        if (tick > budgetTick) {
            credits = (int) Math.min(2L, credits + tick - budgetTick);
            budgetTick = tick;
        }
        if (credits == 0 || pending.isEmpty()) return null;
        credits--;
        return pending.removeFirst();
    }

    public void clear() {
        pending.clear();
    }
}
