package industries.angelic.uraltezauber.common.statue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityMultiPart;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import com.github.bsideup.jabel.Desugar;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.compat.twilightforest.TwilightForestHydraCompatibility;

/** Resolves multipart hitboxes to their living owner and keeps every frozen part in the captured pose. */
public final class MultipartEntitySupport {

    private static final String PART_STATE_TAG = "uraltezauber:ice_statue_part";
    private static final String OWNER_UUID_TAG = "owner";
    private static final String X_TAG = "x";
    private static final String Y_TAG = "y";
    private static final String Z_TAG = "z";
    private static final String YAW_TAG = "yaw";
    private static final String PITCH_TAG = "pitch";
    private static final String HEAD_YAW_TAG = "headYaw";
    private static final String BODY_YAW_TAG = "bodyYaw";
    private static final String ANIMATION_TICKS_TAG = "animationTicks";
    private static final String[] BOX_TAGS = { "boxMinX", "boxMinY", "boxMinZ", "boxMaxX", "boxMaxY", "boxMaxZ" };
    private static final String[] KNOWN_OWNER_FIELDS = { "hydraObj", "naga" };
    private static final String TWILIGHT_FOREST_HYDRA = "twilightforest.entity.boss.EntityTFHydra";
    // The Hydra compatibility class links against Twilight Forest, so it is only touched where its classes are
    private static final boolean TWILIGHT_FOREST_PRESENT = MultipartEntitySupport.class.getClassLoader()
        .getResource(TWILIGHT_FOREST_HYDRA.replace('.', '/') + ".class") != null;
    private static final Map<Class<?>, Optional<Field>> OWNER_FIELDS = new ConcurrentHashMap<>();
    private static final Set<Class<?>> WARNED_FIELDS = Collections.newSetFromMap(new ConcurrentHashMap<>());
    /** Parts locked into a statue on either side, for collision searches that would miss them. */
    private static final Set<Entity> CAPTURED_PARTS = Collections
        .synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<EntityLivingBase, List<PartSnapshot>> CLIENT_PENDING_SNAPSHOTS = Collections
        .synchronizedMap(new WeakHashMap<>());

    public static EntityLivingBase resolveLivingOwner(Entity target) {
        if (target == null) {
            return null;
        }
        Entity current = target;
        Set<Entity> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        while (visited.add(current)) {
            Entity owner = directOwner(current);
            if (owner == null && !(current instanceof EntityLivingBase)) {
                owner = findMultipartOwner(current);
            }
            if (owner == null || owner == current) {
                break;
            }
            current = owner;
        }
        return current instanceof EntityLivingBase living ? living : null;
    }

    public static boolean belongsToFrozenOwner(Entity entity) {
        EntityLivingBase owner = resolveLivingOwner(entity);
        return owner != null && owner != entity && FrozenEntityState.isFrozen(owner);
    }

    public static boolean isCapturedFrozenPart(Entity entity) {
        return entity != null && entity.getEntityData()
            .hasKey(PART_STATE_TAG) && belongsToFrozenOwner(entity);
    }

    public static void captureAndLockParts(EntityLivingBase owner) {
        if (owner == null || owner.worldObj == null) {
            return;
        }
        if (owner.worldObj.isRemote && CLIENT_PENDING_SNAPSHOTS.containsKey(owner)) {
            applyPendingClientSnapshots(owner);
            lockCapturedParts(owner);
            return;
        }
        for (Entity part : ownedParts(owner)) {
            NBTTagCompound state = part.getEntityData()
                .getCompoundTag(PART_STATE_TAG);
            if (!part.getEntityData()
                .hasKey(PART_STATE_TAG)) {
                state = capturePart(owner, part);
                part.getEntityData()
                    .setTag(PART_STATE_TAG, state);
                logCapturedPart(owner, part, state);
            }
            lockPart(part, state);
        }
    }

