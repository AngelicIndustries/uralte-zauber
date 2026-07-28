package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketPlayerSpellData implements IMessage {

    private int protocolVersion;
    private NBTTagCompound data;

    @SuppressWarnings("unused")
    public PacketPlayerSpellData() {}

    PacketPlayerSpellData(PlayerSpellData data) {
        protocolVersion = NetworkProtocol.VERSION;
        this.data = data.writeSyncData();
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        data = ByteBufUtils.readTag(buffer);
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeTag(buffer, data);
    }

    public int getProtocolVersion() {
        return protocolVersion;
    }

    public NBTTagCompound getData() {
        return data;
    }

    public static final class Handler implements IMessageHandler<PacketPlayerSpellData, IMessage> {

        @Override
        public IMessage onMessage(PacketPlayerSpellData message, MessageContext context) {
            UralteZauber.proxy.handlePlayerSpellData(message);
            return null;
        }
    }
}
