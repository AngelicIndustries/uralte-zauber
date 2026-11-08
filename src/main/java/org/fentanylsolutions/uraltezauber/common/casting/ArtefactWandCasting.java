package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellDiscoverEvent;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.wand.WandProgression;

/** Validates explicit bound spells without changing the selected spell or swapping inventory slots. */
public final class ArtefactWandCasting {

    @com.github.bsideup.jabel.Desugar
    public record Prepared(ItemStack stack, WandItem wand, int slot, ResolvedSpellProfile profile) {

        public boolean pay(EntityPlayerMP player, int amount) {
            return player.capabilities.isCreativeMode
                || WandData.consumeMana(stack, wand.getManaCapacity(stack), wand.getSpellSlotCount(stack), amount);
        }

        public void refund(EntityPlayerMP player, int amount) {
            if (!player.capabilities.isCreativeMode) wand.setMana(stack, wand.getMana(stack) + amount);
        }

        public void complete(EntityPlayerMP player, boolean continuous) {
            if (!continuous && !player.capabilities.isCreativeMode) WandData.setCooldown(
                stack,
                wand.getManaCapacity(stack),
                wand.getSpellSlotCount(stack),
                slot,
                profile.getCooldownTicks());
            WandProgression.awardSuccessfulCast(player, stack, wand, profile);
            SpellDiscovery.discover(
                player,
                profile.getDefinition()
                    .getId(),
                SpellDiscoverEvent.Source.CASTING);
            MinecraftForge.EVENT_BUS.post(
                new SpellCastEvent.Post(SpellCastSource.WAND, profile.getDefinition(), player, profile.getModifiers()));
            UralteZauberNetwork.syncPlayerData(player);
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }
    }

    /**
     * Casts a prepared spell as if from its wand: pays its mana, runs it, and refunds the mana if it fails. On success
     * it completes the cast as {@link Prepared#complete} does.
     */
    public static boolean cast(EntityPlayerMP player, Prepared cast) {
        int cost = cast.profile()
            .getManaCost();
        SpellBehavior behavior = SpellCasting.behaviors()
            .get(
                cast.profile()
                    .getDefinition()
                    .getBehaviorId());
        if (behavior == null || !cast.pay(player, cost)) return false;
        boolean succeeded = false;
        try {
            succeeded = behavior.cast(
                new SpellCastContext(
                    SpellCastOrigin.entity(player, SpellOwnership.resolve(player)),
                    cast.profile(),
                    SpellCastSource.WAND));
        } finally {
            if (!succeeded) cast.refund(player, cost);
        }
        if (succeeded) cast.complete(player, false);
        return succeeded;
    }

    public static List<ItemStack> carriedWands(EntityPlayerMP player) {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(player.getHeldItem());
        for (int i = 0; i < 9; i++)
            if (i != player.inventory.currentItem) stacks.add(player.inventory.mainInventory[i]);
        stacks.add(PlayerHandCompat.getItem(player, CastingHand.OFF_HAND));
        return stacks;
    }

    public static Prepared find(EntityPlayerMP player, ResourceLocation spell) {
        for (ItemStack stack : carriedWands(player)) {
            Prepared prepared = inspect(player, stack, spell);
            if (prepared != null) return prepared;
        }
        return null;
    }

    /** Read-only and event-free, also usable for an escrowed resurrection wand while its owner is dead. */
    public static Prepared inspect(EntityPlayerMP player, ItemStack stack, ResourceLocation spell) {
        if (stack == null || stack.stackSize <= 0 || !(stack.getItem() instanceof WandItem wand)) return null;
        var definition = SpellDataManager.current()
            .get(spell);
        if (definition == null || !SpellCastSource.WAND.isEnabledFor(definition)
            || definition.getTier()
                .ordinal()
                > wand.getTier(stack)
                    .ordinal())
            return null;
        int slot = WandData.getSpells(stack, wand.getSpellSlotCount(stack))
            .indexOf(spell);
        if (slot < 0 || !player.capabilities.isCreativeMode
            && WandData.getCooldown(stack, wand.getSpellSlotCount(stack), slot) > 0) return null;
        var profile = ResolvedSpellProfile
            .resolve(definition, WandProgression.calculateCastModifiers(player, stack, wand, definition));
        return !player.capabilities.isCreativeMode && wand.getMana(stack) < profile.getManaCost() ? null
            : new Prepared(stack, wand, slot, profile);
    }

    public static Prepared prepare(EntityPlayerMP player, Prepared candidate) {
        if (candidate == null || player.worldObj == null || player.worldObj.isRemote) return null;
        var pre = new SpellCastEvent.Pre(
            SpellCastSource.WAND,
            candidate.profile.getDefinition(),
            player,
            candidate.profile.getModifiers());
        if (MinecraftForge.EVENT_BUS.post(pre)) return null;
        var profile = pre.getProfile();
        return !player.capabilities.isCreativeMode && candidate.wand.getMana(candidate.stack) < profile.getManaCost()
            ? null
            : new Prepared(candidate.stack, candidate.wand, candidate.slot, profile);
    }

    private ArtefactWandCasting() {}
}
