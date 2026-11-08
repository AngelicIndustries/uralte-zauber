package org.fentanylsolutions.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.wand.WandSelection;

public final class CommandWand extends CommandBase {

    private static final List<String> OPERATIONS = Arrays
        .asList("set", "clear", "select", "list", "progression", "mana");

    @Override
    public String getCommandName() {
        return "uzwand";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.wand.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        HeldWand heldWand = getHeldWand(sender);
        if (arguments.length == 1 && "list".equals(arguments[0])) {
            list(sender, heldWand);
            return;
        }
        if ((arguments.length == 1 || arguments.length == 2) && "mana".equals(arguments[0])) {
            mana(sender, heldWand, arguments.length == 2 ? arguments[1] : null);
            return;
        }
        if (arguments.length == 1 && "progression".equals(arguments[0])) {
            progression(sender, heldWand, null);
            return;
        }
        if (arguments.length == 2 && "clear".equals(arguments[0])) {
            set(sender, heldWand, arguments[1], WandData.EMPTY_SPELL);
            return;
        }
        if (arguments.length == 2 && "select".equals(arguments[0])) {
            select(sender, heldWand, arguments[1]);
            return;
        }
        if (arguments.length == 3 && "set".equals(arguments[0])) {
            set(sender, heldWand, arguments[1], parseSpell(arguments[2]));
            return;
        }
        if (arguments.length == 2 && "progression".equals(arguments[0])) {
            progression(sender, heldWand, arguments[1]);
            return;
        }
        throw new CommandException(getCommandUsage(sender));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) {
            return getListOfStringsFromIterableMatchingLastWord(arguments, OPERATIONS);
        }
        if (arguments.length == 2 && !"list".equals(arguments[0])) {
            return getListOfStringsFromIterableMatchingLastWord(arguments, slotNames());
        }
        if (arguments.length == 3 && "set".equals(arguments[0])) {
            List<String> spellIds = SpellDataManager.current()
                .values()
                .stream()
                .filter(definition -> definition.isAvailableFrom(SpellAvailability.WANDS))
                .map(
                    definition -> definition.getId()
                        .toString())
                .collect(Collectors.toList());
            return getListOfStringsFromIterableMatchingLastWord(arguments, spellIds);
        }
        return null;
    }

    private static void set(ICommandSender sender, HeldWand heldWand, String slotArgument, ResourceLocation spellId) {
        int slot = parseSlot(sender, slotArgument, heldWand.slotCount);
        SpellDefinition definition = SpellDataManager.current()
            .get(spellId);
        if (definition == null) {
            throw new CommandException("commands.uraltezauber.wand.unknown_spell", spellId);
        }
        if (!definition.isAvailableFrom(SpellAvailability.WANDS)) {
            throw new CommandException("commands.uraltezauber.wand.source_disabled", spellId);
        }
        if (definition.getTier()
            .ordinal()
            > heldWand.wand.getTier(heldWand.stack)
                .ordinal()) {
            throw new CommandException("commands.uraltezauber.wand.tier_too_low", spellId);
        }

        WandData.setSpell(heldWand.stack, heldWand.capacity, heldWand.slotCount, slot, spellId);
        WandSelection.syncHeldItem(heldWand.player);
        sender.addChatMessage(new ChatComponentTranslation("commands.uraltezauber.wand.set", slot + 1, spellId));
    }

    private static void select(ICommandSender sender, HeldWand heldWand, String slotArgument) {
        int slot = parseSlot(sender, slotArgument, heldWand.slotCount);
        if (!WandData.selectSpell(heldWand.stack, heldWand.capacity, heldWand.slotCount, slot)) {
            throw new CommandException("commands.uraltezauber.wand.empty_slot", slot + 1);
        }
        WandSelection.syncHeldItem(heldWand.player);
        sender.addChatMessage(
            new ChatComponentTranslation(
                "commands.uraltezauber.wand.selected",
                slot + 1,
                WandData.getSelectedSpell(heldWand.stack, heldWand.slotCount)));
    }

    private static void list(ICommandSender sender, HeldWand heldWand) {
        List<ResourceLocation> spells = WandData.getSpells(heldWand.stack, heldWand.slotCount);
        int selected = WandData.getSelectedSlot(heldWand.stack, heldWand.slotCount);
        for (int slot = 0; slot < spells.size(); slot++) {
            sender.addChatMessage(
                new ChatComponentTranslation(
                    "commands.uraltezauber.wand.list",
                    slot + 1,
                    spells.get(slot),
                    slot == selected ? " *" : ""));
        }
    }

    /** Shows the held wand's mana, or sets it, e.g. to 0 to try casting without any. */
    private static void mana(ICommandSender sender, HeldWand heldWand, String value) {
        if (value != null) {
            int mana = parseIntBounded(sender, value, 0, heldWand.capacity);
            WandData.setMana(heldWand.stack, heldWand.capacity, heldWand.slotCount, mana);
            WandSelection.syncHeldItem(heldWand.player);
        }
        sender.addChatMessage(
            new ChatComponentTranslation(
                "commands.uraltezauber.wand.mana",
                WandData.getMana(heldWand.stack, heldWand.capacity),
                heldWand.capacity));
    }

    private static void progression(ICommandSender sender, HeldWand heldWand, String value) {
        if (value != null) {
            int progression = parseIntBounded(sender, value, 0, Integer.MAX_VALUE);
            WandData.setProgression(heldWand.stack, heldWand.capacity, heldWand.slotCount, progression);
            WandSelection.syncHeldItem(heldWand.player);
        }
        sender.addChatMessage(
            new ChatComponentTranslation(
                "commands.uraltezauber.wand.progression",
                WandData.getProgression(heldWand.stack)));
    }

    private static ResourceLocation parseSpell(String argument) {
        try {
            return SpellIds.parse(argument);
        } catch (IllegalArgumentException exception) {
            throw new CommandException("commands.uraltezauber.wand.unknown_spell", argument);
        }
    }

    private static int parseSlot(ICommandSender sender, String argument, int slotCount) {
        return parseIntBounded(sender, argument, 1, slotCount) - 1;
    }

    private static HeldWand getHeldWand(ICommandSender sender) {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        ItemStack stack = PlayerHandCompat.getPreferredWand(player);
        if (stack == null || !(stack.getItem() instanceof WandItem wand)) {
            throw new CommandException("commands.uraltezauber.wand.not_holding");
        }
        int capacity = wand.getManaCapacity(stack);
        int slotCount = wand.getSpellSlotCount(stack);
        return new HeldWand(player, stack, wand, capacity, slotCount);
    }

    private static List<String> slotNames() {
        List<String> slots = new ArrayList<>();
        for (int slot = 1; slot <= 16; slot++) {
            slots.add(Integer.toString(slot));
        }
        return slots;
    }

    private static final class HeldWand {

        private final EntityPlayerMP player;
        private final ItemStack stack;
        private final WandItem wand;
        private final int capacity;
        private final int slotCount;

        private HeldWand(EntityPlayerMP player, ItemStack stack, WandItem wand, int capacity, int slotCount) {
            this.player = player;
            this.stack = stack;
            this.wand = wand;
            this.capacity = capacity;
            this.slotCount = slotCount;
        }
    }
}
