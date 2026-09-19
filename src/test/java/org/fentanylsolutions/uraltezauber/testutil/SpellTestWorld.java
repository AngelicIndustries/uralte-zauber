package org.fentanylsolutions.uraltezauber.testutil;

import net.minecraft.entity.Entity;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

/** Minimal world for state, attribute and save/spawn tests; no chunk generation. */
public final class SpellTestWorld extends World {

    private long testTime;

    public void setTotalWorldTime(long time) {
        testTime = time;
    }

    @Override
    public long getTotalWorldTime() {
        return testTime;
    }

    public SpellTestWorld() {
        super(
            null,
            "spell-test",
            WorldProvider.getProviderForDimension(0),
            new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
            new Profiler());
    }

    @Override
    protected IChunkProvider createChunkProvider() {
        return null;
    }

    @Override
    protected int func_152379_p() {
        return 0;
    }

    @Override
    public Entity getEntityByID(int id) {
        return null;
    }
}
