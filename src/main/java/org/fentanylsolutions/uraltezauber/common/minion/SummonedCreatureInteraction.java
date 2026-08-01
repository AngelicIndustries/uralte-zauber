package org.fentanylsolutions.uraltezauber.common.minion;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.spell.SpellContainerItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;

/** Shared owner-only interaction behavior for temporary summoned creatures. */
public final class SummonedCreatureInteraction {

    /**
     * Dismisses a minion when its owner sneak-interacts while holding its
     * summoning spell. Returning true consumes the interaction on both sides,
     * preventing the held item from casting or consuming resources as well.
     */
    public static boolean tryDismiss(ISummonedCreature creature, EntityPlayer player) {
        Objects.requireNonNull(creature, "creature");
        Objects.requireNonNull(player, "player");
        if (!canDismiss(
            creature.getSpellOwnerId(),
            player.getUniqueID(),
            player.isSneaking(),
            creature.getSummoningSpellId(),
            player.getHeldItem())) {
            return false;
        }
        if (!player.worldObj.isRemote) {
            creature.dismiss();
        }
        return true;
    }

    static boolean canDismiss(UUID ownerId, UUID playerId, boolean sneaking, ResourceLocation summoningSpell,
        ItemStack held) {
        return sneaking && Objects.equals(ownerId, playerId)
            && summoningSpell != null
            && summoningSpell.equals(getHeldSpellId(held));
    }

    static ResourceLocation getHeldSpellId(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        if (stack.getItem() instanceof WandItem wand) {
            return WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack));
        }
        if (stack.getItem() instanceof SpellContainerItem container) {
            return container.getSpellId(stack);
        }
        return null;
    }

    private SummonedCreatureInteraction() {}
}
