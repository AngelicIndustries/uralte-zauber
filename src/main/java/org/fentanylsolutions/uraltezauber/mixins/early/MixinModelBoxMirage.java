package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.TexturedQuad;

import org.fentanylsolutions.uraltezauber.mixininterfaces.IMirageModelBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ModelBox.class)
public abstract class MixinModelBoxMirage implements IMirageModelBox {

    @Override
    @Accessor("quadList")
    public abstract TexturedQuad[] uraltezauber$quads();
}
