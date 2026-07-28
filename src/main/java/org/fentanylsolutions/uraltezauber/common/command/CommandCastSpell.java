package org.fentanylsolutions.uraltezauber.common.command;

import java.util.List;
import java.util.stream.Collectors;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class CommandCastSpell extends CommandBase {

    @Override
    public String getCommandName() {
        return "uzcast";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.cast.usage";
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

        ResourceLocation spellId;
        try {
            spellId = SpellIds.parse(arguments[0]);
        } catch (IllegalArgumentException exception) {
            throw new CommandException("commands.uraltezauber.cast.unknown", arguments[0]);
        }

        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        SpellCastResult result = SpellCasting.castCommand(player, spellId);
        if (!result.isSuccess()) {
            throw new CommandException("commands.uraltezauber.cast." + result.getSerializedName(), spellId);
        }
        sender.addChatMessage(new ChatComponentTranslation("commands.uraltezauber.cast.success", spellId));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) {
            return null;
        }
        List<String> spellIds = SpellDataManager.current()
            .values()
            .stream()
            .map(
                definition -> definition.getId()
                    .toString())
            .collect(Collectors.toList());
        return getListOfStringsFromIterableMatchingLastWord(arguments, spellIds);
    }
}
