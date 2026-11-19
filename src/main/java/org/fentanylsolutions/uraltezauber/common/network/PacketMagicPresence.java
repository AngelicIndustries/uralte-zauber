package org.fentanylsolutions.uraltezauber.common.network;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.magic.MagicElement;
import org.fentanylsolutions.uraltezauber.common.magic.MagicStats;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * What others can sense of a mage, sent to the players who see them: their affinities, stamina and composure, so that
 * a spell aimed at them shows its price before it is cast.
 */
public final class PacketMagicPresence implements IMessage {

    private static final int ELEMENTS = MagicElement.values().length;

    private int version = NetworkProtocol.VERSION;
    int entityId;
    final double[] affinity = new double[ELEMENTS];
    double stamina, maxStamina, composure, maxComposure;

    @SuppressWarnings("unused")
    public PacketMagicPresence() {}

    /** What can be sensed of a creature that is not a player: only its affinities. */
    PacketMagicPresence(int entityId, double[] affinity) {
        this.entityId = entityId;
        System.arraycopy(affinity, 0, this.affinity, 0, ELEMENTS);
    }

    PacketMagicPresence(int entityId, MagicStats stats) {
        this.entityId = entityId;
        for (MagicElement element : MagicElement.values()) affinity[element.ordinal()] = stats.getAffinity(element);
        stamina = stats.getStamina();
        maxStamina = stats.getMaxStamina();
        composure = stats.getComposure();
        maxComposure = stats.getMaxComposure();
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(version);
        buffer.writeInt(entityId);
        for (double value : affinity) buffer.writeDouble(value);
        buffer.writeDouble(stamina);
        buffer.writeDouble(maxStamina);
        buffer.writeDouble(composure);
        buffer.writeDouble(maxComposure);
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        version = buffer.readInt();
        if (version != NetworkProtocol.VERSION) return;
        entityId = buffer.readInt();
        for (int i = 0; i < ELEMENTS; i++) affinity[i] = buffer.readDouble();
        stamina = buffer.readDouble();
        maxStamina = buffer.readDouble();
        composure = buffer.readDouble();
        maxComposure = buffer.readDouble();
    }

    public int getEntityId() {
        return entityId;
    }

    /** Applies what was sensed to the client's copy of that player's or creature's magic. On the client thread. */
    public void apply(EntityLivingBase entity) {
        if (entity instanceof EntityPlayer player) MagicStats.getOrCreate(player)
            .receivePresence(affinity, stamina, maxStamina, composure, maxComposure);
        else org.fentanylsolutions.uraltezauber.common.magic.MobMagic.receive(entity, affinity);
    }

    public static final class Handler implements IMessageHandler<PacketMagicPresence, IMessage> {

        @Override
        public IMessage onMessage(PacketMagicPresence message, MessageContext context) {
            if (message.version == NetworkProtocol.VERSION) UralteZauber.proxy.handleMagicPresence(message);
            return null;
        }
    }
}
