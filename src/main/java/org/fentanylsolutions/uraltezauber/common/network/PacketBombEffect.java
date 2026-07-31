package org.fentanylsolutions.uraltezauber.common.network;

import java.util.Arrays;
import java.util.List;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

public final class PacketBombEffect implements IMessage {

    private static final double MAX_WORLD_COORDINATE = 30_000_000;
    private static final float MAX_BLAST_MULTIPLIER = 16;
    private static final int MAX_SECONDARY_TARGETS = 64;

    private int protocolVersion;
    private String effectId;
    private double x;
    private double y;
    private double z;
    private float blastMultiplier;
    private int[] secondaryTargetIds = new int[0];
    private boolean validTargetIds = true;

    @SuppressWarnings("unused")
    public PacketBombEffect() {}

    PacketBombEffect(ResourceLocation effectId, double x, double y, double z, float blastMultiplier) {
        this(effectId, x, y, z, blastMultiplier, java.util.Collections.emptyList());
    }

    PacketBombEffect(ResourceLocation effectId, double x, double y, double z, float blastMultiplier,
        List<Integer> secondaryTargetIds) {
        protocolVersion = NetworkProtocol.VERSION;
        this.effectId = effectId.toString();
        this.x = x;
        this.y = y;
        this.z = z;
        this.blastMultiplier = blastMultiplier;
        if (secondaryTargetIds.size() > MAX_SECONDARY_TARGETS) {
            throw new IllegalArgumentException("Too many secondary bomb targets");
        }
        this.secondaryTargetIds = new int[secondaryTargetIds.size()];
        for (int index = 0; index < secondaryTargetIds.size(); index++) {
            Integer entityId = secondaryTargetIds.get(index);
            if (entityId == null || entityId < 0) {
                throw new IllegalArgumentException("Secondary bomb target IDs must be non-negative");
            }
            this.secondaryTargetIds[index] = entityId;
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        effectId = ByteBufUtils.readUTF8String(buffer);
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        blastMultiplier = buffer.readFloat();
        int targetCount = buffer.readInt();
        if (targetCount < 0 || targetCount > MAX_SECONDARY_TARGETS) {
            validTargetIds = false;
            secondaryTargetIds = new int[0];
            return;
        }
        secondaryTargetIds = new int[targetCount];
        for (int index = 0; index < targetCount; index++) {
            secondaryTargetIds[index] = buffer.readInt();
            if (secondaryTargetIds[index] < 0) {
                validTargetIds = false;
            }
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        ByteBufUtils.writeUTF8String(buffer, effectId);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(blastMultiplier);
        buffer.writeInt(secondaryTargetIds.length);
        for (int entityId : secondaryTargetIds) {
            buffer.writeInt(entityId);
        }
    }

    ResourceLocation validatedEffectId() {
        if (protocolVersion != NetworkProtocol.VERSION || effectId == null
            || effectId.length() > 128
            || !validCoordinate(x)
            || !validCoordinate(y)
            || !validCoordinate(z)
            || blastMultiplier < 0
            || blastMultiplier > MAX_BLAST_MULTIPLIER
            || !Float.isFinite(blastMultiplier)
            || !validTargetIds) {
            return null;
        }
        try {
            return SpellIds.parse(effectId);
        } catch (IllegalArgumentException exception) {
            return null;
        }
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

    float blastMultiplier() {
        return blastMultiplier;
    }

    int[] secondaryTargetIds() {
        return Arrays.copyOf(secondaryTargetIds, secondaryTargetIds.length);
    }

    private static boolean validCoordinate(double coordinate) {
        return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_WORLD_COORDINATE;
    }

    public static final class Handler implements IMessageHandler<PacketBombEffect, IMessage> {

        @Override
        public IMessage onMessage(PacketBombEffect message, MessageContext context) {
            ResourceLocation id = message.validatedEffectId();
            if (id != null) {
                UralteZauber.proxy.handleBombEffect(
                    id,
                    message.x(),
                    message.y(),
                    message.z(),
                    message.blastMultiplier(),
                    message.secondaryTargetIds());
            }
            return null;
        }
    }
}