    public static List<PartSnapshot> snapshotParts(EntityLivingBase owner) {
        if (owner == null || owner.worldObj == null || !FrozenEntityState.isFrozen(owner)) {
            return Collections.emptyList();
        }
        List<PartSnapshot> snapshots = new ArrayList<>();
        List<Entity> parts = ownedParts(owner);
        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {
            Entity part = parts.get(partIndex);
            if (!part.getEntityData()
                .hasKey(PART_STATE_TAG)) {
                continue;
            }
            NBTTagCompound state = part.getEntityData()
                .getCompoundTag(PART_STATE_TAG);
            snapshots.add(
                new PartSnapshot(
                    part.getEntityId(),
                    partIndex,
                    state.getDouble(X_TAG),
                    state.getDouble(Y_TAG),
                    state.getDouble(Z_TAG),
                    state.getFloat(YAW_TAG),
                    state.getFloat(PITCH_TAG),
                    state.getFloat(HEAD_YAW_TAG),
                    state.getFloat(BODY_YAW_TAG),
                    state.getInteger(ANIMATION_TICKS_TAG),
                    PartBox.readFrom(state)));
        }
        return snapshots;
    }

    /** Captures the pose currently visible on this side without changing or rebuilding any multipart geometry. */
    public static List<PartSnapshot> snapshotCurrentParts(EntityLivingBase owner) {
        if (owner == null || owner.worldObj == null) {
            return Collections.emptyList();
        }
        List<Entity> parts = ownedParts(owner);
        List<PartSnapshot> snapshots = new ArrayList<>(parts.size());
        for (int partIndex = 0; partIndex < parts.size(); partIndex++) {
            Entity part = parts.get(partIndex);
            NBTTagCompound state = capturePart(owner, part);
            snapshots.add(
                new PartSnapshot(
                    part.getEntityId(),
                    partIndex,
                    state.getDouble(X_TAG),
                    state.getDouble(Y_TAG),
                    state.getDouble(Z_TAG),
                    state.getFloat(YAW_TAG),
                    state.getFloat(PITCH_TAG),
                    state.getFloat(HEAD_YAW_TAG),
                    state.getFloat(BODY_YAW_TAG),
                    state.getInteger(ANIMATION_TICKS_TAG),
                    PartBox.readFrom(state)));
        }
        return snapshots;
    }

    public static boolean preservesClientVisualPose(EntityLivingBase owner) {
        return TWILIGHT_FOREST_PRESENT && TwilightForestHydraCompatibility.isHydra(owner);
    }

    public static void applyClientSnapshots(EntityLivingBase owner, List<PartSnapshot> snapshots) {
        if (owner == null || owner.worldObj == null || !owner.worldObj.isRemote) {
            return;
        }
        for (Entity part : ownedParts(owner)) {
            release(part);
        }
        if (snapshots == null || snapshots.isEmpty()) {
            CLIENT_PENDING_SNAPSHOTS.remove(owner);
            return;
        }
        CLIENT_PENDING_SNAPSHOTS.put(owner, new ArrayList<>(snapshots));
        applyPendingClientSnapshots(owner);
    }

    public static void lockCapturedPart(Entity part) {
        if (part == null || !part.getEntityData()
            .hasKey(PART_STATE_TAG)) {
            return;
        }
        lockPart(
            part,
            part.getEntityData()
                .getCompoundTag(PART_STATE_TAG));
    }

    private static void logCapturedPart(EntityLivingBase owner, Entity part, NBTTagCompound state) {
        if (TWILIGHT_FOREST_HYDRA.equals(
            owner.getClass()
                .getName())) {
            TwilightForestHydraCompatibility.logCapturedPart(owner, part, state);
        }
    }

