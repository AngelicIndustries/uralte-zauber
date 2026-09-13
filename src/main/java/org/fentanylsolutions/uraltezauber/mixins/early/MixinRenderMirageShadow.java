package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;

import org.fentanylsolutions.uraltezauber.client.render.MirageDisplacement;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

/** Keep vanilla shadow/fire layers with the visible illusion, not at the concealed real position. */
@Mixin(Render.class)
public abstract class MixinRenderMirageShadow {

    @WrapMethod(method = "doRenderShadowAndFire")
    private void uraltezauber$moveIllusionLayers(Entity entity, double x, double y, double z, float yaw, float partial,
        Operation<Void> original) {
        if (entity instanceof EntityLivingBase living) {
            var offset = MirageDisplacement.of(living, partial);
            if (offset != null) {
                x += offset.x();
                y += offset.y();
                z += offset.z();
            }
        }
        original.call(entity, x, y, z, yaw, partial);
    }
}
