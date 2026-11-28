package industries.angelic.uraltezauber.common.casting;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import industries.angelic.uraltezauber.mixins.early.MixinEntityPlayerItemInUseAccessor;

/** The item a player is using, on either side; vanilla's getter is stripped from a dedicated server. */
public final class ItemsInUse {

    public static ItemStack of(EntityPlayer player) {
        return ((MixinEntityPlayerItemInUseAccessor) player).uraltezauber$getItemInUse();
    }

    private ItemsInUse() {}
}
