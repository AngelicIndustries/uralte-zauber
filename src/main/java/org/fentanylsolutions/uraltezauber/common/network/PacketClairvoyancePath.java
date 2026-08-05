package org.fentanylsolutions.uraltezauber.common.network;

import java.util.ArrayList;
import java.util.List;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyancePath;
import org.fentanylsolutions.uraltezauber.common.clairvoyance.ClairvoyanceTarget;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketClairvoyancePath implements IMessage {

    static final int MAX_DURATION_TICKS = 20 * 60 * 60 * 24;
    private static final int HEADER_BYTES = Integer.BYTES * 3;
    private static final int BYTES_PER_POINT = Integer.BYTES * 3;

    private int protocolVersion;
    private int durationTicks;
    private ClairvoyancePath path;
    private boolean validEncoding;

    @SuppressWarnings("unused")
    public PacketClairvoyancePath() {}

    PacketClairvoyancePath(ClairvoyancePath path, int durationTicks) {
        if (durationTicks <= 0 || durationTicks > MAX_DURATION_TICKS) {
            throw new IllegalArgumentException("Clairvoyance duration is outside the packet-safe range");
        }
        protocolVersion = NetworkProtocol.VERSION;
        this.durationTicks = durationTicks;
        this.path = path;
        validEncoding = path != null;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        validEncoding = false;
        path = null;
        if (buffer.readableBytes() < HEADER_BYTES) {
            buffer.skipBytes(buffer.readableBytes());
            return;
        }
        protocolVersion = buffer.readInt();
        durationTicks = buffer.readInt();
        int pointCount = buffer.readInt();
        long expectedBytes = (long) pointCount * BYTES_PER_POINT;
        if (pointCount <= 0 || pointCount > ClairvoyancePath.MAX_PACKET_POINTS
            || expectedBytes != buffer.readableBytes()) {
            buffer.skipBytes(buffer.readableBytes());
            return;
        }

        List<ClairvoyancePath.Point> points = new ArrayList<>(pointCount);
        for (int index = 0; index < pointCount; index++) {
            int x = buffer.readInt();
            int y = buffer.readInt();
            int z = buffer.readInt();
            if (!ClairvoyanceTarget.isValid(x, y, z)) {
                buffer.skipBytes(buffer.readableBytes());
                return;
            }
            points.add(new ClairvoyancePath.Point(x, y, z));
        }
        path = new ClairvoyancePath(points);
        validEncoding = true;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(durationTicks);
        List<ClairvoyancePath.Point> points = path.points();
        buffer.writeInt(points.size());
        for (ClairvoyancePath.Point point : points) {
            buffer.writeInt(point.x());
            buffer.writeInt(point.y());
            buffer.writeInt(point.z());
        }
    }

    ClairvoyancePath validatedPath() {
        return validEncoding && protocolVersion == NetworkProtocol.VERSION
            && durationTicks > 0
            && durationTicks <= MAX_DURATION_TICKS ? path : null;
    }

    int durationTicks() {
        return durationTicks;
    }

    public static final class Handler implements IMessageHandler<PacketClairvoyancePath, IMessage> {

        @Override
        public IMessage onMessage(PacketClairvoyancePath message, MessageContext context) {
            ClairvoyancePath validated = message.validatedPath();
            if (validated != null) {
                UralteZauber.proxy.handleClairvoyancePath(validated, message.durationTicks());
            }
            return null;
        }
    }
}
