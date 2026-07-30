package org.fentanylsolutions.uraltezauber.mixins.early;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityDispenser;

import org.fentanylsolutions.uraltezauber.mixininterfaces.ISpellOwnedDispenser;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TileEntityDispenser.class)
public abstract class MixinTileEntityDispenser implements ISpellOwnedDispenser {

    @Unique
    private static final String URALTEZAUBER_OWNER_MOST = "uraltezauber:spell_owner_most";
    @Unique
    private static final String URALTEZAUBER_OWNER_LEAST = "uraltezauber:spell_owner_least";

    @Unique
    private UUID uraltezauber$spellOwnerId;

    @Override
    public UUID uraltezauber$getSpellOwnerId() {
        return uraltezauber$spellOwnerId;
    }

    @Override
    public void uraltezauber$setSpellOwnerId(UUID ownerId) {
        uraltezauber$spellOwnerId = ownerId;
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"))
    private void uraltezauber$readSpellOwner(NBTTagCompound compound, CallbackInfo callback) {
        if (compound.hasKey(URALTEZAUBER_OWNER_MOST) && compound.hasKey(URALTEZAUBER_OWNER_LEAST)) {
            uraltezauber$spellOwnerId = new UUID(
                compound.getLong(URALTEZAUBER_OWNER_MOST),
                compound.getLong(URALTEZAUBER_OWNER_LEAST));
        } else {
            uraltezauber$spellOwnerId = null;
        }
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"))
    private void uraltezauber$writeSpellOwner(NBTTagCompound compound, CallbackInfo callback) {
        if (uraltezauber$spellOwnerId != null) {
            compound.setLong(URALTEZAUBER_OWNER_MOST, uraltezauber$spellOwnerId.getMostSignificantBits());
            compound.setLong(URALTEZAUBER_OWNER_LEAST, uraltezauber$spellOwnerId.getLeastSignificantBits());
        }
    }
}
