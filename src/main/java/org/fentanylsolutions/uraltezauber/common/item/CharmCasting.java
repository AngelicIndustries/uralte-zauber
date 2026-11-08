package org.fentanylsolutions.uraltezauber.common.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.ArtefactWandCasting;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPocketFurnace;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.PocketFurnaceStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Charms that cast a spell by themselves from a wand on the hotbar that has it bound, paying its mana and cooldown as
 * a cast would: Bottomless Provisions and Metallurgist's Mark.
 */
public final class CharmCasting {

    public static final CharmCasting INSTANCE = new CharmCasting();
    private static final int FEEDING_INTERVAL = 100;
    private static final String FURNACE_SOUND = "uraltezauber:entity.pocket_furnace.complete";

    /** Bottomless Provisions checks every 5 seconds. */
    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof EntityPlayerMP player)
            || !player.isEntityAlive()
            || player.ticksExisted % FEEDING_INTERVAL != 0
            || !ArtefactAccess.isActive(player, ModItems.CHARM_FEEDING)) return;
        // The larger meal first, as long as none of it would go to waste
        if (!feed(player, SpellIds.SATIETY)) feed(player, SpellIds.REPLENISH_HUNGER);
    }

    /** Metallurgist's Mark checks whenever the player picks something up. */
    @SubscribeEvent
    public void pickup(PlayerEvent.ItemPickupEvent event) {
        if (event.player instanceof EntityPlayerMP player && player.isEntityAlive()
            && ArtefactAccess.isActive(player, ModItems.CHARM_AUTO_SMELT)) smelt(player);
    }

    /** Casts a feeding spell if the player is hungry enough to use all it restores. */
    static boolean feed(EntityPlayerMP player, ResourceLocation spell) {
        var candidate = ArtefactWandCasting.find(player, spell);
        if (candidate == null || player.getFoodStats()
            .getFoodLevel() > 20 - hunger(candidate)) return false;
        var cast = ArtefactWandCasting.prepare(player, candidate);
        return cast != null && ArtefactWandCasting.cast(player, cast);
    }

    private static int hunger(ArtefactWandCasting.Prepared cast) {
        return cast.profile()
            .scale(BuiltInSpellProperties.HUNGER_POINTS, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR);
    }

    /**
     * Smelts a full Pocket Furnace batch straight from the inventory, once the player carries enough smeltable items
     * for one, so that no mana goes to a part batch. Results that don't fit are dropped at the player's feet.
     */
    static boolean smelt(EntityPlayerMP player) {
        var candidate = ArtefactWandCasting.find(player, SpellIds.POCKET_FURNACE);
        if (candidate == null || smeltable(player) < capacity(candidate)) return false;
        var cast = ArtefactWandCasting.prepare(player, candidate);
        if (cast == null || !cast.pay(
            player,
            cast.profile()
                .getManaCost()))
            return false;
        int remaining = capacity(cast);
        ItemStack[] inventory = player.inventory.mainInventory;
        for (int slot = 0; slot < inventory.length && remaining > 0; slot++) {
            ItemStack stack = inventory[slot];
            if (!EntityPocketFurnace.canSmelt(stack)) continue;
            ItemStack result = FurnaceRecipes.smelting()
                .getSmeltingResult(stack)
                .copy();
            int count = Math.min(remaining, stack.stackSize);
            stack.stackSize -= count;
            if (stack.stackSize <= 0) inventory[slot] = null;
            remaining -= count;
            List<ItemStack> outputs = EntityPocketFurnace.createOutputStacks(result, count);
            for (ItemStack output : outputs) if (!player.inventory.addItemStackToInventory(output))
                player.dropPlayerItemWithRandomChoice(output, false);
        }
        player.worldObj.playSoundAtEntity(player, FURNACE_SOUND, 1, 1);
        cast.complete(player, false);
        return true;
    }

    private static int capacity(ArtefactWandCasting.Prepared cast) {
        return PocketFurnaceStats.resolve(cast.profile())
            .getCapacity();
    }

    private static int smeltable(EntityPlayerMP player) {
        int count = 0;
        for (ItemStack stack : player.inventory.mainInventory)
            if (EntityPocketFurnace.canSmelt(stack)) count += stack.stackSize;
        return count;
    }

    private CharmCasting() {}
}