    /** Reasserts every owner and multipart pose after all entity updates and collision impulses for this tick. */
    public static void lockFrozenEntities(World world) {
        if (world == null) {
            return;
        }
        List<?> entities = new ArrayList<>(world.loadedEntityList);
        List<Runnable> carries = new ArrayList<>();
        for (Object candidate : entities) {
            if (candidate instanceof EntityLivingBase owner) {
                NBTTagCompound state = FrozenEntityState.validState(owner);
                if (state != null) {
                    StatueBuoyancy.tick(owner, state, carries);
                    // A damaging landing may have released/killed the original mob during the physics step.
                    state = FrozenEntityState.validState(owner);
                    if (state != null) FrozenEntityState.lock(owner, state);
                }
            }
        }
        for (Object candidate : entities) {
            if (!(candidate instanceof Entity part) || !part.getEntityData()
                .hasKey(PART_STATE_TAG)) {
                continue;
            }
            EntityLivingBase owner = resolveLivingOwner(part);
            if (owner == null || !FrozenEntityState.isFrozen(owner)) {
                release(part);
            } else {
                lockPart(
                    part,
                    part.getEntityData()
                        .getCompoundTag(PART_STATE_TAG));
            }
        }
        // Last, onto the boxes as locked: placing a statue again may round its top a hair above feet set on it before
        for (Runnable carry : carries) carry.run();
    }

    /**
     * Captures a statue's parts again as its own update has just shaped them, and shows them so: parts are not saved,
     * and one loaded again is built before anything places its parts.
     */
    public static void recaptureParts(EntityLivingBase owner) {
        NBTTagCompound state = FrozenEntityState.validState(owner);
        List<Entity> parts = ownedParts(owner);
        if (state == null || parts.isEmpty()) return;
        for (Entity part : parts) release(part);
        FrozenEntityState.lock(owner, state);
        industries.angelic.uraltezauber.common.network.UralteZauberNetwork.syncFrozenEntity(owner);
    }

    public static void thawParts(EntityLivingBase owner) {
        if (owner == null || owner.worldObj == null) {
            return;
        }
        CLIENT_PENDING_SNAPSHOTS.remove(owner);
        String ownerId = owner.getUniqueID()
            .toString();
        for (Entity part : ownedParts(owner)) {
            release(part);
        }
        for (Object candidate : new ArrayList<>(owner.worldObj.loadedEntityList)) {
            if (candidate instanceof Entity part && part.getEntityData()
                .hasKey(PART_STATE_TAG)) {
                NBTTagCompound state = part.getEntityData()
                    .getCompoundTag(PART_STATE_TAG);
                if (ownerId.equals(state.getString(OWNER_UUID_TAG))) {
                    release(part);
                }
            }
        }
    }

    static void translateCapturedParts(EntityLivingBase owner, double dy) {
        for (Entity part : ownedParts(owner)) {
            if (!part.getEntityData()
                .hasKey(PART_STATE_TAG)) continue;
            NBTTagCompound state = part.getEntityData()
                .getCompoundTag(PART_STATE_TAG);
            state.setDouble(Y_TAG, state.getDouble(Y_TAG) + dy);
            lockPart(part, state);
        }
    }

    private static void applyPendingClientSnapshots(EntityLivingBase owner) {
        List<PartSnapshot> pending = CLIENT_PENDING_SNAPSHOTS.get(owner);
        if (pending == null) {
            return;
        }
        List<Entity> knownParts = ownedParts(owner);
        Iterator<PartSnapshot> iterator = pending.iterator();
        while (iterator.hasNext()) {
            PartSnapshot snapshot = iterator.next();
            Entity part = owner.worldObj.getEntityByID(snapshot.entityId());
            if (part == null || part == owner || directOwner(part) != owner) {
                // Parts that aren't in the world keep their server ids only if the client's spawn shifted them along,
                // which mods' spawn data need not do: a whole fish's parts took the pose of the part before them
                part = findDeclaredPart(owner, knownParts, snapshot.partIndex());
            }
            if (part == null || part == owner) {
                part = findPartById(knownParts, snapshot.entityId());
            }
            if (part == null || part == owner) {
                part = findPartByIndex(knownParts, snapshot.partIndex());
            }
            if (part == null || part == owner) {
                continue;
            }
            NBTTagCompound state = snapshot.toState(owner);
            part.getEntityData()
                .setTag(PART_STATE_TAG, state);
            lockPart(part, state);
            iterator.remove();
        }
        if (pending.isEmpty()) {
            CLIENT_PENDING_SNAPSHOTS.remove(owner);
        }
    }

