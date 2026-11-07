package org.fentanylsolutions.uraltezauber.common.command;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.gametest.TestPlayer;

/** Debug-mode only: hits the sender with typed spell damage from an unloaded, unallied owner. */
public final class CommandDebugHurt extends CommandBase {

    @Override
    public String getCommandName() {
        return "uzhurt";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/uzhurt <magic|fire|frost|shock|wither|poison|force|blast|radiant> <amount>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length != 2) throw new WrongUsageException(getCommandUsage(sender));
        SpellDamageType type;
        try {
            type = SpellDamageType.valueOf(arguments[0].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        float amount = (float) parseDoubleBounded(sender, arguments[1], 0.01, 1000);
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        boolean damaged = SpellDamage
            .attackDirect(SpellIds.MAGIC_MISSILE, OwnerIdentity.of(TestPlayer.NEUTRAL_OWNER), player, amount, type);
        sender.addChatMessage(
            new ChatComponentText(
                String.format(
                    "[UZ] /uzhurt %s %.2f: %s",
                    arguments[0].toLowerCase(Locale.ROOT),
                    amount,
                    damaged ? "hit" : "no damage")));
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) return null;
        return getListOfStringsMatchingLastWord(
            arguments,
            Arrays.stream(SpellDamageType.values())
                .map(
                    type -> type.name()
                        .toLowerCase(Locale.ROOT))
                .toArray(String[]::new));
    }
}
