package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes the stack a block drops when broken with Silk Touch, for Mine with a Moonstone Orb. */
@Mixin(Block.class)
public interface MixinBlockSilkDrop {

    @Invoker("createStackedBlock")
    ItemStack uraltezauber$createStackedBlock(int metadata);
}
