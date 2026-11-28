package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import industries.angelic.uraltezauber.client.render.LivingMaterialRenderContext;

/** Substitutes only textures bound from the currently executing living-model call. */
@Mixin(Render.class)
public abstract class MixinRenderLivingMaterialTexture {

    @ModifyArg(
        method = "bindTexture",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureManager;bindTexture("
                + "Lnet/minecraft/util/ResourceLocation;)V"),
        index = 0)
    private ResourceLocation uraltezauber$substituteLivingMaterial(ResourceLocation original) {
        return LivingMaterialRenderContext.substitute(original);
    }
}
