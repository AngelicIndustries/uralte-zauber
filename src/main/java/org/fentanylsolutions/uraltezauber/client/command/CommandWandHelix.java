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

import org.fentanylsolutions.uraltezauber.client.render.WandHelixPreview;
import org.fentanylsolutions.uraltezauber.client.render.WandHelixTuning;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Client-only live calibration command for the ready-wand helix. */
@SideOnly(Side.CLIENT)
public final class CommandWandHelix extends CommandBase {

    private static final List<String> ACTIONS = Arrays
        .asList("show", "set", "add", "reset", "preview", "orient", "reload", "save", "path");
    private static final String USAGE = "/uzhelix show | set/add <parameter> <value> | reset | "
        + "preview <on|off|toggle|scale> [scale] | orient <front|back|left|right|top|bottom|next|previous> | "
        + "reload | save | path";

    @Override
    public String getCommandName() {
        return "uzhelix";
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
        String action = arguments[0].toLowerCase(Locale.ROOT);
        try {
            switch (action) {
                case "show" -> show(sender, arguments);
                case "set", "add" -> change(sender, arguments, action.equals("add"));
                case "reset" -> reset(sender, arguments);
                case "preview" -> preview(sender, arguments);
                case "orient" -> orient(sender, arguments);
                case "reload" -> {
                    requireLength(arguments, 1);
                    WandHelixTuning.reload();
                    success(sender, "Reloaded " + WandHelixTuning.path());
                }
                case "save" -> {
                    requireLength(arguments, 1);
                    WandHelixTuning.save();
                    success(sender, "Saved " + WandHelixTuning.path());
                }
                case "path" -> {
                    requireLength(arguments, 1);
                    success(sender, WandHelixTuning.path());
                }
                default -> throw new WrongUsageException(USAGE);
            }
        } catch (NumberFormatException exception) {
            throw new CommandException("Invalid number: %s", arguments[arguments.length - 1]);
        } catch (IllegalArgumentException exception) {
            throw new CommandException(exception.getMessage());
        }
    }

    private static void show(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        success(
            sender,
            WandHelixTuning.shared()
                .describe());
    }

    private static void change(ICommandSender sender, String[] arguments, boolean add) {
        requireLength(arguments, 3);
        if (add) {
            WandHelixTuning.addShared(arguments[1], arguments[2]);
        } else {
            WandHelixTuning.setShared(arguments[1], arguments[2]);
        }
        success(sender, "Updated " + arguments[1] + " (autosaved for every view)");
    }

    private static void reset(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 1);
        WandHelixTuning.resetShared();
        success(sender, "Reset shared profile");
    }

    private static void preview(ICommandSender sender, String[] arguments) {
        if (arguments.length == 3 && arguments[1].equalsIgnoreCase("scale")) {
            double scale = WandHelixPreview.setScale(Double.parseDouble(arguments[2]));
            success(sender, String.format(Locale.ROOT, "Preview scale %.2f", scale));
            return;
        }
        requireLength(arguments, 2);
        boolean enabled = switch (arguments[1].toLowerCase(Locale.ROOT)) {
            case "on", "true", "1" -> WandHelixPreview.setEnabled(true);
            case "off", "false", "0" -> WandHelixPreview.setEnabled(false);
            case "toggle" -> WandHelixPreview.toggle();
            default -> throw new IllegalArgumentException("preview expects on, off, toggle, or scale <value>");
        };
        success(sender, "CAD preview " + (enabled ? "enabled" : "disabled"));
    }

    private static void orient(ICommandSender sender, String[] arguments) {
        requireLength(arguments, 2);
        String orientation = switch (arguments[1].toLowerCase(Locale.ROOT)) {
            case "next" -> WandHelixPreview.nextOrientation();
            case "previous", "prev" -> WandHelixPreview.previousOrientation();
            default -> WandHelixPreview.setOrientation(arguments[1]);
        };
        success(sender, "CAD orientation " + orientation);
    }

    private static void requireLength(String[] arguments, int expected) {
        if (arguments.length != expected) {
            throw new WrongUsageException(USAGE);
        }
    }

    private static void success(ICommandSender sender, String message) {
        ChatComponentText component = new ChatComponentText("[UZ Helix] " + message);
        component.getChatStyle()
            .setColor(EnumChatFormatting.GREEN);
        sender.addChatMessage(component);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) {
            return getListOfStringsMatchingLastWord(arguments, ACTIONS.toArray(new String[0]));
        }
        String action = arguments[0].toLowerCase(Locale.ROOT);
        if (arguments.length == 2 && (action.equals("set") || action.equals("add"))) {
            return getListOfStringsMatchingLastWord(arguments, WandHelixTuning.PARAMETER_NAMES.toArray(new String[0]));
        }
        if (arguments.length == 2 && action.equals("preview")) {
            return getListOfStringsMatchingLastWord(arguments, "on", "off", "toggle", "scale");
        }
        if (arguments.length == 2 && action.equals("orient")) {
            String[] orientations = new String[WandHelixPreview.ORIENTATION_NAMES.size() + 2];
            for (int index = 0; index < WandHelixPreview.ORIENTATION_NAMES.size(); index++) {
                orientations[index] = WandHelixPreview.ORIENTATION_NAMES.get(index);
            }
            orientations[orientations.length - 2] = "next";
            orientations[orientations.length - 1] = "previous";
            return getListOfStringsMatchingLastWord(arguments, orientations);
        }
        if (arguments.length == 3 && arguments[1].equalsIgnoreCase("occlusion")) {
            return getListOfStringsMatchingLastWord(arguments, "true", "false");
        }
        return Collections.emptyList();
    }
}