    /** The part at {@code partIndex} when the owner itself lists it among its parts, whose order both sides share. */
    private static Entity findDeclaredPart(EntityLivingBase owner, List<Entity> parts, int partIndex) {
        if (!(owner instanceof IEntityMultiPart) || partIndex < 0 || partIndex >= parts.size()) return null;
        Entity[] declared = owner.getParts();
        if (declared == null) return null;
        Entity part = parts.get(partIndex);
        for (Entity candidate : declared) {
            if (candidate == part) return part;
        }
        return null;
    }

    private static Entity findPartById(List<Entity> parts, int entityId) {
        for (Entity part : parts) {
            if (part.getEntityId() == entityId) {
                return part;
            }
        }
        return null;
    }

    private static Entity findPartByIndex(List<Entity> parts, int partIndex) {
        return partIndex >= 0 && partIndex < parts.size() ? parts.get(partIndex) : null;
    }

    private static void lockCapturedParts(EntityLivingBase owner) {
        for (Entity part : ownedParts(owner)) {
            lockCapturedPart(part);
        }
    }

    public static List<Entity> ownedParts(EntityLivingBase owner) {
        if (owner == null || owner.worldObj == null) {
            return Collections.emptyList();
        }
        List<Entity> parts = new ArrayList<>();
        Set<Entity> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        if (owner instanceof IEntityMultiPart) {
            Entity[] declaredParts = owner.getParts();
            if (declaredParts != null) {
                for (Entity part : declaredParts) {
                    addOwnedPart(parts, seen, part);
                }
            }
        }
        if (TWILIGHT_FOREST_PRESENT) {
            for (Entity part : TwilightForestHydraCompatibility.derivedParts(owner)) {
                addOwnedPart(parts, seen, part);
            }
        }
        for (Object candidate : new ArrayList<>(owner.worldObj.loadedEntityList)) {
            if (candidate instanceof Entity part && part != owner && directOwner(part) == owner) {
                addOwnedPart(parts, seen, part);
            }
        }
        return parts;
    }

    private static void addOwnedPart(List<Entity> parts, Set<Entity> seen, Entity part) {
        if (part != null && !part.isDead && seen.add(part)) {
            parts.add(part);
        }
    }

    public static Entity randomEffectAnchor(EntityLivingBase owner) {
        List<Entity> parts = ownedParts(owner);
        if (parts.isEmpty() || owner.worldObj == null
            || owner.worldObj.rand.nextInt(parts.size() + 1) == parts.size()) {
            return owner;
        }
        return parts.get(owner.worldObj.rand.nextInt(parts.size()));
    }

    private static Entity directOwner(Entity part) {
        if (part instanceof EntityDragonPart dragonPart && dragonPart.entityDragonObj instanceof Entity owner) {
            return owner;
        }
        Optional<Field> ownerField = OWNER_FIELDS
            .computeIfAbsent(part.getClass(), MultipartEntitySupport::findOwnerField);
        if (!ownerField.isPresent()) {
            return null;
        }
        try {
            Object owner = ownerField.get()
                .get(part);
            return owner instanceof Entity entity ? entity : null;
        } catch (IllegalAccessException exception) {
            if (WARNED_FIELDS.add(part.getClass())) {
                UralteZauber.LOG.warn(
                    "Unable to resolve multipart owner for {}",
                    part.getClass()
                        .getName(),
                    exception);
            }
            return null;
        }
    }

    private static Optional<Field> findOwnerField(Class<?> partType) {
        for (Class<?> type = partType; type != null
            && Entity.class.isAssignableFrom(type); type = type.getSuperclass()) {
            for (String fieldName : KNOWN_OWNER_FIELDS) {
                try {
                    Field field = type.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    return Optional.of(field);
                } catch (NoSuchFieldException ignored) {}
            }
        }
        return Optional.empty();
    }

