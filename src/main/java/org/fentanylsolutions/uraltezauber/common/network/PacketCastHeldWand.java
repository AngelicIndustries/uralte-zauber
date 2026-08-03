package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketCastHeldWand implements IMessage {

    private int protocolVersion;
    private CastingHand hand;

    @SuppressWarnings("unused")
    public PacketCastHeldWand() {}

    PacketCastHeldWand(int protocolVersion, CastingHand hand) {
        this.protocolVersion = protocolVersion;
        this.hand = hand;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        hand = CastingHand.fromNetworkId(buffer.readUnsignedByte());
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeByte(hand.getNetworkId());
    }

    int getProtocolVersion() {
        return protocolVersion;
    }

    CastingHand getHand() {
        return hand;
    }

    public static final class Handler implements IMessageHandler<PacketCastHeldWand, IMessage> {

        @Override
        public IMessage onMessage(PacketCastHeldWand message, MessageContext context) {
            if (message.protocolVersion != NetworkProtocol.VERSION || message.hand == null) {
                return null;
            }
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(
                () -> PlayerHandCompat.withHand(player, message.hand, () -> cast(player, message.hand)));
            return null;
        }

        private static Void cast(EntityPlayerMP player, CastingHand hand) {
            if (player.worldObj == null || player.worldObj.isRemote || !player.isEntityAlive()) {
                return null;
            }
            SpellCastResult result = SpellCasting
                .beginHeldWandCast(player, PlayerHandCompat.getItem(player, hand), hand);
            if (!result.isSuccess()) {
                UralteZauberNetwork.sendWandUseState(player, SpellIds.NONE, 0, false);
            }
            if (result.shouldNotifyPlayer()) {
                player.addChatMessage(
                    new ChatComponentTranslation("message.uraltezauber.cast." + result.getSerializedName()));
            }
            return null;
        }
    }
}
