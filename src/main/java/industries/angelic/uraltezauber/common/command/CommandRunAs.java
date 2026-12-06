package industries.angelic.uraltezauber.common.command;

import java.util.Arrays;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

/**
 * Runs a command as a player, with that player's own permissions, so that a server console can set up what the player
 * tests: {@code /uzas <player> <command...>}, such as {@code /uzas jack uzwand set 1 fireball}. Most of Uralte's
 * commands work only for a player.
 */
public final class CommandRunAs extends CommandBase {

    @Override
    public String getCommandName() {
        return "uzas";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.as.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length < 2) throw new CommandException(getCommandUsage(sender));
        EntityPlayerMP player = getPlayer(sender, arguments[0]);
        String command = String.join(" ", Arrays.copyOfRange(arguments, 1, arguments.length));
        if (command.startsWith("/")) command = command.substring(1);
        if (command.startsWith(getCommandName() + " ")) throw new CommandException(getCommandUsage(sender));
        MinecraftServer.getServer()
            .getCommandManager()
            .executeCommand(player, command);
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        return arguments.length == 1 ? getListOfStringsMatchingLastWord(
            arguments,
            MinecraftServer.getServer()
                .getAllUsernames())
            : null;
    }

    @Override
    public boolean isUsernameIndex(String[] arguments, int index) {
        return index == 0;
    }
}
