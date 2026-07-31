package org.fentanylsolutions.uraltezauber.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Claim-gates only the snow trails produced by spell-owned snow golems. */
@Mixin(EntitySnowman.class)
public abstract class MixinEntitySnowman {

    @Redirect(
        method = "onLivingUpdate",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;setBlock(IIILnet/minecraft/block/Block;)Z"),
        require = 1)
    private boolean uraltezauber$protectSummonedSnowTrail(World world, int x, int y, int z, Block block) {
        EntitySnowman self = (EntitySnowman) (Object) this;
        if (self instanceof ISpellOwned owned && !SpellProtections.canEditBlock(ownedOwner(owned), world, x, y, z)) {
            return false;
        }
        return world.setBlock(x, y, z, block);
    }

    private static OwnerIdentity ownedOwner(ISpellOwned owned) {
        Entity loadedOwner = owned.getSpellOwnerEntity();
        return loadedOwner == null ? OwnerIdentity.of(owned.getSpellOwnerId())
            : OwnerIdentity.of(owned.getSpellOwnerId(), loadedOwner);
    }
}
