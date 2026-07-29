package org.fentanylsolutions.uraltezauber.common.command;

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
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class CommandSpellScroll extends CommandBase {

    @Override
    public String getCommandName() {
        return "uzscroll";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.scroll.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) {
            throw new CommandException(getCommandUsage(sender));
        }
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        ItemStack scroll;
        if ("blank".equalsIgnoreCase(arguments[0])) {
            scroll = new ItemStack(ModItems.BLANK_SCROLL);
        } else {
            ResourceLocation spellId;
            try {
                spellId = SpellIds.parse(arguments[0]);
            } catch (IllegalArgumentException exception) {
                throw new CommandException("commands.uraltezauber.scroll.unknown_spell", arguments[0]);
            }
            SpellDefinition definition = SpellDataManager.current()
                .get(spellId);
            if (definition == null) {
                throw new CommandException("commands.uraltezauber.scroll.unknown_spell", spellId);
            }
            if (WandData.EMPTY_SPELL.equals(spellId) || !definition.isAvailableFrom(SpellAvailability.SCROLL)) {
                throw new CommandException("commands.uraltezauber.scroll.source_disabled", spellId);
            }
            scroll = ModItems.SPELL_SCROLL.createStack(spellId);
        }
        if (!player.inventory.addItemStackToInventory(scroll)) {
            player.dropPlayerItemWithRandomChoice(scroll, false);
        }
        sender.addChatMessage(new ChatComponentTranslation("commands.uraltezauber.scroll.success"));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) {
            return null;
        }
        List<String> spellIds = SpellDataManager.current()
            .values()
            .stream()
            .filter(definition -> definition.isAvailableFrom(SpellAvailability.SCROLL))
            .map(SpellDefinition::getId)
            .filter(spellId -> !WandData.EMPTY_SPELL.equals(spellId))
            .map(ResourceLocation::toString)
            .collect(Collectors.toList());
        spellIds.add("blank");
        return getListOfStringsFromIterableMatchingLastWord(arguments, spellIds);
    }
}
