package industries.angelic.uraltezauber.common.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import io.netty.buffer.ByteBuf;

/** The spells a player keeps standing and what each costs a second, for the indicator above their reserve. */
public final class PacketSustainedCasts implements IMessage {

    private static final int MAX_ENTRIES = 64, MAX_SHOWN = 1024;

    private int version = NetworkProtocol.VERSION;
    private final List<SustainedCasts.Entry> entries = new ArrayList<>();

    @SuppressWarnings("unused")
    public PacketSustainedCasts() {}

    PacketSustainedCasts(List<SustainedCasts.Entry> entries) {
        this.entries.addAll(entries.subList(0, Math.min(entries.size(), MAX_ENTRIES)));
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        buffer.writeByte(entries.size());
        for (SustainedCasts.Entry entry : entries) {
            ByteBufUtils.writeUTF8String(buffer, entry.spell.toString());
            buffer.writeFloat((float) entry.upkeep);
            writeInts(buffer, entry.placedEntities);
            writeInts(buffer, entry.placedBlocks);
            writeInts(buffer, entry.followers);
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        int count = Math.min(buffer.readUnsignedByte(), MAX_ENTRIES);
        for (int i = 0; i < count; i++) {
            String spell = ByteBufUtils.readUTF8String(buffer);
            float upkeep = buffer.readFloat();
            int[] placedEntities = readInts(buffer), placedBlocks = readInts(buffer), followers = readInts(buffer);
            if (placedBlocks.length % 3 != 0) placedBlocks = new int[0];
            if (spell.length() <= 128 && Float.isFinite(upkeep)) entries.add(
                new SustainedCasts.Entry(new ResourceLocation(spell), upkeep, placedEntities, placedBlocks, followers));
        }
    }

    private static void writeInts(ByteBuf buffer, int[] values) {
        int count = Math.min(values.length, MAX_SHOWN);
        buffer.writeShort(count);
        for (int i = 0; i < count; i++) buffer.writeInt(values[i]);
    }

    private static int[] readInts(ByteBuf buffer) {
        int[] values = new int[Math.min(buffer.readUnsignedShort(), MAX_SHOWN)];
        for (int i = 0; i < values.length; i++) values[i] = buffer.readInt();
        return values;
    }

    public List<SustainedCasts.Entry> getEntries() {
        return entries;
    }

    public static final class Handler implements IMessageHandler<PacketSustainedCasts, IMessage> {

        @Override
        public IMessage onMessage(PacketSustainedCasts message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) UralteZauber.proxy.handleSustainedCasts(message);
            return null;
        }
    }
}
