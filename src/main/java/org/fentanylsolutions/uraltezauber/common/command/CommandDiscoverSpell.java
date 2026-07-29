package org.fentanylsolutions.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellDiscoverEvent;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellTranslations;

public final class CommandDiscoverSpell extends CommandBase {

    private static final List<String> ACTIONS = Arrays.asList("list", "add", "remove", "all", "clear");

    @Override
    public String getCommandName() {
        return "uzdiscover";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.uraltezauber.discover.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] arguments) {
        if (arguments.length < 1) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        String action = arguments[0].toLowerCase(Locale.ROOT);
        if (!ACTIONS.contains(action)) {
            throw new WrongUsageException(getCommandUsage(sender));
        }

        boolean spellAction = action.equals("add") || action.equals("remove");
        if (spellAction && arguments.length < 2) {
            throw new WrongUsageException(getCommandUsage(sender));
        }
        int playerArgument = spellAction ? 2 : 1;
        EntityPlayerMP player = arguments.length > playerArgument ? getPlayer(sender, arguments[playerArgument])
            : getCommandSenderAsPlayer(sender);
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);

        switch (action) {
            case "list" -> list(sender, player, data);
            case "add" -> add(sender, player, parseSpell(arguments[1]));
            case "remove" -> remove(sender, player, data, parseSpell(arguments[1]));
            case "all" -> discoverAll(sender, player);
            case "clear" -> {
                data.clearDiscoveredSpells();
                sender.addChatMessage(
                    new ChatComponentTranslation(
                        "commands.uraltezauber.discover.clear",
                        player.getCommandSenderName()));
            }
            default -> throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] arguments) {
        if (arguments.length == 1) {
            return getListOfStringsMatchingLastWord(arguments, ACTIONS.toArray(new String[0]));
        }
        if (arguments.length == 2 && (arguments[0].equals("add") || arguments[0].equals("remove"))) {
            return getListOfStringsMatchingLastWord(arguments, spellIds());
        }
        int playerArgument = arguments[0].equals("add") || arguments[0].equals("remove") ? 3 : 2;
        if (arguments.length == playerArgument) {
            return getListOfStringsMatchingLastWord(
                arguments,
                net.minecraft.server.MinecraftServer.getServer()
                    .getAllUsernames());
        }
        return Collections.emptyList();
    }

    private static void list(ICommandSender sender, EntityPlayerMP player, PlayerSpellData data) {
        List<ResourceLocation> spells = new ArrayList<>(data.getDiscoveredSpells());
        spells.sort(java.util.Comparator.comparing(ResourceLocation::toString));
        sender.addChatMessage(
            new ChatComponentTranslation(
                "commands.uraltezauber.discover.list",
                player.getCommandSenderName(),
                spells.size()));
        for (ResourceLocation spellId : spells) {
            sender.addChatMessage(new ChatComponentText(" - " + spellId));
        }
    }

    private static void add(ICommandSender sender, EntityPlayerMP player, ResourceLocation spellId) {
        boolean changed = SpellDiscovery.discover(player, spellId, SpellDiscoverEvent.Source.COMMAND);
        sender.addChatMessage(
            new ChatComponentTranslation(
                changed ? "commands.uraltezauber.discover.add" : "commands.uraltezauber.discover.already",
                SpellTranslations.displayName(spellId),
                player.getCommandSenderName()));
    }

    private static void remove(ICommandSender sender, EntityPlayerMP player, PlayerSpellData data,
        ResourceLocation spellId) {
        boolean changed = data.forget(spellId);
        sender.addChatMessage(
            new ChatComponentTranslation(
                changed ? "commands.uraltezauber.discover.remove" : "commands.uraltezauber.discover.missing",
                SpellTranslations.displayName(spellId),
                player.getCommandSenderName()));
    }

    private static void discoverAll(ICommandSender sender, EntityPlayerMP player) {
        int changed = 0;
        for (SpellDefinition definition : SpellDataManager.current()
            .values()) {
            if (!WandData.EMPTY_SPELL.equals(definition.getId())
                && SpellDiscovery.discover(player, definition.getId(), SpellDiscoverEvent.Source.COMMAND)) {
                changed++;
            }
        }
        sender.addChatMessage(
            new ChatComponentTranslation("commands.uraltezauber.discover.all", changed, player.getCommandSenderName()));
    }

    private static ResourceLocation parseSpell(String value) {
        ResourceLocation id = value.indexOf(':') < 0 ? new ResourceLocation("uraltezauber", value)
            : new ResourceLocation(value);
        if (SpellDataManager.current()
            .get(id) == null) {
            throw new net.minecraft.command.CommandException("commands.uraltezauber.discover.unknown", value);
        }
        return id;
    }

    private static String[] spellIds() {
        return SpellDataManager.current()
            .values()
            .stream()
            .map(
                definition -> definition.getId()
                    .toString())
            .sorted()
            .toArray(String[]::new);
    }
}
