package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketSpellEntityEffect implements IMessage {

    private static final double MAX_WORLD_COORDINATE = 30_000_000;

    private int protocolVersion;
    private String effectId;
    private int entityId;
    private double x;
    private double y;
    private double z;

    @SuppressWarnings("unused")
    public PacketSpellEntityEffect() {}

    PacketSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z) {
        protocolVersion = NetworkProtocol.VERSION;
        this.effectId = effectId.toString();
        this.entityId = entityId;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        effectId = ByteBufUtils.readUTF8String(buffer);
        entityId = buffer.readInt();
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeInt(entityId);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null
            || effectId.length() > 128
            || entityId < 0
            || !validCoordinate(x)
            || !validCoordinate(y)
            || !validCoordinate(z)) {
            return null;
        }
        try {
            return SpellIds.parse(effectId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    int entityId() {
        return entityId;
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

    private static boolean validCoordinate(double coordinate) {
        return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_WORLD_COORDINATE;
    }

    public static final class Handler implements IMessageHandler<PacketSpellEntityEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketSpellEntityEffect message, MessageContext context) {
            ResourceLocation id = message.validatedEffectId();
            if (id != null) {
                UralteZauber.proxy
                    .handleSpellEntityEffect(id, message.entityId(), message.x(), message.y(), message.z());
            }
            return null;
        }
    }
}
