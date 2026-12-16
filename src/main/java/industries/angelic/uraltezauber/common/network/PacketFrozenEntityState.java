package industries.angelic.uraltezauber.common.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;
import io.netty.buffer.ByteBuf;

public final class PacketFrozenEntityState implements IMessage {

    private static final double MAX_WORLD_COORDINATE = 30_000_000;
    private static final int MAX_PART_SNAPSHOTS = 128;

    private int protocolVersion;
    private int entityId;
    private int materialId;
    private long expiresAt;
    private int hitsRemaining;
    private int dimension;
    private double x;
    private double y;
    private double z;
    private float yaw;
    private float pitch;
    private float headYaw;
    private float bodyYaw;
    private List<MultipartEntitySupport.PartSnapshot> partSnapshots = Collections.emptyList();

    @SuppressWarnings("unused")
    public PacketFrozenEntityState() {}

    PacketFrozenEntityState(EntityLivingBase entity) {
        this(entity, MultipartEntitySupport.snapshotParts(entity));
    }

    PacketFrozenEntityState(EntityLivingBase entity, List<MultipartEntitySupport.PartSnapshot> partSnapshots) {
        protocolVersion = NetworkProtocol.VERSION;
        entityId = entity.getEntityId();
        FrozenEntityState.Snapshot snapshot = FrozenEntityState.snapshot(entity);
        materialId = snapshot.material()
            .networkId();
        expiresAt = snapshot.expiresAt();
        hitsRemaining = snapshot.hitsRemaining();
        dimension = snapshot.dimension();
        x = snapshot.x();
        y = snapshot.y();
        z = snapshot.z();
        yaw = snapshot.yaw();
        pitch = snapshot.pitch();
        headYaw = snapshot.headYaw();
        bodyYaw = snapshot.bodyYaw();
        if (snapshot.frozen() && partSnapshots != null) {
            if (partSnapshots.size() > MAX_PART_SNAPSHOTS) {
                throw new IllegalArgumentException("Too many multipart snapshots: " + partSnapshots.size());
            }
            this.partSnapshots = new ArrayList<>(partSnapshots);
        } else {
            this.partSnapshots = Collections.emptyList();
        }
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
        protocolVersion = buffer.readInt();
        entityId = buffer.readInt();
        materialId = buffer.readUnsignedByte();
        expiresAt = buffer.readLong();
        hitsRemaining = buffer.readInt();
        dimension = buffer.readInt();
        x = buffer.readDouble();
        y = buffer.readDouble();
        z = buffer.readDouble();
        yaw = buffer.readFloat();
        pitch = buffer.readFloat();
        headYaw = buffer.readFloat();
        bodyYaw = buffer.readFloat();
        int partCount = buffer.readUnsignedByte();
        partSnapshots = new ArrayList<>(partCount);
        for (int index = 0; index < partCount; index++) {
            partSnapshots.add(
                new MultipartEntitySupport.PartSnapshot(
                    buffer.readInt(),
                    buffer.readUnsignedByte(),
                    buffer.readDouble(),
                    buffer.readDouble(),
                    buffer.readDouble(),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readFloat(),
                    buffer.readInt(),
                    new MultipartEntitySupport.PartBox(
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readDouble(),
                        buffer.readDouble())));
        }
    }

    @Override
    public void toBytes(ByteBuf buffer) {
        buffer.writeInt(protocolVersion);
        buffer.writeInt(entityId);
        buffer.writeByte(materialId);
        buffer.writeLong(expiresAt);
        buffer.writeInt(hitsRemaining);
        buffer.writeInt(dimension);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(yaw);
        buffer.writeFloat(pitch);
        buffer.writeFloat(headYaw);
        buffer.writeFloat(bodyYaw);
        buffer.writeByte(partSnapshots.size());
        for (MultipartEntitySupport.PartSnapshot part : partSnapshots) {
            buffer.writeInt(part.entityId());
            buffer.writeByte(part.partIndex());
            buffer.writeDouble(part.x());
            buffer.writeDouble(part.y());
            buffer.writeDouble(part.z());
            buffer.writeFloat(part.yaw());
            buffer.writeFloat(part.pitch());
            buffer.writeFloat(part.headYaw());
            buffer.writeFloat(part.bodyYaw());
            buffer.writeInt(part.animationTicks());
            MultipartEntitySupport.PartBox box = part.box();
            buffer.writeDouble(box.minX());
            buffer.writeDouble(box.minY());
            buffer.writeDouble(box.minZ());
            buffer.writeDouble(box.maxX());
            buffer.writeDouble(box.maxY());
            buffer.writeDouble(box.maxZ());
        }
    }

    boolean isValid() {
        StatueMaterial material = StatueMaterial.fromNetworkId(materialId);
        return protocolVersion == NetworkProtocol.VERSION && entityId >= 0
            && material.networkId() == materialId
            && partSnapshots.size() <= MAX_PART_SNAPSHOTS
            && (material != StatueMaterial.NONE || partSnapshots.isEmpty())
            && (material != StatueMaterial.ICE || (expiresAt > 0 && hitsRemaining > 0))
            && (material == StatueMaterial.NONE || (validCoordinate(x) && validCoordinate(y)
                && validCoordinate(z)
                && Float.isFinite(yaw)
                && Float.isFinite(pitch)
                && Float.isFinite(headYaw)
                && Float.isFinite(bodyYaw)
                && validParts()));
    }

    int entityId() {
        return entityId;
    }

    FrozenEntityState.Snapshot snapshot() {
        StatueMaterial material = StatueMaterial.fromNetworkId(materialId);
        return material != StatueMaterial.NONE
            ? new FrozenEntityState.Snapshot(
                material,
                expiresAt,
                hitsRemaining,
                dimension,
                x,
                y,
                z,
                yaw,
                pitch,
                headYaw,
                bodyYaw)
            : FrozenEntityState.Snapshot.THAWED;
    }

    List<MultipartEntitySupport.PartSnapshot> partSnapshots() {
        return Collections.unmodifiableList(partSnapshots);
    }

    private boolean validParts() {
        for (MultipartEntitySupport.PartSnapshot part : partSnapshots) {
            if (part.entityId() < 0 || part.partIndex() < 0
                || part.partIndex() >= MAX_PART_SNAPSHOTS
                || part.animationTicks() < 0
                || !validCoordinate(part.x())
                || !validCoordinate(part.y())
                || !validCoordinate(part.z())
                || !Float.isFinite(part.yaw())
                || !Float.isFinite(part.pitch())
                || !Float.isFinite(part.headYaw())
                || !Float.isFinite(part.bodyYaw())
                || part.box() == null
                || !part.box()
                    .isValid()) {
                return false;
            }
        }
        return true;
    }

    private static boolean validCoordinate(double coordinate) {
        return Double.isFinite(coordinate) && Math.abs(coordinate) <= MAX_WORLD_COORDINATE;
    }

    public static final class Handler implements IMessageHandler<PacketFrozenEntityState, IMessage> {

        @Override
        public IMessage onMessage(PacketFrozenEntityState message, MessageContext context) {
            if (message.isValid()) {
                UralteZauber.proxy
                    .handleFrozenEntityState(message.entityId(), message.snapshot(), message.partSnapshots());
            }
            return null;
        }
    }
}