    private static Entity findMultipartOwner(Entity part) {
        if (part.worldObj == null) {
            return null;
        }
        for (Object candidate : part.worldObj.loadedEntityList) {
            if (!(candidate instanceof Entity owner) || !(owner instanceof IEntityMultiPart)) {
                continue;
            }
            Entity[] parts = owner.getParts();
            if (parts == null) {
                continue;
            }
            for (Entity ownedPart : parts) {
                if (ownedPart == part) {
                    return owner;
                }
            }
        }
        return null;
    }

    private static NBTTagCompound capturePart(EntityLivingBase owner, Entity part) {
        NBTTagCompound state = new NBTTagCompound();
        state.setString(
            OWNER_UUID_TAG,
            owner.getUniqueID()
                .toString());
        state.setDouble(X_TAG, part.posX);
        state.setDouble(Y_TAG, part.posY);
        state.setDouble(Z_TAG, part.posZ);
        state.setFloat(YAW_TAG, part.rotationYaw);
        state.setFloat(PITCH_TAG, part.rotationPitch);
        state.setInteger(ANIMATION_TICKS_TAG, part.ticksExisted);
        PartBox.around(part)
            .writeTo(state);
        if (part instanceof EntityLivingBase living) {
            // Twilight Forest updates HydraPart#rotationYawHead before its head
            // container places and rotates the neck for the current tick. Freezing
            // that stale value permanently twists fast-moving neck poses away from
            // their captured positions, so use the authoritative part angle.
            state.setFloat(HEAD_YAW_TAG, isHydraStylePart(part) ? part.rotationYaw : living.rotationYawHead);
            state.setFloat(BODY_YAW_TAG, living.renderYawOffset);
        }
        return state;
    }

    static boolean isHydraStylePart(Entity part) {
        Optional<Field> ownerField = OWNER_FIELDS
            .computeIfAbsent(part.getClass(), MultipartEntitySupport::findOwnerField);
        return ownerField.isPresent() && "hydraObj".equals(
            ownerField.get()
                .getName());
    }

    /**
     * Adds to {@code boxes} the box of each frozen statue part that touches {@code box} but that the world's search
     * left
     * out: it finds a part only through its owner's box. A statue's own parts never obstruct it.
     */
    public static void addMissedPartBoxes(World world, Entity mover, AxisAlignedBB box, List<AxisAlignedBB> boxes) {
        if (CAPTURED_PARTS.isEmpty() || boxes == null) return;
        Entity[] parts;
        synchronized (CAPTURED_PARTS) {
            parts = CAPTURED_PARTS.toArray(new Entity[0]);
        }
        for (Entity part : parts) {
            if (part.worldObj != world || part == mover || !part.boundingBox.intersectsWith(box)) continue;
            EntityLivingBase owner = resolveLivingOwner(part);
            if (part.isDead || owner == null || owner.isDead || !isCapturedFrozenPart(part)) {
                CAPTURED_PARTS.remove(part);
                continue;
            }
            if (owner == mover || mover != null && mover.getEntityData()
                .hasKey(PART_STATE_TAG)) continue;
            if (containsSame(boxes, part.boundingBox)) continue;
            boxes.add(part.boundingBox);
        }
    }

    private static boolean containsSame(List<AxisAlignedBB> boxes, AxisAlignedBB box) {
        for (AxisAlignedBB candidate : boxes) {
            if (candidate == box) return true;
        }
        return false;
    }

    /** Frees a part from its statue's pose and from collision searches. */
    private static void release(Entity part) {
        part.getEntityData()
            .removeTag(PART_STATE_TAG);
        CAPTURED_PARTS.remove(part);
    }

