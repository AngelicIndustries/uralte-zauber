package org.fentanylsolutions.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;

import org.fentanylsolutions.uraltezauber.gametest.GameTestRunner;
import org.fentanylsolutions.uraltezauber.gametest.GameTests;

/** Debug-mode only: {@code /uztest [all|stop|<name or prefix>]} runs game tests in an arena east of spawn. */
public final class CommandGameTest extends CommandBase {

    @Override
    public String getCommandName() {
        return "uztest";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/uztest [all|stop|<name or prefix>]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length == 0) {
            IChatComponent line = new ChatComponentText(EnumChatFormatting.YELLOW + "Game tests ");
            line.appendSibling(chip("[all]", "/uztest all", "Run every game test"));
            for (GameTests.Definition definition : GameTests.all()) {
                line.appendSibling(new ChatComponentText(" "));
                line.appendSibling(
                    chip(
                        "[" + definition.name.substring(definition.name.indexOf('.') + 1) + "]",
                        "/uztest " + definition.name,
                        definition.name + (definition.description.isEmpty() ? "" : "\n" + definition.description)));
            }
            sender.addChatMessage(line);
            return;
        }
        if (arguments[0].equals("stop")) {
            GameTestRunner.stop();
            return;
        }
        List<GameTests.Definition> tests = GameTests.matching(arguments[0]);
        if (tests.isEmpty()) {
            throw new CommandException("No game test matches " + arguments[0]);
        }
        if (!GameTestRunner.start(tests, sender, false)) {
            throw new CommandException("Game tests are already running; /uztest stop");
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length != 1) return null;
        List<String> names = new ArrayList<>();
        names.add("all");
        names.add("stop");
        for (GameTests.Definition definition : GameTests.all()) {
            names.add(definition.name);
        }
        return getListOfStringsFromIterableMatchingLastWord(arguments, names);
    }

    private static IChatComponent chip(String text, String command, String hover) {
        ChatComponentText chip = new ChatComponentText(text);
        chip.getChatStyle()
            .setColor(EnumChatFormatting.AQUA)
            .setChatClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
            .setChatHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new ChatComponentText(hover)));
        return chip;
    }
}
