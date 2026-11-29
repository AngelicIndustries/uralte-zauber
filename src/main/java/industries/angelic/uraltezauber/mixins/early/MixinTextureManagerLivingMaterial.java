package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import industries.angelic.uraltezauber.client.render.LivingMaterialRenderContext;

/** Carries a statue's material skin to models that bind their textures without going through Render. */
@Mixin(TextureManager.class)
public abstract class MixinTextureManagerLivingMaterial {

    @ModifyVariable(method = "bindTexture", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation uraltezauber$substituteLivingMaterial(ResourceLocation texture) {
        return LivingMaterialRenderContext.substituteDirect(texture);
    }
}
