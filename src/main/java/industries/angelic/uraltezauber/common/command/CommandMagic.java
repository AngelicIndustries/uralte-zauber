package industries.angelic.uraltezauber.common.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S37PacketStatistics;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;

import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import industries.angelic.uraltezauber.common.magic.MagicDraw;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.magic.MagicKnob;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.magic.MobMagic;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.world.ManaWellGenerator;
import industries.angelic.uraltezauber.common.world.WizardTowerGenerator;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

/**
 * {@code /uzmagic}: watch, set and reset a player's own magic while it is tuned, by hand or in its editor, and turn the
 * big knobs that scale everyone's.
 */
public final class CommandMagic extends CommandBase {

    private static final List<String> OPERATIONS = Arrays
        .asList("debug", "gui", "set", "fill", "preset", "dawn", "reset", "knob", "target", "well", "tower");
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
        return industries.angelic.uraltezauber.UralteZauber.isDebugMode() || super.canCommandSenderUseCommand(sender);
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
                if (arguments.length == 1) {
                    stats.reset();
                    stats.syncNow();
                    sender.addChatMessage(new ChatComponentText("Magic reset"));
                } else if (arguments.length == 2 && "intro".equals(arguments[1])) {
                    PlayerSpellData.getOrCreate(player)
                        .resetIntroduction();
                    player.func_147099_x()
                        .func_150873_a(player, SpellDiscovery.AWAKENING, 0);
                    // Vanilla batches stat changes. The client needs the zero before the next cast to replay the popup.
                    player.playerNetServerHandler
                        .sendPacket(new S37PacketStatistics(Collections.singletonMap(SpellDiscovery.AWAKENING, 0)));
                    sender.addChatMessage(new ChatComponentText("Crow visit and Awakening reset"));
                } else throw new CommandException(getCommandUsage(sender));
            }
            case "gui" -> UralteZauberNetwork.openMagicEditor(player);
            case "set" -> set(sender, stats, arguments);
            case "knob" -> knob(sender, arguments);
            case "target" -> target(sender, player, arguments);
            case "tower" -> {
                int variant = arguments.length == 2 ? WizardTowerGenerator.VARIANTS.indexOf(arguments[1]) : -1;
                if (arguments.length > 1 && variant < 0)
                    throw new CommandException("commands.uraltezauber.magic.tower.usage");
                double yaw = Math.toRadians(player.rotationYaw);
                int x = MathHelper.floor_double(player.posX - 10 * Math.sin(yaw));
                int z = MathHelper.floor_double(player.posZ + 10 * Math.cos(yaw));
                int facing = MathHelper.floor_double(player.rotationYaw / 90 + .5) & 3;
                int y = player.getPlayerCoordinates().posY;
                if (!WizardTowerGenerator.placeFromCommand(player.worldObj, x, y, z, facing, variant))
                    throw new CommandException("commands.uraltezauber.magic.tower.blocked");
                sender
                    .addChatMessage(new ChatComponentTranslation("commands.uraltezauber.magic.tower.placed", x, y, z));
            }
            case "well" -> {
                if (arguments.length != 1) throw new CommandException(getCommandUsage(sender));
                double yaw = Math.toRadians(player.rotationYaw);
                int x = MathHelper.floor_double(player.posX - 4 * Math.sin(yaw));
                int y = player.getPlayerCoordinates().posY;
                int z = MathHelper.floor_double(player.posZ + 4 * Math.cos(yaw));
                if (!ManaWellGenerator.placeFromCommand(player.worldObj, x, y, z))
                    throw new CommandException("commands.uraltezauber.magic.well.blocked");
                sender.addChatMessage(
                    new ChatComponentTranslation("commands.uraltezauber.magic.well.placed", x, y + 1, z));
            }
            case "dawn" -> {
                stats.dawn();
                stats.syncNow();
            }
            case "preset" -> {
                // Where so many days of full practice lead a new player
                if (arguments.length != 2) throw new CommandException(getCommandUsage(sender));
                stats.practised(parseDoubleBounded(sender, arguments[1], 0, 100000));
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

    /**
     * Spawns a Zombie Pigman in front of the player to practise Telekinesis on: neutral until provoked, holding the
     * item named (a golden sword unless named), with the Raum affinity given, which its name tag shows.
     */
    private void target(ICommandSender sender, EntityPlayerMP player, String[] arguments) {
        if (arguments.length < 2 || arguments.length > 3) throw new CommandException(getCommandUsage(sender));
        double raum = parseDoubleBounded(sender, arguments[1], MagicDraw.MIN_AFFINITY, 100);
        net.minecraft.item.Item item = arguments.length == 3 ? getItemByText(sender, arguments[2])
            : net.minecraft.init.Items.golden_sword;
        net.minecraft.entity.monster.EntityPigZombie pigman = new net.minecraft.entity.monster.EntityPigZombie(
            player.worldObj);
        net.minecraft.util.Vec3 look = player.getLookVec();
        pigman.setLocationAndAngles(
            player.posX + look.xCoord * 4,
            player.posY,
            player.posZ + look.zCoord * 4,
            player.rotationYaw + 180,
            0);
        pigman.setCurrentItemOrArmor(0, new net.minecraft.item.ItemStack(item));
        pigman.setEquipmentDropChance(0, 0);
        pigman.func_110163_bv();
        pigman.setCustomNameTag(String.format(java.util.Locale.ROOT, "Raum %.2f", raum));
        pigman.setAlwaysRenderNameTag(true);
        player.worldObj.spawnEntityInWorld(pigman);
        MobMagic.setAffinity(pigman, MagicElement.RAUM, raum);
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
        if (arguments.length == 2 && "tower".equals(arguments[0]))
            return getListOfStringsFromIterableMatchingLastWord(arguments, WizardTowerGenerator.VARIANTS);
        if (arguments.length == 2 && "reset".equals(arguments[0]))
            return getListOfStringsMatchingLastWord(arguments, "intro");
        if (arguments.length == 2 && "fill".equals(arguments[0])) return getListOfStringsFromIterableMatchingLastWord(
            arguments,
            Arrays.asList("reserve", "stamina", "composure"));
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
