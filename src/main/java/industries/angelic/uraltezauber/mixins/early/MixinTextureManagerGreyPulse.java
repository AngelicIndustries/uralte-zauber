package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import industries.angelic.uraltezauber.client.render.GreyPulse;
import industries.angelic.uraltezauber.client.render.GreyTextures;

/** Binds the grey copy of each texture while a spell a sneaking click would let go is drawn. */
@Mixin(TextureManager.class)
public abstract class MixinTextureManagerGreyPulse {

    @WrapMethod(method = "bindTexture")
    private void uraltezauber$bindGreyCopy(ResourceLocation location, Operation<Void> original) {
        original.call(location);
        if (GreyPulse.amount() <= 0) return;
        int copy = GreyTextures.copyOf(location);
        if (copy > 0) GL11.glBindTexture(GL11.GL_TEXTURE_2D, copy);
    }
}