    private static void lockPart(Entity part, NBTTagCompound state) {
        CAPTURED_PARTS.add(part);
        double x = state.getDouble(X_TAG);
        double y = state.getDouble(Y_TAG);
        double z = state.getDouble(Z_TAG);
        PartBox box = PartBox.readFrom(state);
        if (box != null) {
            // The box the server froze, which a client can't rebuild: mobs shape their parts from their own animation,
            // and rebuilt from width and height alone a long, narrow part became a wide square
            part.posX = x;
            part.posY = y;
            part.posZ = z;
            box.placeAt(part.boundingBox, x, y, z);
        } else {
            part.setPosition(x, y, z);
        }
        part.prevPosX = part.lastTickPosX = x;
        part.prevPosY = part.lastTickPosY = y;
        part.prevPosZ = part.lastTickPosZ = z;
        part.motionX = part.motionY = part.motionZ = 0;
        part.rotationYaw = part.prevRotationYaw = state.getFloat(YAW_TAG);
        part.rotationPitch = part.prevRotationPitch = state.getFloat(PITCH_TAG);
        part.ticksExisted = state.getInteger(ANIMATION_TICKS_TAG);
        if (part instanceof EntityLivingBase living) {
            living.rotationYawHead = living.prevRotationYawHead = state.getFloat(HEAD_YAW_TAG);
            living.renderYawOffset = living.prevRenderYawOffset = state.getFloat(BODY_YAW_TAG);
        }
        part.velocityChanged = true;
    }

    /** A part's bounding box, relative to its position. */
    @Desugar
    public record PartBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {

        /** The farthest a part's box may reach from its position. */
        public static final double MAX_REACH = 64;

        static PartBox around(Entity part) {
            AxisAlignedBB box = part.boundingBox;
            return new PartBox(
                box.minX - part.posX,
                box.minY - part.posY,
                box.minZ - part.posZ,
                box.maxX - part.posX,
                box.maxY - part.posY,
                box.maxZ - part.posZ);
        }

        static PartBox readFrom(NBTTagCompound state) {
            if (!state.hasKey(BOX_TAGS[0])) return null;
            return new PartBox(
                state.getDouble(BOX_TAGS[0]),
                state.getDouble(BOX_TAGS[1]),
                state.getDouble(BOX_TAGS[2]),
                state.getDouble(BOX_TAGS[3]),
                state.getDouble(BOX_TAGS[4]),
                state.getDouble(BOX_TAGS[5]));
        }

        void writeTo(NBTTagCompound state) {
            double[] values = { minX, minY, minZ, maxX, maxY, maxZ };
            for (int i = 0; i < BOX_TAGS.length; i++) state.setDouble(BOX_TAGS[i], values[i]);
        }

        void placeAt(AxisAlignedBB box, double x, double y, double z) {
            box.setBounds(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ);
        }

        public boolean isValid() {
            double[] values = { minX, minY, minZ, maxX, maxY, maxZ };
            for (double value : values) {
                if (!Double.isFinite(value) || Math.abs(value) > MAX_REACH) return false;
            }
            return minX <= maxX && minY <= maxY && minZ <= maxZ;
        }
    }

    @Desugar
    public record PartSnapshot(int entityId, int partIndex, double x, double y, double z, float yaw, float pitch,
        float headYaw, float bodyYaw, int animationTicks, PartBox box) {

        private NBTTagCompound toState(EntityLivingBase owner) {
            NBTTagCompound state = new NBTTagCompound();
            state.setString(
                OWNER_UUID_TAG,
                owner.getUniqueID()
                    .toString());
            state.setDouble(X_TAG, x);
            state.setDouble(Y_TAG, y);
            state.setDouble(Z_TAG, z);
            state.setFloat(YAW_TAG, yaw);
            state.setFloat(PITCH_TAG, pitch);
            state.setFloat(HEAD_YAW_TAG, headYaw);
            state.setFloat(BODY_YAW_TAG, bodyYaw);
            state.setInteger(ANIMATION_TICKS_TAG, animationTicks);
            box.writeTo(state);
            return state;
        }
    }

    private MultipartEntitySupport() {}
}
