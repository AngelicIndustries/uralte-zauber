package org.fentanylsolutions.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicKnob;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStage;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.config.MagicKnobsConfig;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

/**
 * {@code /uzmagic}: watch, set and reset a player's own magic while it is tuned, by hand or in its editor, and turn the
 * big knobs that scale everyone's.
 */
public final class CommandMagic extends CommandBase {

    private static final List<String> OPERATIONS = Arrays
        .asList("debug", "gui", "set", "fill", "preset", "stage", "breakthrough", "sleep", "reset", "knob");
    /** What the editor may ask for on its player's behalf. */
    private static final List<String> EDITOR_OPERATIONS = Arrays.asList("set", "fill", "preset", "knob");
    private static final List<String> STATS = Arrays
        .asList("reserve", "capacity", "outflux", "influx", "stamina", "composure", "affinity");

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
            case "gui" -> UralteZauberNetwork.openMagicEditor(player);
            case "set" -> set(sender, stats, arguments);
            case "knob" -> knob(sender, arguments);
            case "stage" -> {
                MagicStage stage = arguments.length == 2 ? MagicStage.fromSerializedName(arguments[1]) : null;
                if (stage == null) throw new CommandException(getCommandUsage(sender));
                stats.setStage(stage.ordinal());
                stats.syncNow();
            }
            case "breakthrough" -> {
                // Until the rituals that will make them, a breakthrough's foci are picked by hand
                MagicStats.Focus focus = arguments.length == 3 ? MagicStats.Focus.fromName(arguments[1]) : null;
                if (focus == null) throw new CommandException(getCommandUsage(sender));
                if (!stats.breakThrough(focus, element(arguments[2])))
                    throw new CommandException("commands.uraltezauber.magic.no_breakthrough");
                stats.syncNow();
            }
            case "sleep" -> {
                stats.sleptThroughTheNight();
                stats.syncNow();
            }
            case "preset" -> {
                MagicStage stage = arguments.length == 2 ? MagicStage.fromSerializedName(arguments[1]) : null;
                if (stage == null) throw new CommandException(getCommandUsage(sender));
                stage.apply(stats);
                stats.syncNow();
            }
            case "fill" -> {
                if (arguments.length != 2) throw new CommandException(getCommandUsage(sender));
                switch (arguments[1]) {
                    case "reserve" -> stats.setReserve(stats.getCapacity());
                    case "stamina" -> stats.setStamina(stats.getMaxStamina());
                    case "composure" -> stats.setComposure(stats.getMaxComposure());
                    default -> throw new CommandException(getCommandUsage(sender));
                }
                stats.syncNow();
            }
            default -> throw new CommandException(getCommandUsage(sender));
        }
    }

    private void set(ICommandSender sender, MagicStats stats, String[] arguments) {
        if (arguments.length == 4 && "affinity".equals(arguments[1])) {
            stats.setAffinity(element(arguments[2]), parseDouble(sender, arguments[3]));
            stats.syncNow();
            return;
        }
        if (arguments.length != 3) throw new CommandException(getCommandUsage(sender));
        double value = parseDouble(sender, arguments[2]);
        switch (arguments[1]) {
            case "reserve" -> stats.setReserve(value);
            case "capacity" -> stats.setCapacity(value);
            case "outflux" -> stats.setOutflux(value);
            case "influx" -> stats.setInflux(value);
            case "stamina" -> stats.setStamina(value);
            case "composure" -> stats.setComposure(value);
            default -> throw new CommandException(getCommandUsage(sender));
        }
        stats.syncNow();
    }

    /** Lists the big knobs, or turns one and saves it to the config. They are the same for every mage. */
    private void knob(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) {
            for (MagicKnob knob : MagicKnob.values()) sender.addChatMessage(
                new ChatComponentTranslation(
                    "commands.uraltezauber.magic.knob",
                    new ChatComponentTranslation(knob.getTranslationKey()),
                    knob.get()));
            return;
        }
        if (arguments.length != 3) throw new CommandException(getCommandUsage(sender));
        MagicKnob knob = MagicKnob.fromName(arguments[1]);
        if (knob == null) throw new CommandException("commands.uraltezauber.magic.no_knob", arguments[1]);
        knob.set(parseDouble(sender, arguments[2]));
        ConfigurationManager.save(MagicKnobsConfig.class);
    }

    private static MagicElement element(String name) {
        MagicElement element = MagicElement.fromName(name);
        if (element == null) throw new CommandException("commands.uraltezauber.magic.element", name);
        return element;
    }

    private static List<String> playableElements() {
        List<String> elements = new ArrayList<>();
        for (MagicElement element : MagicElement.values())
            if (element.playable()) elements.add(element.getSerializedName());
        return elements;
    }

    /**
     * Carries out an edit the magic editor sent, as if its player had typed {@code /uzmagic} with these arguments, and
     * only if they could have.
     */
    public static void runForEditor(EntityPlayerMP player, String[] arguments) {
        CommandMagic command = new CommandMagic();
        if (arguments.length == 0 || !EDITOR_OPERATIONS.contains(arguments[0])
            || !command.canCommandSenderUseCommand(player)) return;
        try {
            command.processCommand(player, arguments);
        } catch (CommandException e) {
            ChatComponentTranslation message = new ChatComponentTranslation(e.getMessage(), e.getErrorOjbects());
            message.getChatStyle()
                .setColor(EnumChatFormatting.RED);
            player.addChatMessage(message);
        }
    }

    @Override
    public List<String> addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) return getListOfStringsFromIterableMatchingLastWord(arguments, OPERATIONS);
        if (arguments.length == 2 && "fill".equals(arguments[0])) return getListOfStringsFromIterableMatchingLastWord(
            arguments,
            Arrays.asList("reserve", "stamina", "composure"));
        if (arguments.length == 2 && "breakthrough".equals(arguments[0])) {
            List<String> foci = new ArrayList<>();
            for (MagicStats.Focus focus : MagicStats.Focus.values()) foci.add(focus.getSerializedName());
            return getListOfStringsFromIterableMatchingLastWord(arguments, foci);
        }
        if (arguments.length == 3 && "breakthrough".equals(arguments[0]))
            return getListOfStringsFromIterableMatchingLastWord(arguments, playableElements());
        if (arguments.length == 2 && ("preset".equals(arguments[0]) || "stage".equals(arguments[0]))) {
            List<String> stages = new ArrayList<>();
            for (MagicStage stage : MagicStage.values()) stages.add(stage.getSerializedName());
            return getListOfStringsFromIterableMatchingLastWord(arguments, stages);
        }
        if (arguments.length == 2 && "set".equals(arguments[0]))
            return getListOfStringsFromIterableMatchingLastWord(arguments, STATS);
        if (arguments.length == 2 && "knob".equals(arguments[0])) {
            List<String> knobs = new ArrayList<>();
            for (MagicKnob knob : MagicKnob.values()) knobs.add(knob.getSerializedName());
            return getListOfStringsFromIterableMatchingLastWord(arguments, knobs);
        }
        if (arguments.length == 3 && "set".equals(arguments[0]) && "affinity".equals(arguments[1]))
            return getListOfStringsFromIterableMatchingLastWord(arguments, playableElements());
        return null;
    }
}
