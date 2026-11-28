package industries.angelic.uraltezauber.mixins.early;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.world.chunk.Chunk;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import industries.angelic.uraltezauber.common.casting.ContinuousSpellSession;
import industries.angelic.uraltezauber.mixininterfaces.IContinuousSpellSessionChunk;

@Mixin(Chunk.class)
public abstract class MixinChunk implements IContinuousSpellSessionChunk {

    @Unique
    private final Map<UUID, ContinuousSpellSession> uraltezauber$continuousSpellSessions = new LinkedHashMap<>();

    @Override
    public Map<UUID, ContinuousSpellSession> uraltezauber$getContinuousSpellSessions() {
        return uraltezauber$continuousSpellSessions;
    }
}
