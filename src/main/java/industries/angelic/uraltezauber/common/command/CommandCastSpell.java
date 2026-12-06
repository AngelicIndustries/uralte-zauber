package industries.angelic.uraltezauber.common.command;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellSessionStart;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastResult;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.casting.ContinuousSpellSessions;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.casting.SpellModifierNbt;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;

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
        if (arguments.length >= 1 && arguments.length <= 3 && "channel".equals(arguments[0])) {
            channelHeld(sender, arguments);
            return;
        }
        if (arguments.length != 1 && arguments.length < 5) {
            throw new CommandException(getCommandUsage(sender));
        }

        ResourceLocation spellId;
        try {
            spellId = SpellIds.parse(arguments[0]);
        } catch (IllegalArgumentException exception) {
            throw new CommandException("commands.uraltezauber.cast.unknown", arguments[0]);
        }

        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        if (arguments.length == 1) {
            castFromPlayer(sender, player, spellId);
            return;
        }

        double x = func_110666_a(sender, player.posX, arguments[1]);
        double y = func_110665_a(sender, player.posY, arguments[2], 0, 256);
        double z = func_110666_a(sender, player.posZ, arguments[3]);
        ForgeDirection direction = parseDirection(arguments[4]);
        SpellCastOrigin origin = SpellCastOrigin
            .position(player.worldObj, x, y, z, direction, OwnerIdentity.of(player));
        if (!SpellCasting.isContinuousSpell(spellId)) {
            SpellModifiers modifiers = arguments.length == 5 ? SpellModifiers.empty()
                : parseModifiers(sender, arguments, 5);
            SpellCastResult result = SpellCasting.castFromOrigin(origin, spellId, SpellCastSource.COMMAND, modifiers);
            if (!result.isSuccess()) {
                throw new CommandException("commands.uraltezauber.cast." + result.getSerializedName(), spellId);
            }
            sender.addChatMessage(
                new ChatComponentTranslation("commands.uraltezauber.cast.success_position", spellId, x, y, z));
            return;
        }

        if (arguments.length < 6) {
            throw new CommandException(getCommandUsage(sender));
        }
        int seconds = parseIntBounded(sender, arguments[5], 1, GameplayConfig.maxCommandContinuousSpellDurationSeconds);
        SpellModifiers modifiers = arguments.length == 6 ? SpellModifiers.empty()
            : parseModifiers(sender, arguments, 6);
        ContinuousSpellSessionStart start = ContinuousSpellSessions
            .start(origin, spellId, SpellCastSource.COMMAND, modifiers, seconds * 20);
        if (!start.getResult()
            .isSuccess()) {
            throw new CommandException(
                "commands.uraltezauber.cast." + start.getResult()
                    .getSerializedName(),
                spellId);
        }
        sender.addChatMessage(
            new ChatComponentTranslation(
                "commands.uraltezauber.cast.success_position_continuous",
                spellId,
                x,
                y,
                z,
                seconds,
                start.getSessionId()));
    }

    /**
     * Channels the held wand's spell as a launch at the given notch would, or as a tap: {@code channel [notch|tap]}.
     */
    private void channelHeld(ICommandSender sender, String[] arguments) {
        EntityPlayerMP player = getCommandSenderAsPlayer(sender);
        net.minecraft.item.ItemStack stack = player.getHeldItem();
        if (stack == null || !(stack.getItem() instanceof industries.angelic.uraltezauber.api.wand.WandItem wand))
            throw new CommandException("commands.uraltezauber.cast.channel.no_wand");
        ResourceLocation spellId = industries.angelic.uraltezauber.api.wand.WandData
            .getSelectedSpell(stack, wand.getSpellSlotCount(stack));
        boolean tap = arguments.length > 1 && "tap".equals(arguments[1]);
        int notch = arguments.length > 1 && !tap ? parseIntBounded(sender, arguments[1], 0, 64) : 0;
        SpellCastResult result = industries.angelic.uraltezauber.common.magic.ChanneledCasting.request(
            player,
            industries.angelic.uraltezauber.common.compat.hand.CastingHand.MAIN_HAND,
            spellId,
            notch,
            tap ? industries.angelic.uraltezauber.common.magic.ChanneledCasting.Action.TAP
                : industries.angelic.uraltezauber.common.magic.ChanneledCasting.Action.LAUNCH);
        if (!result.isSuccess())
            throw new CommandException("commands.uraltezauber.cast." + result.getSerializedName(), spellId);
        sender.addChatMessage(new ChatComponentTranslation("commands.uraltezauber.cast.success", spellId));
    }

    private static void castFromPlayer(ICommandSender sender, EntityPlayerMP player, ResourceLocation spellId) {
        SpellCastResult result = SpellCasting.castCommand(player, spellId);
        if (!result.isSuccess()) {
            throw new CommandException("commands.uraltezauber.cast." + result.getSerializedName(), spellId);
        }
        sender.addChatMessage(new ChatComponentTranslation("commands.uraltezauber.cast.success", spellId));
    }

    private static ForgeDirection parseDirection(String value) {
        ForgeDirection direction;
        try {
            direction = ForgeDirection.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new CommandException("commands.uraltezauber.cast.invalid_direction", value);
        }
        if (direction == ForgeDirection.UNKNOWN) {
            throw new CommandException("commands.uraltezauber.cast.invalid_direction", value);
        }
        return direction;
    }

    private static SpellModifiers parseModifiers(ICommandSender sender, String[] arguments, int index) {
        String nbt = func_82360_a(sender, arguments, index);
        try {
            NBTBase parsed = JsonToNBT.func_150315_a(nbt);
            if (!(parsed instanceof NBTTagCompound compound)) {
                throw new CommandException("commands.uraltezauber.cast.modifiers_not_compound");
            }
            return SpellModifierNbt.decode(compound, GameplayConfig.maxSpellCommandMultiplier);
        } catch (NBTException | IllegalArgumentException exception) {
            throw new CommandException("commands.uraltezauber.cast.invalid_modifiers", exception.getMessage());
        }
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
