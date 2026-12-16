package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RendererLivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RendererLivingEntity.class)
public interface MixinRendererLivingEntityModelAccessor {

    @Accessor("mainModel")
    ModelBase uraltezauber$getMainModel();
}
