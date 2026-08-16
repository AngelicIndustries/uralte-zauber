package org.fentanylsolutions.uraltezauber.client.command;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import org.fentanylsolutions.uraltezauber.client.render.LightningWandTipCad;
import org.fentanylsolutions.uraltezauber.client.render.LightningWandTipTuning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only command for the live lightning wand-tip calibration overlay. */
@SideOnly(Side.CLIENT)
public final class CommandLightningWandTipCad extends CommandBase {

    private static final List<String> ACTIONS = Arrays
        .asList("on", "off", "toggle", "show", "set", "reset", "reload", "save", "path");
    private static final String USAGE = "/uzlightningcad <on|off|toggle|show|reset|reload|save|path> | "
        + "set <x> <y> <z>";

    @Override
    public String getCommandName() {
        return "uzlightningcad";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length == 0) {
            throw new WrongUsageException(USAGE);
        }
        try {
            switch (arguments[0].toLowerCase(Locale.ROOT)) {
                case "on" -> setEnabled(sender, arguments, true);
                case "off" -> setEnabled(sender, arguments, false);
                case "toggle" -> toggle(sender, arguments);
                case "show" -> show(sender, arguments);
                case "set" -> set(sender, arguments);
                case "reset" -> reset(sender, arguments);
                case "reload" -> reload(sender, arguments);
                case "save" -> save(sender, arguments);
                case "path" -> path(sender, arguments);
                default -> throw new WrongUsageException(USAGE);
            }
        } catch (NumberFormatException exception) {
            throw new CommandException("Invalid number: %s", arguments[arguments.length - 1]);
        } catch (IllegalArgumentException exception) {
            throw new CommandException(exception.getMessage());
        }
    }

    private static void setEnabled(ICommandSender sender, String[] arguments, boolean enabled) {
        requireLength(arguments, 1);
        LightningWandTipCad.setEnabled(enabled);
        success(sender, "CAD " + (enabled ? "enabled" : "disabled"));
    }

    private static void toggle(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        boolean enabled = LightningWandTipCad.toggle();
        success(sender, "CAD " + (enabled ? "enabled" : "disabled"));
    }

    private static void show(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        success(sender, LightningWandTipTuning.describe());
    }

    private static void set(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 4);
        LightningWandTipTuning
            .set(Double.parseDouble(arguments[1]), Double.parseDouble(arguments[2]), Double.parseDouble(arguments[3]));
        success(sender, "Updated " + LightningWandTipTuning.describe());
    }

    private static void reset(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        LightningWandTipTuning.reset();
        success(sender, "Reset to " + LightningWandTipTuning.describe());
    }

    private static void reload(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        LightningWandTipTuning.reload();
        success(sender, "Reloaded " + LightningWandTipTuning.describe());
    }

    private static void save(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        LightningWandTipTuning.save();
        success(sender, "Saved " + LightningWandTipTuning.path());
    }

    private static void path(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        success(sender, LightningWandTipTuning.path());
    }

    private static void requireLength(String[] arguments, int expected) {
        if (arguments.length != expected) {
            throw new WrongUsageException(USAGE);
        }
    }

    private static void success(ICommandSender sender, String message) {
        ChatComponentText component = new ChatComponentText("[UZ Lightning CAD] " + message);
        component.getChatStyle()
            .setColor(EnumChatFormatting.GREEN);
        sender.addChatMessage(component);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        return arguments.length == 1 ? getListOfStringsMatchingLastWord(arguments, ACTIONS.toArray(new String[0]))
            : Collections.emptyList();
    }
}
