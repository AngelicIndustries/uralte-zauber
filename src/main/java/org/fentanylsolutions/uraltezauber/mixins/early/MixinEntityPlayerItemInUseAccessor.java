package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The item a player is using, on either side: {@code EntityPlayer#getItemInUse} exists only on the client. */
@Mixin(EntityPlayer.class)
public interface MixinEntityPlayerItemInUseAccessor {

    @Accessor("itemInUse")
    ItemStack uraltezauber$getItemInUse();
}
