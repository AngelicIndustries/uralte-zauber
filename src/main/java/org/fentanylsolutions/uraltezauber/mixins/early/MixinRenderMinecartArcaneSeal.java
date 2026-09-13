package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.RenderMinecart;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityMinecartChest;

import org.fentanylsolutions.uraltezauber.client.render.ArcaneLockSealRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** Lets the ordinary chest renderer capture the exact nested display-block transform. */
@Mixin(RenderMinecart.class)
public abstract class MixinRenderMinecartArcaneSeal {

    @Shadow
    protected RenderBlocks field_94145_f;

    @WrapMethod(method = "func_147910_a")
    private void uraltezauber$contents(EntityMinecart cart, float partial, Block block, int metadata,
        Operation<Void> original) {
        boolean capture = cart instanceof EntityMinecartChest
            && ArcaneLockSealRenderer.INSTANCE.needsMobileCapture(cart);
        Entity previous = ArcaneLockSealRenderer.INSTANCE.swapMobileContext(capture ? cart : null);
        var previousAccess = field_94145_f.blockAccess;
        try {
            // Angelica can otherwise replay an inventory display list without invoking the chest hook.
            // Only bypass it while a seal is actually animating; ordinary minecarts retain their cache.
            if (capture) field_94145_f.blockAccess = cart.worldObj;
            original.call(cart, partial, block, metadata);
        } finally {
            field_94145_f.blockAccess = previousAccess;
            ArcaneLockSealRenderer.INSTANCE.swapMobileContext(previous);
        }
    }
}
