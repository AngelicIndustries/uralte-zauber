package org.fentanylsolutions.uraltezauber.common.network;

import java.nio.charset.StandardCharsets;

import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicDraw;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** A mage's own magic, sent to them; with the debug details while they watch them. */
public final class PacketMagicStats implements IMessage {

    private static final int ELEMENTS = SpellElement.values().length;
    private static final int MAX_TEXT = 256;

    private int version = NetworkProtocol.VERSION;
    private double capacity, reserve, outflow, inflow, efficiency, stamina, maxStamina, mental, maxMental;
    private final double[] affinity = new double[ELEMENTS], flow = new double[ELEMENTS],
        pressure = new double[ELEMENTS];
    private String drawLabel = "", roll = "";
    private boolean watching;
    private MagicDraw.Result draw;

    @SuppressWarnings("unused")
    public PacketMagicStats() {}

    PacketMagicStats(MagicStats stats) {
        capacity = stats.getCapacity();
        reserve = stats.getReserve();
        outflow = stats.getOutflow();
        inflow = stats.getInflow();
        efficiency = stats.getEfficiency();
        stamina = stats.getStamina();
        maxStamina = stats.getMaxStamina();
        mental = stats.getMental();
        maxMental = stats.getMaxMental();
        for (SpellElement element : SpellElement.values()) {
            affinity[element.ordinal()] = stats.getAffinity(element);
            flow[element.ordinal()] = stats.getFlow(element);
            pressure[element.ordinal()] = stats.getPressure(element);
        }
        watching = stats.isWatching();
        if (watching) {
            draw = stats.getLastDraw();
            drawLabel = stats.getLastDrawLabel();
            roll = stats.getLastRoll();
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        for (double value : new double[] { capacity, reserve, outflow, inflow, efficiency, stamina, maxStamina, mental,
            maxMental }) buffer.writeDouble(value);
        for (double value : affinity) buffer.writeDouble(value);
        for (double value : flow) buffer.writeDouble(value);
        buffer.writeBoolean(watching);
        if (!watching) return;
        for (double value : pressure) buffer.writeDouble(value);
        buffer.writeBoolean(draw != null);
        if (draw != null) {
            buffer.writeDouble(draw.need());
            buffer.writeDouble(draw.covered());
            buffer.writeDouble(draw.load());
            buffer.writeDouble(draw.staminaDrain());
            buffer.writeDouble(draw.shortfall());
        }
        writeString(buffer, drawLabel);
        writeString(buffer, roll);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        capacity = buffer.readDouble();
        reserve = buffer.readDouble();
        outflow = buffer.readDouble();
        inflow = buffer.readDouble();
        efficiency = buffer.readDouble();
        stamina = buffer.readDouble();
        maxStamina = buffer.readDouble();
        mental = buffer.readDouble();
        maxMental = buffer.readDouble();
        for (int i = 0; i < ELEMENTS; i++) affinity[i] = buffer.readDouble();
        for (int i = 0; i < ELEMENTS; i++) flow[i] = buffer.readDouble();
        watching = buffer.readBoolean();
        if (!watching) return;
        for (int i = 0; i < ELEMENTS; i++) pressure[i] = buffer.readDouble();
        if (buffer.readBoolean()) draw = new MagicDraw.Result(
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble(),
            buffer.readDouble());
        drawLabel = readString(buffer);
        roll = readString(buffer);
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
            .receive(
                capacity,
                reserve,
                outflow,
                inflow,
                efficiency,
                affinity,
                flow,
                stamina,
                maxStamina,
                mental,
                maxMental,
                watching,
                draw,
                drawLabel,
                roll,
                pressure);
    }

    public static final class Handler implements IMessageHandler<PacketMagicStats, IMessage> {

        @Override
        public IMessage onMessage(PacketMagicStats message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) UralteZauber.proxy.handleMagicStats(message);
            return null;
        }
    }
}
