package industries.angelic.uraltezauber.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import industries.angelic.uraltezauber.client.render.CrystalFlowerRenderer;
import industries.angelic.uraltezauber.common.block.BlockCrystalFlower;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;

/** Keep render type 1 for vanilla flower pots. Only a tapped flower in the ground needs a different mesh. */
@Mixin(RenderBlocks.class)
public abstract class MixinCrystalFlower {

    @Inject(method = "renderCrossedSquares", at = @At("HEAD"), cancellable = true)
    private void uraltezauber$wilt(Block block, int x, int y, int z, CallbackInfoReturnable<Boolean> result) {
        if (!(block instanceof BlockCrystalFlower)) return;
        RenderBlocks renderer = (RenderBlocks) (Object) this;
        IBlockAccess world = renderer.blockAccess;
        if (renderer.hasOverrideBlockTexture() || world == null
            || !block.hasTileEntity(world.getBlockMetadata(x, y, z))
            || !(world.getTileEntity(x, y, z) instanceof TileEntityRawCrystal flower)
            || flower.stage() < 0) return;
        CrystalFlowerRenderer.render(world, x, y, z, block, (float) (1 - flower.fraction()));
        result.setReturnValue(true);
    }
}
