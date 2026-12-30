package industries.angelic.uraltezauber.common.network;

import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

public final class PacketSpellEntityEffect implements IMessage {

    private static final double MAX_WORLD_COORDINATE = 30_000_000;

    private int protocolVersion;
    private String effectId;
    private int entityId;
    private double x;
    private double y;
    private double z;
    private float scale = 1;

    @SuppressWarnings("unused")
    public PacketSpellEntityEffect() {}

    PacketSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z) {
        this(effectId, entityId, x, y, z, 1);
    }

    PacketSpellEntityEffect(ResourceLocation effectId, int entityId, double x, double y, double z, float scale) {
        this.scale = scale;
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
        scale = buffer.isReadable() ? buffer.readFloat() : 1;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeInt(entityId);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        if (scale != 1) buffer.writeFloat(scale);
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null
            || effectId.length() > 128
            || !Float.isFinite(scale)
            || scale < 1
            || scale > 3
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

    float scale() {
        return scale;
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
                UralteZauber.proxy.handleSpellEntityEffect(
                    id,
                    message.entityId(),
                    message.x(),
                    message.y(),
                    message.z(),
                    message.scale());
            }
            return null;
        }
    }
}
