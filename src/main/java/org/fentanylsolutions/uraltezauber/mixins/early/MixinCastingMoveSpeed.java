package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.client.entity.EntityPlayerSP;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpellScroll;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Using an item slows the player to a fifth of their speed. An Icarus Medallion's wearer keeps four fifths of it while
 * casting from a wand or scroll. Movement is the client's own, so this is all it takes.
 */
@Mixin(EntityPlayerSP.class)
public abstract class MixinCastingMoveSpeed {

    private static final float ICARUS_SPEED = 0.8F;

    // Ordinals 0 and 1 scale strafing and forward movement; the later 0.2F constants are the sneak height
    @ModifyConstant(
        method = "onLivingUpdate",
        constant = { @Constant(floatValue = 0.2F, ordinal = 0), @Constant(floatValue = 0.2F, ordinal = 1) })
    private float uraltezauber$castAtNearFullSpeed(float slowdown) {
        EntityPlayerSP player = (EntityPlayerSP) (Object) this;
        ItemStack using = player.getItemInUse();
        return using != null && (using.getItem() instanceof WandItem || using.getItem() instanceof ItemSpellScroll)
            && ArtefactAccess.isActive(player, ModItems.CHARM_MOVE_SPEED) ? ICARUS_SPEED : slowdown;
    }
}
