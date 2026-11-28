package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.TexturedQuad;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import industries.angelic.uraltezauber.mixininterfaces.IMirageModelBox;

@Mixin(ModelBox.class)
public abstract class MixinModelBoxMirage implements IMirageModelBox {

    @Override
    @Accessor("quadList")
    public abstract TexturedQuad[] uraltezauber$quads();
}
