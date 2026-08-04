package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralSword;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Exact player-only 1.12 Conjure Sword behavior with hardened lifetime data. */
public final class ConjureSwordBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.conjure_sword";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster)) {
            return false;
        }
        if (caster.isSneaking()) {
            if (!dismissSpectralSwords(caster)) {
                return false;
            }
            caster.inventory.markDirty();
            UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CONJURE_SWORD, caster);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 0.8F);
            return true;
        }
        if (hasSpectralSword(caster)) {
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
        ItemStack sword = new ItemStack(ModItems.SPECTRAL_SWORD);
        ConjuredItemData.initialize(
            sword,
            context.getWorld()
                .getTotalWorldTime(),
            lifetime,
            potency);

        int mainHandSlot = PlayerHandCompat.getSlot(caster, CastingHand.MAIN_HAND);
        if (PlayerHandCompat.getItem(caster, CastingHand.MAIN_HAND) == null && mainHandSlot >= 0) {
            PlayerHandCompat.setItem(caster, CastingHand.MAIN_HAND, sword);
        } else if (!caster.inventory.addItemStackToInventory(sword)) {
            return false;
        }
        caster.inventory.markDirty();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CONJURE_SWORD, caster);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }

    static boolean hasSpectralSword(EntityPlayer player) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD) {
                return true;
            }
        }
        for (ItemStack stack : player.inventory.armorInventory) {
            if (stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD) {
                return true;
            }
        }
        ItemStack carried = player.inventory.getItemStack();
        return carried != null && carried.getItem() == ModItems.SPECTRAL_SWORD;
    }

    private static boolean dismissSpectralSwords(EntityPlayer player) {
        long worldTime = player.worldObj.getTotalWorldTime();
        boolean dismissed = beginDismissal(player.inventory.mainInventory, worldTime);
        dismissed |= beginDismissal(player.inventory.armorInventory, worldTime);
        ItemStack carried = player.inventory.getItemStack();
        if (carried != null && carried.getItem() == ModItems.SPECTRAL_SWORD) {
            dismissed |= ConjuredItemData.beginDismissal(carried, worldTime, ItemSpectralSword.TRANSITION_TICKS);
        }
        return dismissed;
    }

    private static boolean beginDismissal(ItemStack[] inventory, long worldTime) {
        boolean dismissed = false;
        for (ItemStack stack : inventory) {
            if (stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD) {
                dismissed |= ConjuredItemData.beginDismissal(stack, worldTime, ItemSpectralSword.TRANSITION_TICKS);
            }
        }
        return dismissed;
    }
}
