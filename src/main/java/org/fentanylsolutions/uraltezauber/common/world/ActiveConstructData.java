package org.fentanylsolutions.uraltezauber.common.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Save-wide leases for owned constructs which are limited to one active
 * instance. The lease does not load either the old or new construct's chunk.
 */
public final class ActiveConstructData extends WorldSavedData {

    public static final String NAME = UralteZauber.MODID + "_active_constructs";
    static final int DATA_VERSION = 1;

    private static final String VERSION_KEY = "version";
    private static final String ENTRIES_KEY = "entries";
    private static final String TYPE_KEY = "type";
    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String ENTITY_MOST_KEY = "entityMost";
    private static final String ENTITY_LEAST_KEY = "entityLeast";
    private static final int MAX_ENTRIES = 65536;

    private final Map<ConstructType, Map<UUID, UUID>> active = new EnumMap<>(ConstructType.class);

    public ActiveConstructData() {
        this(NAME);
    }

    public ActiveConstructData(String name) {
        super(name);
        for (ConstructType type : ConstructType.values()) {
            active.put(type, new LinkedHashMap<>());
        }
    }

    public static ActiveConstructData get(World world) {
        Objects.requireNonNull(world, "world");
        if (world.isRemote) {
            throw new IllegalArgumentException("Active construct data is server-side only");
        }
        World storageWorld = canonicalStorageWorld(world);
        ActiveConstructData data = (ActiveConstructData) storageWorld.loadItemData(ActiveConstructData.class, NAME);
        if (data == null) {
            data = new ActiveConstructData();
            storageWorld.setItemData(NAME, data);
        }
        return data;
    }

    public UUID getActive(ConstructType type, UUID ownerId) {
        return entries(type).get(Objects.requireNonNull(ownerId, "ownerId"));
    }

    public UUID activate(ConstructType type, UUID ownerId, UUID entityId) {
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(entityId, "entityId");
        UUID previous = entries(type).put(ownerId, entityId);
        if (!entityId.equals(previous)) {
            markDirty();
        }
        return previous;
    }

    /**
     * Lets pre-registry constructs claim an empty lease while rejecting any
     * construct superseded by a newer cast.
     */
    public boolean claimOrValidate(ConstructType type, UUID ownerId, UUID entityId) {
        UUID current = getActive(type, ownerId);
        if (current == null) {
            activate(type, ownerId, entityId);
            return true;
        }
        return current.equals(entityId);
    }

    public boolean clearIfActive(ConstructType type, UUID ownerId, UUID entityId) {
        Map<UUID, UUID> entries = entries(type);
        if (!entityId.equals(entries.get(ownerId))) {
            return false;
        }
        entries.remove(ownerId);
        markDirty();
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        for (Map<UUID, UUID> entries : active.values()) {
            entries.clear();
        }
        if (compound == null || compound.getInteger(VERSION_KEY) != DATA_VERSION) {
            return;
        }
        NBTTagList serialized = compound.getTagList(ENTRIES_KEY, NBT.TAG_COMPOUND);
        int count = Math.min(serialized.tagCount(), MAX_ENTRIES);
        for (int index = 0; index < count; index++) {
            NBTTagCompound entry = serialized.getCompoundTagAt(index);
            ConstructType type = ConstructType.fromSerializedId(entry.getByte(TYPE_KEY));
            if (type == null) {
                continue;
            }
            UUID ownerId = readUuid(entry, OWNER_MOST_KEY, OWNER_LEAST_KEY);
            UUID entityId = readUuid(entry, ENTITY_MOST_KEY, ENTITY_LEAST_KEY);
            if (ownerId != null && entityId != null) {
                entries(type).put(ownerId, entityId);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        compound.setInteger(VERSION_KEY, DATA_VERSION);
        NBTTagList serialized = new NBTTagList();
        for (ConstructType type : ConstructType.values()) {
            List<Map.Entry<UUID, UUID>> sorted = new ArrayList<>(entries(type).entrySet());
            sorted.sort(
                Comparator.comparing(
                    entry -> entry.getKey()
                        .toString()));
            for (Map.Entry<UUID, UUID> entry : sorted) {
                if (serialized.tagCount() >= MAX_ENTRIES) {
                    break;
                }
                NBTTagCompound tag = new NBTTagCompound();
                tag.setByte(TYPE_KEY, type.serializedId);
                writeUuid(tag, OWNER_MOST_KEY, OWNER_LEAST_KEY, entry.getKey());
                writeUuid(tag, ENTITY_MOST_KEY, ENTITY_LEAST_KEY, entry.getValue());
                serialized.appendTag(tag);
            }
        }
        compound.setTag(ENTRIES_KEY, serialized);
    }

    private Map<UUID, UUID> entries(ConstructType type) {
        return active.get(Objects.requireNonNull(type, "type"));
    }

    private static UUID readUuid(NBTTagCompound compound, String mostKey, String leastKey) {
        if (!compound.hasKey(mostKey) || !compound.hasKey(leastKey)) {
            return null;
        }
        UUID value = new UUID(compound.getLong(mostKey), compound.getLong(leastKey));
        return value.getMostSignificantBits() == 0 && value.getLeastSignificantBits() == 0 ? null : value;
    }

    private static void writeUuid(NBTTagCompound compound, String mostKey, String leastKey, UUID value) {
        compound.setLong(mostKey, value.getMostSignificantBits());
        compound.setLong(leastKey, value.getLeastSignificantBits());
    }

    private static World canonicalStorageWorld(World world) {
        World overworld = DimensionManager.getWorld(0);
        return overworld == null ? world : overworld;
    }

    public enum ConstructType {

        POCKET_FURNACE(0),
        POCKET_WORKBENCH(1);

        private final byte serializedId;

        ConstructType(int serializedId) {
            this.serializedId = (byte) serializedId;
        }

        private static ConstructType fromSerializedId(byte serializedId) {
            for (ConstructType type : values()) {
                if (type.serializedId == serializedId) {
                    return type;
                }
            }
            return null;
        }
    }
}
