package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.player.EntityPlayerMP;

import org.fentanylsolutions.uraltezauber.common.wand.WandSelection;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketCycleHeldWand implements IMessage {

    private int protocolVersion;
    private int direction;

    @SuppressWarnings("unused")
    public PacketCycleHeldWand() {}

    PacketCycleHeldWand(int protocolVersion, int direction) {
        this.protocolVersion = protocolVersion;
        this.direction = direction;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        direction = buffer.readByte();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeByte(direction);
    }

    int getProtocolVersion() {
        return protocolVersion;
    }

    int getDirection() {
        return direction;
    }

    public static final class Handler implements IMessageHandler<PacketCycleHeldWand, IMessage> {

        @Override
        public IMessage onMessage(PacketCycleHeldWand message, MessageContext context) {
            if (message.protocolVersion != NetworkProtocol.VERSION || Math.abs(message.direction) != 1) {
                return null;
            }
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(() -> cycle(player, message.direction));
            return null;
        }

        private static void cycle(EntityPlayerMP player, int direction) {
            if (player.worldObj != null && !player.worldObj.isRemote && player.isEntityAlive()) {
                WandSelection.cycleHeldWand(player, direction);
            }
        }
    }
}
