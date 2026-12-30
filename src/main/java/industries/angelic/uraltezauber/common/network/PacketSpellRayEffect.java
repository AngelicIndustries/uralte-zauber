package industries.angelic.uraltezauber.common.network;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

public final class PacketSpellRayEffect implements IMessage {

    private static final double MAX_EFFECT_DISTANCE = 256;

    private int protocolVersion;
    private String effectId;
    private double originX;
    private double originY;
    private double originZ;
    private double directionX;
    private double directionY;
    private double directionZ;
    private double distance;
    private int casterEntityId;
    private int targetEntityId;
    private float scale = 1;

    @SuppressWarnings("unused")
    public PacketSpellRayEffect() {}

    PacketSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace) {
        this(effectId, trace, null);
    }

    PacketSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace, EntityLivingBase caster) {
        this(
            effectId,
            trace,
            caster,
            industries.angelic.uraltezauber.common.casting.SpellCasting.rayScale(caster, effectId));
    }

    PacketSpellRayEffect(ResourceLocation effectId, SpellRayTrace trace, EntityLivingBase caster, float scale) {
        protocolVersion = NetworkProtocol.VERSION;
        this.effectId = effectId.toString();
        this.scale = scale;
        Vec3 origin = trace.getOrigin();
        Vec3 direction = trace.getDirection();
        originX = origin.xCoord;
        originY = origin.yCoord;
        originZ = origin.zCoord;
        directionX = direction.xCoord;
        directionY = direction.yCoord;
        directionZ = direction.zCoord;
        distance = trace.getDistance();
        casterEntityId = caster == null ? -1 : caster.getEntityId();
        targetEntityId = trace.getHit() != null && trace.getHit().entityHit != null
            ? trace.getHit().entityHit.getEntityId()
            : -1;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        effectId = ByteBufUtils.readUTF8String(buffer);
        originX = buffer.readDouble();
        originY = buffer.readDouble();
        originZ = buffer.readDouble();
        directionX = buffer.readDouble();
        directionY = buffer.readDouble();
        directionZ = buffer.readDouble();
        distance = buffer.readDouble();
        casterEntityId = buffer.readInt();
        targetEntityId = buffer.readInt();
        scale = buffer.isReadable() ? buffer.readFloat() : 1;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeDouble(originX);
        buffer.writeDouble(originY);
        buffer.writeDouble(originZ);
        buffer.writeDouble(directionX);
        buffer.writeDouble(directionY);
        buffer.writeDouble(directionZ);
        buffer.writeDouble(distance);
        buffer.writeInt(casterEntityId);
        buffer.writeInt(targetEntityId);
        buffer.writeFloat(scale);
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null
            || effectId.length() > 128
            || !Float.isFinite(scale)
            || scale < 1
            || scale > 3
            || casterEntityId < -1
            || !finite(originX, originY, originZ, directionX, directionY, directionZ, distance)
            || distance < 0
            || distance > MAX_EFFECT_DISTANCE) {
            return null;
        }
        double directionLengthSquared = directionX * directionX + directionY * directionY + directionZ * directionZ;
        if (Math.abs(directionLengthSquared - 1) > 0.01) {
            return null;
        }
        try {
            return SpellIds.parse(effectId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    Vec3 origin() {
        return Vec3.createVectorHelper(originX, originY, originZ);
    }

    Vec3 direction() {
        return Vec3.createVectorHelper(directionX, directionY, directionZ);
    }

    double distance() {
        return distance;
    }

    float scale() {
        return scale;
    }

    int targetEntityId() {
        return targetEntityId;
    }

    int casterEntityId() {
        return casterEntityId;
    }

    private static boolean finite(double... values) {
        for (double value : values) {
            if (!Double.isFinite(value)) {
                return false;
            }
        }
        return true;
    }

    public static final class Handler implements IMessageHandler<PacketSpellRayEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketSpellRayEffect message, MessageContext context) {
            ResourceLocation id = message.validatedEffectId();
            if (id != null) {
                UralteZauber.proxy.handleSpellRayEffect(
                    id,
                    message.origin(),
                    message.direction(),
                    message.distance(),
                    message.casterEntityId(),
                    message.targetEntityId(),
                    message.scale());
            }
            return null;
        }
    }
}
