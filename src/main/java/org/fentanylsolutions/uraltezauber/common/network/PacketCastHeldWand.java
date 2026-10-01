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
    private int strafe;

    @SuppressWarnings("unused")
    public PacketCastHeldWand() {}

    PacketCastHeldWand(int protocolVersion, CastingHand hand) {
        this(protocolVersion, hand, 0);
    }

    PacketCastHeldWand(int protocolVersion, CastingHand hand, float strafe) {
        this.protocolVersion = protocolVersion;
        this.hand = hand;
        this.strafe = Float.isFinite(strafe) ? (int) Math.signum(strafe) : 0;
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        hand = CastingHand.fromNetworkId(buffer.readUnsignedByte());
        strafe = buffer.isReadable() ? buffer.readByte() : 0;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeByte(hand.getNetworkId());
        buffer.writeByte(strafe);
    }

    int getProtocolVersion() {
        return protocolVersion;
    }

    CastingHand getHand() {
        return hand;
    }

    int getStrafe() {
        return strafe;
    }

    public static final class Handler implements IMessageHandler<PacketCastHeldWand, IMessage> {

        @Override
        public IMessage onMessage(PacketCastHeldWand message, MessageContext context) {
            if (message.protocolVersion != NetworkProtocol.VERSION || message.hand == null
                || Math.abs(message.strafe) > 1) {
                return null;
            }
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            UralteZauberNetwork.enqueueServerTask(() -> PlayerHandCompat.withHand(player, message.hand, () -> {
                float oldStrafe = player.moveStrafing;
                player.moveStrafing = message.strafe;
                try {
                    return cast(player, message.hand);
                } finally {
                    player.moveStrafing = oldStrafe;
                }
            }));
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
