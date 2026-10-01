package org.fentanylsolutions.uraltezauber.common.network;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.ChargeMovement;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server snapshot for client dash prediction. Clients cannot request arbitrary speeds. */
public final class PacketChargeState implements IMessage {

    private int entityId, ticks;
    private double speed;

    public PacketChargeState() {}

    PacketChargeState(int entityId, int ticks, double speed) {
        this.entityId = entityId;
        this.ticks = ticks;
        this.speed = speed;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(entityId);
        buffer.writeInt(ticks);
        buffer.writeDouble(speed);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        entityId = buffer.readInt();
        ticks = buffer.readInt();
        speed = buffer.readDouble();
    }

    boolean valid() {
        return ticks == 0 && speed == 0 || ChargeMovement.supported(ticks, speed, 0, 0);
    }

    public static final class Handler implements IMessageHandler<PacketChargeState, IMessage> {

        @Override
        public IMessage onMessage(PacketChargeState message, MessageContext context) {
            if (message.valid()) UralteZauber.proxy.handleChargeState(message.entityId, message.ticks, message.speed);
            return null;
        }
    }
}
