package org.fentanylsolutions.uraltezauber.common.network;

import java.nio.charset.StandardCharsets;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.magic.ChanneledCasting;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** A channelled spell's shape, from the client that charged it, and whether to cast it. */
public final class PacketChannelCast implements IMessage {

    private static final int MAX_STATS = 3, MAX_ID = 128;

    private int version = NetworkProtocol.VERSION;
    private CastingHand hand;
    private String spell = "";
    private int[] steps = new int[0];
    private ChanneledCasting.Action action;

    @SuppressWarnings("unused")
    public PacketChannelCast() {}

    PacketChannelCast(CastingHand hand, ResourceLocation spell, int[] steps, ChanneledCasting.Action action) {
        this.hand = hand;
        this.spell = spell.toString();
        this.steps = steps;
        this.action = action;
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        buffer.writeByte(hand.getNetworkId());
        byte[] id = spell.getBytes(StandardCharsets.UTF_8);
        buffer.writeByte(id.length);
        buffer.writeBytes(id);
        buffer.writeByte(steps.length);
        for (int step : steps) buffer.writeByte(step);
        buffer.writeByte(action.ordinal());
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        hand = CastingHand.fromNetworkId(buffer.readUnsignedByte());
        int length = buffer.readUnsignedByte();
        if (length > MAX_ID) {
            version = -1;
            return;
        }
        byte[] id = new byte[length];
        buffer.readBytes(id);
        spell = new String(id, StandardCharsets.UTF_8);
        int count = Math.min(buffer.readUnsignedByte(), MAX_STATS);
        steps = new int[count];
        for (int i = 0; i < count; i++) steps[i] = buffer.readUnsignedByte();
        int ordinal = buffer.readUnsignedByte();
        ChanneledCasting.Action[] actions = ChanneledCasting.Action.values();
        action = ordinal < actions.length ? actions[ordinal] : null;
    }

    public static final class Handler implements IMessageHandler<PacketChannelCast, IMessage> {

        @Override
        public IMessage onMessage(PacketChannelCast message, MessageContext context) {
            if (message.version != NetworkProtocol.VERSION || message.hand == null
                || message.action == null
                || message.spell.isEmpty()) return null;
            EntityPlayerMP player = context.getServerHandler().playerEntity;
            ResourceLocation spell = new ResourceLocation(message.spell);
            UralteZauberNetwork.enqueueServerTask(
                () -> ChanneledCasting.requestAndReport(player, message.hand, spell, message.steps, message.action));
            return null;
        }
    }
}
