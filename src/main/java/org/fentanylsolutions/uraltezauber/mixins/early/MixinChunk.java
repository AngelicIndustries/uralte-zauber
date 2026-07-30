package org.fentanylsolutions.uraltezauber.mixins.early;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.chunk.Chunk;

import org.fentanylsolutions.uraltezauber.common.casting.ContinuousSpellSession;
import org.fentanylsolutions.uraltezauber.mixininterfaces.IContinuousSpellSessionChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Chunk.class)
public abstract class MixinChunk implements IContinuousSpellSessionChunk {

    @Unique
    private final Map<UUID, ContinuousSpellSession> uraltezauber$continuousSpellSessions = new LinkedHashMap<>();

    @Override
    public Map<UUID, ContinuousSpellSession> uraltezauber$getContinuousSpellSessions() {
        return uraltezauber$continuousSpellSessions;
    }
}
