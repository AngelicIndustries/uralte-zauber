package org.fentanylsolutions.uraltezauber.common.network;

import java.util.HashMap;
import java.util.Map;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.TimeDilation;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketTimeDilation implements IMessage {

    private int dimension;
    private long time;
    private boolean valid;
    private final Map<Integer, Integer> intervals = new HashMap<>();

    public PacketTimeDilation() {}

    PacketTimeDilation(int dimension, long time, Map<Integer, Integer> values) {
        this.dimension = dimension;
        this.time = time;
        intervals.putAll(values);
        valid = true;
    }

    @Override
    public void toBytes(ByteBuf b) {
        b.writeInt(dimension);
        b.writeLong(time);
        b.writeShort(intervals.size());
        for (var entry : intervals.entrySet()) {
            b.writeInt(entry.getKey());
            b.writeByte(entry.getValue());
        }
    }

    @Override
    public void fromBytes(ByteBuf b) {
        valid = false;
        intervals.clear();
        if (b.readableBytes() < 14) return;
        dimension = b.readInt();
        time = b.readLong();
        int count = b.readUnsignedShort();
        if (time < 0 || count > TimeDilation.MAX_TARGETS || b.readableBytes() != count * 5) return;
        for (int i = 0; i < count; i++) {
            int id = b.readInt(), interval = b.readUnsignedByte();
            if (id < 0 || interval < 2 || interval > TimeDilation.FROZEN || intervals.put(id, interval) != null) return;
        }
        valid = true;
    }

    boolean valid() {
        return valid;
    }

    Map<Integer, Integer> intervals() {
        return new HashMap<>(intervals);
    }

    public static final class Handler implements IMessageHandler<PacketTimeDilation, IMessage> {

        @Override
        public IMessage onMessage(PacketTimeDilation message, MessageContext context) {
            if (message.valid)
                UralteZauber.proxy.handleTimeDilation(message.dimension, message.time, message.intervals);
            return null;
        }
    }
}
