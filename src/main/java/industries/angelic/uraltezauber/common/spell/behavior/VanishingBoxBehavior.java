package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;

/** Remote access to the player's existing vanilla Ender Chest; no second inventory. */
public final class VanishingBoxBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || player.getInventoryEnderChest() == null)
            return false;
        player.displayGUIChest(player.getInventoryEnderChest());
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.vanishing_box", 1, 1);
        return true;
    }
}
