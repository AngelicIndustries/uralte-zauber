package industries.angelic.uraltezauber.mixins.late;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import ganymedes01.etfuturum.client.renderer.entity.ChestBoatRenderer;
import ganymedes01.etfuturum.entities.EntityNewBoat;
import industries.angelic.uraltezauber.client.render.ArcaneLockSealRenderer;

/** EFR owns chest placement for each boat/raft; reuse its complete transform instead of approximating it. */
@Mixin(value = ChestBoatRenderer.class, remap = false)
public abstract class MixinChestBoatRendererArcaneSeal {

    @WrapMethod(method = "renderExtraBoatContents")
    private void uraltezauber$contents(EntityNewBoat boat, float partial, Operation<Void> original) {
        Entity previous = ArcaneLockSealRenderer.INSTANCE.swapMobileContext(boat);
        try {
            original.call(boat, partial);
        } finally {
            ArcaneLockSealRenderer.INSTANCE.swapMobileContext(previous);
        }
    }
}
