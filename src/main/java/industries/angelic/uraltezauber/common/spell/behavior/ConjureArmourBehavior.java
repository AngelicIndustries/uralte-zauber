package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import industries.angelic.uraltezauber.api.item.ConjuredItemData;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SneakCastUndoes;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.item.ItemSpectralArmour;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.SustainedParts;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class ConjureArmourBehavior implements SpellBehavior, PricedSpell, SneakCastUndoes {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        var inventory = caster.inventory;
        for (int slot = 0; slot < 4; slot++) {
            ItemStack worn = inventory.armorInventory[slot];
            if (worn == null && !contains(inventory, armour(slot))) return Price.DIAL;
            if (worn != null && worn.getItem() == armour(slot) && SustainedParts.isSustainedItem(worn))
                return Price.DIAL;
        }
        return Price.refused("message.uraltezauber.cast.no_armour_slot");
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        if (player.isSneaking()) return undo(context);
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.ITEM_LIFETIME, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY) * ConjureItemBehavior.growth(context.getProfile());
        if (duration <= 0 || !fillEmptySlots(
            player.inventory,
            context.getWorld()
                .getTotalWorldTime(),
            duration,
            potency)) return false;
        finishCast(context, player, 1);
        return true;
    }

    @Override
    public boolean undo(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        long time = context.getWorld()
            .getTotalWorldTime();
        InventoryPlayer inventory = player.inventory;
        boolean changed = false;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() instanceof ItemSpectralArmour)
                changed |= ConjuredItemData.beginDismissal(stack, time, 8);
        }
        ItemStack carried = inventory.getItemStack();
        if (carried != null && carried.getItem() instanceof ItemSpectralArmour)
            changed |= ConjuredItemData.beginDismissal(carried, time, 8);
        if (changed) finishCast(context, player, 0.8F);
        return changed;
    }

    /** A sneaking cast only ever dismisses. */
    @Override
    public boolean castsWhenNothingIsUndone() {
        return false;
    }

    private static void finishCast(SpellCastContext context, EntityPlayer player, float pitch) {
        player.inventory.markDirty();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.CONJURE_ARMOUR, player);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.conjure_armour", 1, pitch);
    }

    static boolean fillEmptySlots(InventoryPlayer inventory, long time, int duration) {
        return fillEmptySlots(inventory, time, duration, 1);
    }

    static boolean fillEmptySlots(InventoryPlayer inventory, long time, int duration, double potency) {
        if (duration <= 0) return false;
        boolean changed = false;
        for (int slot = 0; slot < 4; slot++) {
            if (inventory.armorInventory[slot] != null || contains(inventory, armour(slot))) continue;
            ItemStack stack = new ItemStack(armour(slot));
            ConjuredItemData.initialize(stack, time, duration, potency);
            stack.getTagCompound()
                .setTag("ench", new NBTTagList());
            SustainedParts.claimItem(inventory.player, stack);
            inventory.armorInventory[slot] = stack;
            changed = true;
        }
        return changed;
    }

    private static Item armour(int slot) {
        return switch (slot) {
            case 0 -> ModItems.SPECTRAL_BOOTS;
            case 1 -> ModItems.SPECTRAL_LEGGINGS;
            case 2 -> ModItems.SPECTRAL_CHESTPLATE;
            default -> ModItems.SPECTRAL_HELMET;
        };
    }

    private static boolean contains(InventoryPlayer inventory, Item item) {
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == item) return true;
        }
        ItemStack cursor = inventory.getItemStack();
        return cursor != null && cursor.getItem() == item;
    }
}
