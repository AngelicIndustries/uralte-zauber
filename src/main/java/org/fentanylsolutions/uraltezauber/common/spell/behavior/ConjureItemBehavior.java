package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SneakCastUndoes;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Shared exact 1.12 player-only conjuration flow, with UZ's animated shift-dismiss extension. */
abstract class ConjureItemBehavior implements SpellBehavior, SneakCastUndoes {

    private final ResourceLocation spellId;
    private final Item item;
    private final int transitionTicks;
    private final String castSound;

    ConjureItemBehavior(ResourceLocation spellId, Item item, int transitionTicks) {
        this.spellId = spellId;
        this.item = item;
        this.transitionTicks = transitionTicks;
        this.castSound = UralteZauber.MODID + ":spell." + spellId.getResourcePath();
    }

    @Override
    public final boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public final boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster)) {
            return false;
        }
        if (caster.isSneaking()) {
            if (!dismissConjuredItems(caster)) {
                return false;
            }
            finishCast(context, caster, 0.8F);
            return true;
        }
        if (hasConjuredItem(caster)) {
            return false;
        }

        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.ITEM_LIFETIME, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime <= 0) {
            return false;
        }
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        ItemStack conjured = new ItemStack(item);
        ConjuredItemData.initialize(
            conjured,
            context.getWorld()
                .getTotalWorldTime(),
            lifetime,
            potency);
        if (!initializeExtras(context, conjured)) return false;

        int mainHandSlot = PlayerHandCompat.getSlot(caster, CastingHand.MAIN_HAND);
        if (PlayerHandCompat.getItem(caster, CastingHand.MAIN_HAND) == null && mainHandSlot >= 0) {
            PlayerHandCompat.setItem(caster, CastingHand.MAIN_HAND, conjured);
        } else if (!caster.inventory.addItemStackToInventory(conjured)) {
            return false;
        }
        finishCast(context, caster, 1);
        return true;
    }

    @Override
    public boolean undo(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster) || !dismissConjuredItems(caster)) return false;
        finishCast(context, caster, 0.8F);
        return true;
    }

    /** A sneaking cast only ever dismisses. */
    @Override
    public boolean castsWhenNothingIsUndone() {
        return false;
    }

    protected boolean initializeExtras(SpellCastContext context, ItemStack stack) {
        return true;
    }

    private void finishCast(SpellCastContext context, EntityPlayer caster, float pitch) {
        caster.inventory.markDirty();
        UralteZauberNetwork.sendSpellEntityEffect(spellId, caster);
        SpellBehaviorEffects.playSound(context, castSound, 1, pitch);
    }

    private boolean hasConjuredItem(EntityPlayer player) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (isMatchingItem(stack)) {
                return true;
            }
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            if (isMatchingItem(stack)) {
                return true;
            }
        }
        return isMatchingItem(player.inventory.getItemStack());
    }

    private boolean dismissConjuredItems(EntityPlayer player) {
        long worldTime = player.worldObj.getTotalWorldTime();
        boolean dismissed = beginDismissal(player.inventory.mainInventory, worldTime);
        dismissed |= beginDismissal(player.inventory.armorInventory, worldTime);
        ItemStack carried = player.inventory.getItemStack();
        if (isMatchingItem(carried)) {
            dismissed |= ConjuredItemData.beginDismissal(carried, worldTime, transitionTicks);
        }
        return dismissed;
    }

    private boolean beginDismissal(ItemStack[] inventory, long worldTime) {
        boolean dismissed = false;
        for (ItemStack stack : inventory) {
            if (isMatchingItem(stack)) {
                dismissed |= ConjuredItemData.beginDismissal(stack, worldTime, transitionTicks);
            }
        }
        return dismissed;
    }

    private boolean isMatchingItem(ItemStack stack) {
        return stack != null && stack.getItem() == item;
    }
}
