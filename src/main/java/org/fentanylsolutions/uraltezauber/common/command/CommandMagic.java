package org.fentanylsolutions.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;

/** {@code /uzmagic}: watch, set and reset a player's own magic while it is tuned. */
public final class CommandMagic extends CommandBase {

    private static final List<String> OPERATIONS = Arrays.asList("debug", "set", "fill", "reset");
    private static final List<String> STATS = Arrays
        .asList("reserve", "capacity", "throughput", "efficiency", "stamina", "mental", "affinity");

    @Override
    public String getCommandName() {
        return "uzmagic";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.magic.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    /** Operators may always; in debug mode anyone may, so that it can be tuned in a world without cheats. */
    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return org.fentanylsolutions.uraltezauber.UralteZauber.isDebugMode()
            || super.canCommandSenderUseCommand(sender);
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length == 0) throw new CommandException(getCommandUsage(sender));
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        MagicStats stats = MagicStats.getOrCreate(player);
        switch (arguments[0]) {
            case "debug" -> {
                stats.setWatching(!stats.isWatching());
                sender.addChatMessage(
                    new ChatComponentText(stats.isWatching() ? "Magic debug overlay on" : "Magic debug overlay off"));
            }
            case "reset" -> {
                stats.reset();
                stats.syncNow();
                sender.addChatMessage(new ChatComponentText("Magic reset"));
            }
            case "set" -> set(sender, stats, arguments);
            case "fill" -> {
                if (arguments.length != 2) throw new CommandException(getCommandUsage(sender));
                switch (arguments[1]) {
                    case "reserve" -> stats.setReserve(stats.getCapacity());
                    case "stamina" -> stats.setStamina(stats.getMaxStamina());
                    case "mental" -> stats.setMental(stats.getMaxMental());
                    default -> throw new CommandException(getCommandUsage(sender));
                }
                stats.syncNow();
            }
            default -> throw new CommandException(getCommandUsage(sender));
        }
    }

    private void set(ICommandSender sender, MagicStats stats, String[] arguments) {
        if (arguments.length == 4 && "affinity".equals(arguments[1])) {
            SpellElement element;
            try {
                element = SpellElement.fromSerializedName(arguments[2].toLowerCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new CommandException("commands.uraltezauber.magic.element", arguments[2]);
            }
            stats.setAffinity(element, parseDouble(sender, arguments[3]));
            stats.syncNow();
            return;
        }
        if (arguments.length != 3) throw new CommandException(getCommandUsage(sender));
        double value = parseDouble(sender, arguments[2]);
        switch (arguments[1]) {
            case "reserve" -> stats.setReserve(value);
            case "capacity" -> stats.setCapacity(value);
            case "throughput" -> stats.setThroughput(value);
            case "efficiency" -> stats.setEfficiency(value);
            case "stamina" -> stats.setStamina(value);
            case "mental" -> stats.setMental(value);
            default -> throw new CommandException(getCommandUsage(sender));
        }
        stats.syncNow();
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) return getListOfStringsFromIterableMatchingLastWord(arguments, OPERATIONS);
        if (arguments.length == 2 && "fill".equals(arguments[0])) return getListOfStringsFromIterableMatchingLastWord(
            arguments,
            Arrays.asList("reserve", "stamina", "mental"));
        if (arguments.length == 2 && "set".equals(arguments[0]))
            return getListOfStringsFromIterableMatchingLastWord(arguments, STATS);
        if (arguments.length == 3 && "set".equals(arguments[0]) && "affinity".equals(arguments[1])) {
            List<String> elements = new ArrayList<>();
            for (SpellElement element : SpellElement.values()) elements.add(element.getSerializedName());
            return getListOfStringsFromIterableMatchingLastWord(arguments, elements);
        }
        return null;
    }
}
