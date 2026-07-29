package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketCastHeldWand implements IMessage {

    private int protocolVersion;

    @SuppressWarnings("unused")
    public PacketCastHeldWand() {}

    PacketCastHeldWand(int protocolVersion) {
        this.protocolVersion = protocolVersion;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
    }

    int getProtocolVersion() {
        return protocolVersion;
    }

    public static final class Handler implements IMessageHandler<PacketCastHeldWand, IMessage> {

        @Override
        public IMessage onMessage(PacketCastHeldWand message, MessageContext context) {
            if (message.protocolVersion != NetworkProtocol.VERSION) {
                return null;
            }
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(() -> cast(player));
            return null;
        }

        private static void cast(EntityPlayerMP player) {
            if (player.worldObj == null || player.worldObj.isRemote || !player.isEntityAlive()) {
                return;
            }
            SpellCastResult result = SpellCasting.beginHeldWandCast(player, player.getHeldItem());
            if (!result.isSuccess()) {
                UralteZauberNetwork.sendWandUseState(player, SpellIds.NONE, 0, false);
            }
            if (result.shouldNotifyPlayer()) {
                player.addChatMessage(
                    new ChatComponentTranslation("message.uraltezauber.cast." + result.getSerializedName()));
            }
        }
    }
}
