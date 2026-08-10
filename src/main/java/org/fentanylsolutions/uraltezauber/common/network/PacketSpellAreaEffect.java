package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Bounded server-to-client presentation packet for instantaneous area spells. */
public final class PacketSpellAreaEffect implements IMessage {

    static final double MAX_RADIUS = 128;
    private static final double MAX_WORLD_COORDINATE = 30_000_000;

    private int protocolVersion;
    private String effectId;
    private double x;
    private double y;
    private double z;
    private double radius;

    @SuppressWarnings("unused")
    public PacketSpellAreaEffect() {}

    PacketSpellAreaEffect(ResourceLocation effectId, double x, double y, double z, double radius) {
        protocolVersion = NetworkProtocol.VERSION;
        this.effectId = effectId.toString();
        this.x = x;
        this.y = y;
        this.z = z;
        this.radius = radius;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        effectId = ByteBufUtils.readUTF8String(buffer);
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        radius = buffer.readDouble();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeDouble(radius);
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null
            || effectId.length() > 128
            || !validCoordinate(x)
            || !validCoordinate(y)
            || !validCoordinate(z)
            || !Double.isFinite(radius)
            || radius < 0
            || radius > MAX_RADIUS) {
            return null;
        }
        try {
            return SpellIds.parse(effectId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    double x() {
        return x;
    }

    double y() {
        return y;
    }

    double z() {
        return z;
    }

    double radius() {
        return radius;
    }

    private static boolean validCoordinate(double coordinate) {
        return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_WORLD_COORDINATE;
    }

    public static final class Handler implements IMessageHandler<PacketSpellAreaEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketSpellAreaEffect message, MessageContext context) {
            ResourceLocation id = message.validatedEffectId();
            if (id != null) {
                UralteZauber.proxy.handleSpellAreaEffect(id, message.x(), message.y(), message.z(), message.radius());
            }
            return null;
        }
    }
}
