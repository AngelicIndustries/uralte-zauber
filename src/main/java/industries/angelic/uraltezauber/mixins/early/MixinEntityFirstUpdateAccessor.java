package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether an entity has yet to update for the first time on this side. */
@Mixin(Entity.class)
public interface MixinEntityFirstUpdateAccessor {

    @Accessor("firstUpdate")
    boolean uraltezauber$isFirstUpdate();

    @Accessor("firstUpdate")
    void uraltezauber$setFirstUpdate(boolean firstUpdate);
}
