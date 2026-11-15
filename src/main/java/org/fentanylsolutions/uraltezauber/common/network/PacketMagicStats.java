package org.fentanylsolutions.uraltezauber.common.network;

import java.nio.charset.StandardCharsets;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** A mage's own magic, sent to them; with the debug details while they watch them. */
public final class PacketMagicStats implements IMessage {

    private static final int ELEMENTS = MagicElement.values().length;
    private static final int MAX_TEXT = 256;

    private int version = NetworkProtocol.VERSION;
    private MagicStats.Snapshot snapshot = new MagicStats.Snapshot();

    @SuppressWarnings("unused")
    public PacketMagicStats() {}

    PacketMagicStats(MagicStats stats) {
        snapshot = stats.snapshot();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        MagicStats.Snapshot s = snapshot;
        buffer.writeInt(version);
        for (double value : new double[] { s.capacity, s.reserve, s.outflux, s.influx, s.stamina, s.maxStamina,
            s.composure, s.maxComposure }) buffer.writeDouble(value);
        buffer.writeByte(s.stage);
        buffer.writeByte(s.projective);
        buffer.writeByte(s.receptive);
        buffer.writeByte(s.reservoirs);
        for (int i = 0; i < ELEMENTS; i++) {
            buffer.writeDouble(s.affinity[i]);
            buffer.writeByte(s.foci[i]);
        }
        buffer.writeBoolean(s.watching);
        if (!s.watching) return;
        for (double value : s.pressure) buffer.writeDouble(value);
        buffer.writeDouble(s.outfluxTraining);
        buffer.writeDouble(s.influxTraining);
        buffer.writeDouble(s.reserveTraining);
        buffer.writeBoolean(s.lastDraw != null);
        if (s.lastDraw != null) {
            buffer.writeDouble(s.lastDraw.need());
            buffer.writeDouble(s.lastDraw.covered());
            buffer.writeDouble(s.lastDraw.load());
            buffer.writeDouble(s.lastDraw.staminaDrain());
            buffer.writeDouble(s.lastDraw.shortfall());
        }
        writeString(buffer, s.lastDrawLabel);
        writeString(buffer, s.lastRoll);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        MagicStats.Snapshot s = snapshot;
        s.capacity = buffer.readDouble();
        s.reserve = buffer.readDouble();
        s.outflux = buffer.readDouble();
        s.influx = buffer.readDouble();
        s.stamina = buffer.readDouble();
        s.maxStamina = buffer.readDouble();
        s.composure = buffer.readDouble();
        s.maxComposure = buffer.readDouble();
        s.stage = buffer.readUnsignedByte();
        s.projective = buffer.readUnsignedByte();
        s.receptive = buffer.readUnsignedByte();
        s.reservoirs = buffer.readUnsignedByte();
        for (int i = 0; i < ELEMENTS; i++) {
            s.affinity[i] = buffer.readDouble();
            s.foci[i] = buffer.readUnsignedByte();
        }
        s.watching = buffer.readBoolean();
        if (!s.watching) return;
        for (int i = 0; i < ELEMENTS; i++) s.pressure[i] = buffer.readDouble();
        s.outfluxTraining = buffer.readDouble();
        s.influxTraining = buffer.readDouble();
        s.reserveTraining = buffer.readDouble();
        if (buffer.readBoolean()) s.lastDraw = new MagicDraw.Result(
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble());
        s.lastDrawLabel = readString(buffer);
        s.lastRoll = readString(buffer);
    }

    private static void writeString(ByteBuf buffer, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        int length = Math.min(bytes.length, MAX_TEXT);
        buffer.writeShort(length);
        buffer.writeBytes(bytes, 0, length);
    }

    private static String readString(ByteBuf buffer) {
        int length = Math.min(buffer.readUnsignedShort(), MAX_TEXT);
        byte[] bytes = new byte[length];
        buffer.readBytes(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Applies the snapshot to the client player's copy. Called on the client thread. */
    public void apply(EntityPlayer player) {
        MagicStats.getOrCreate(player)
            .receive(snapshot);
    }

    public static final class Handler implements IMessageHandler<PacketMagicStats, IMessage> {

        @Override
        public IMessage onMessage(PacketMagicStats message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) UralteZauber.proxy.handleMagicStats(message);
            return null;
        }
    }
}
