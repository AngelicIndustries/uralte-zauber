package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifierKey;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/**
 * Persisted state for one finite, position-based continuous cast.
 */
public final class ContinuousSpellSession {

    static final int MAX_PERSISTED_MODIFIERS = 64;
    static final int MAX_RESOURCE_ID_LENGTH = 128;

    private final UUID id;
    private final UUID ownerId;
    private final ResourceLocation spellId;
    private final SpellCastSource source;
    private final double x;
    private final double y;
    private final double z;
    private final double directionX;
    private final double directionY;
    private final double directionZ;
    private final ForgeDirection cardinalDirection;
    private final Integer dispenserX;
    private final Integer dispenserY;
    private final Integer dispenserZ;
    private final SpellModifiers modifiers;
    private int durationTicks;
    private int castingTick;

    ContinuousSpellSession(UUID id, UUID ownerId, ResourceLocation spellId, SpellCastSource source, double x, double y,
        double z, double directionX, double directionY, double directionZ, ForgeDirection cardinalDirection,
        int durationTicks, int castingTick, SpellModifiers modifiers) {
        this(
            id,
            ownerId,
            spellId,
            source,
            x,
            y,
            z,
            directionX,
            directionY,
            directionZ,
            cardinalDirection,
            durationTicks,
            castingTick,
            modifiers,
            null,
            null,
            null);
    }

    private ContinuousSpellSession(UUID id, UUID ownerId, ResourceLocation spellId, SpellCastSource source, double x,
        double y, double z, double directionX, double directionY, double directionZ, ForgeDirection cardinalDirection,
        int durationTicks, int castingTick, SpellModifiers modifiers, Integer dispenserX, Integer dispenserY,
        Integer dispenserZ) {
        this.id = Objects.requireNonNull(id, "id");
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
        this.spellId = requireResourceId(spellId, "spellId");
        this.source = requirePersistentSource(source);
        this.x = requireFinite(x, "x");
        this.y = requireFinite(y, "y");
        this.z = requireFinite(z, "z");
        double length = Math.sqrt(
            requireFinite(directionX, "directionX") * directionX + requireFinite(directionY, "directionY") * directionY
                + requireFinite(directionZ, "directionZ") * directionZ);
        if (!Double.isFinite(length) || length <= 0) {
            throw new IllegalArgumentException("Continuous spell direction must have a finite, non-zero length");
        }
        this.directionX = directionX / length;
        this.directionY = directionY / length;
        this.directionZ = directionZ / length;
        if (cardinalDirection == ForgeDirection.UNKNOWN) {
            throw new IllegalArgumentException("Continuous spell cardinal direction cannot be UNKNOWN");
        }
        this.cardinalDirection = cardinalDirection;
        if (durationTicks <= 0 || durationTicks > ContinuousSpellSessions.MAX_DURATION_TICKS) {
            throw new IllegalArgumentException("Continuous spell duration is outside the supported range");
        }
        if (castingTick < 0 || castingTick >= durationTicks) {
            throw new IllegalArgumentException("Continuous spell casting tick is outside the active duration");
        }
        this.durationTicks = durationTicks;
        this.castingTick = castingTick;
        this.modifiers = requireModifiers(modifiers);
        boolean hasDispenser = dispenserX != null || dispenserY != null || dispenserZ != null;
        if (hasDispenser && (dispenserX == null || dispenserY == null || dispenserZ == null)) {
            throw new IllegalArgumentException("Continuous spell dispenser coordinates must be complete");
        }
        if (hasDispenser && source != SpellCastSource.DISPENSER) {
            throw new IllegalArgumentException("Only dispenser sessions may have a dispenser anchor");
        }
        if (dispenserY != null && (dispenserY < 0 || dispenserY >= 256)) {
            throw new IllegalArgumentException("Continuous spell dispenser Y is outside the world");
        }
        this.dispenserX = dispenserX;
        this.dispenserY = dispenserY;
        this.dispenserZ = dispenserZ;
    }

    static ContinuousSpellSession create(SpellCastOrigin origin, ResourceLocation spellId, SpellCastSource source,
        int durationTicks, SpellModifiers modifiers) {
        Objects.requireNonNull(origin, "origin");
        if (origin.hasCaster()) {
            throw new IllegalArgumentException("Persistent continuous spell sessions require a positional origin");
        }
        return new ContinuousSpellSession(
            UUID.randomUUID(),
            origin.getOwner()
                .getId(),
            spellId,
            source,
            origin.getX(),
            origin.getY(),
            origin.getZ(),
            origin.getDirectionX(),
            origin.getDirectionY(),
            origin.getDirectionZ(),
            origin.getCardinalDirection(),
            durationTicks,
            0,
            modifiers);
    }

    static ContinuousSpellSession createDispenser(SpellCastOrigin origin, ResourceLocation spellId, int durationTicks,
        SpellModifiers modifiers, int dispenserX, int dispenserY, int dispenserZ) {
        Objects.requireNonNull(origin, "origin");
        if (origin.hasCaster() || origin.getCardinalDirection() == null) {
            throw new IllegalArgumentException("Dispenser sessions require a cardinal positional origin");
        }
        return new ContinuousSpellSession(
            UUID.randomUUID(),
            origin.getOwner()
                .getId(),
            spellId,
            SpellCastSource.DISPENSER,
            origin.getX(),
            origin.getY(),
            origin.getZ(),
            origin.getDirectionX(),
            origin.getDirectionY(),
            origin.getDirectionZ(),
            origin.getCardinalDirection(),
            durationTicks,
            0,
            modifiers,
            dispenserX,
            dispenserY,
            dispenserZ);
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public ResourceLocation getSpellId() {
        return spellId;
    }

    public SpellCastSource getSource() {
        return source;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getDirectionX() {
        return directionX;
    }

    public double getDirectionY() {
        return directionY;
    }

    public double getDirectionZ() {
        return directionZ;
    }

    public ForgeDirection getCardinalDirection() {
        return cardinalDirection;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public int getCastingTick() {
        return castingTick;
    }

    public int getRemainingTicks() {
        return durationTicks - castingTick;
    }

    public boolean hasDispenserAnchor() {
        return dispenserX != null;
    }

    public int getDispenserX() {
        return requireDispenserCoordinate(dispenserX);
    }

    public int getDispenserY() {
        return requireDispenserCoordinate(dispenserY);
    }

    public int getDispenserZ() {
        return requireDispenserCoordinate(dispenserZ);
    }

    public SpellModifiers getModifiers() {
        return modifiers;
    }

    SpellCastOrigin origin(World world) {
        OwnerIdentity owner = OwnerIdentity.of(ownerId, world.func_152378_a(ownerId));
        return cardinalDirection == null
            ? SpellCastOrigin.position(world, x, y, z, directionX, directionY, directionZ, owner)
            : SpellCastOrigin.position(world, x, y, z, cardinalDirection, owner);
    }

    ContinuousSpellCastContext context(World world, SpellDefinition definition, SpellModifiers tickModifiers) {
        return new ContinuousSpellCastContext(
            origin(world),
            org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile.resolve(definition, tickModifiers),
            source,
            castingTick);
    }

    void advance() {
        if (castingTick >= durationTicks) {
            throw new IllegalStateException("Cannot advance a completed continuous spell session");
        }
        castingTick++;
    }

    boolean extend(int additionalTicks) {
        if (!canExtend(additionalTicks)) {
            return false;
        }
        durationTicks += additionalTicks;
        return true;
    }

    boolean canExtend(int additionalTicks) {
        return additionalTicks > 0 && durationTicks <= ContinuousSpellSessions.MAX_DURATION_TICKS - additionalTicks;
    }

    NBTTagCompound toNBT() {
        NBTTagCompound tag = new NBTTagCompound();
        writeUuid(tag, "id", id);
        writeUuid(tag, "owner", ownerId);
        tag.setString("spell", spellId.toString());
        tag.setString("source", source.name());
        tag.setDouble("x", x);
        tag.setDouble("y", y);
        tag.setDouble("z", z);
        tag.setDouble("directionX", directionX);
        tag.setDouble("directionY", directionY);
        tag.setDouble("directionZ", directionZ);
        tag.setByte("cardinal", (byte) (cardinalDirection == null ? -1 : cardinalDirection.ordinal()));
        tag.setInteger("duration", durationTicks);
        tag.setInteger("castingTick", castingTick);
        if (hasDispenserAnchor()) {
            NBTTagCompound dispenser = new NBTTagCompound();
            dispenser.setInteger("x", dispenserX);
            dispenser.setInteger("y", dispenserY);
            dispenser.setInteger("z", dispenserZ);
            tag.setTag("dispenser", dispenser);
        }

        NBTTagList modifierTags = new NBTTagList();
        for (Map.Entry<SpellModifierKey, Double> entry : modifiers.asMap()
            .entrySet()) {
            NBTTagCompound modifierTag = new NBTTagCompound();
            modifierTag.setString(
                "id",
                requireResourceId(
                    entry.getKey()
                        .getId(),
                    "modifier id").toString());
            modifierTag.setDouble("value", entry.getValue());
            modifierTags.appendTag(modifierTag);
        }
        tag.setTag("modifiers", modifierTags);
        return tag;
    }

    static ContinuousSpellSession fromNBT(NBTTagCompound tag) {
        Objects.requireNonNull(tag, "tag");
        UUID id = readUuid(tag, "id");
        UUID ownerId = readUuid(tag, "owner");
        ResourceLocation spellId = SpellIds.parse(tag.getString("spell"));
        SpellCastSource source;
        try {
            source = SpellCastSource.valueOf(tag.getString("source"));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown persisted continuous spell source", exception);
        }

        int cardinalIndex = tag.getByte("cardinal");
        ForgeDirection cardinal = cardinalIndex < 0 ? null : ForgeDirection.getOrientation(cardinalIndex);
        if (cardinal == ForgeDirection.UNKNOWN) {
            throw new IllegalArgumentException("Unknown persisted continuous spell cardinal direction");
        }

        NBTTagList modifierTags = tag.getTagList("modifiers", 10);
        if (modifierTags.tagCount() > MAX_PERSISTED_MODIFIERS) {
            throw new IllegalArgumentException("Too many persisted continuous spell modifiers");
        }
        SpellModifiers.Builder modifiers = SpellModifiers.builder();
        for (int index = 0; index < modifierTags.tagCount(); index++) {
            NBTTagCompound modifierTag = modifierTags.getCompoundTagAt(index);
            ResourceLocation modifierId = SpellIds.parse(modifierTag.getString("id"));
            modifiers.multiply(new SpellModifierKey(modifierId), modifierTag.getDouble("value"));
        }

        Integer dispenserX = null;
        Integer dispenserY = null;
        Integer dispenserZ = null;
        if (tag.hasKey("dispenser", 10)) {
            NBTTagCompound dispenser = tag.getCompoundTag("dispenser");
            if (!dispenser.hasKey("x", 99) || !dispenser.hasKey("y", 99) || !dispenser.hasKey("z", 99)) {
                throw new IllegalArgumentException("Incomplete persisted continuous spell dispenser anchor");
            }
            dispenserX = dispenser.getInteger("x");
            dispenserY = dispenser.getInteger("y");
            dispenserZ = dispenser.getInteger("z");
        }

        return new ContinuousSpellSession(
            id,
            ownerId,
            spellId,
            source,
            tag.getDouble("x"),
            tag.getDouble("y"),
            tag.getDouble("z"),
            tag.getDouble("directionX"),
            tag.getDouble("directionY"),
            tag.getDouble("directionZ"),
            cardinal,
            tag.getInteger("duration"),
            tag.getInteger("castingTick"),
            modifiers.build(),
            dispenserX,
            dispenserY,
            dispenserZ);
    }

    private static SpellCastSource requirePersistentSource(SpellCastSource source) {
        Objects.requireNonNull(source, "source");
        if (source == SpellCastSource.WAND || source == SpellCastSource.SCROLL || source == SpellCastSource.NPC) {
            throw new IllegalArgumentException("Held-item and NPC sources cannot be persisted as positional sessions");
        }
        return source;
    }

    private static SpellModifiers requireModifiers(SpellModifiers modifiers) {
        Objects.requireNonNull(modifiers, "modifiers");
        if (modifiers.asMap()
            .size() > MAX_PERSISTED_MODIFIERS) {
            throw new IllegalArgumentException("Too many continuous spell modifiers");
        }
        for (Map.Entry<SpellModifierKey, Double> entry : modifiers.asMap()
            .entrySet()) {
            requireResourceId(
                entry.getKey()
                    .getId(),
                "modifier id");
            requireFiniteNonNegative(entry.getValue(), "modifier value");
        }
        return modifiers;
    }

    private static ResourceLocation requireResourceId(ResourceLocation id, String name) {
        Objects.requireNonNull(id, name);
        if (id.toString()
            .length() > MAX_RESOURCE_ID_LENGTH) {
            throw new IllegalArgumentException(name + " is too long");
        }
        return id;
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }

    private static double requireFiniteNonNegative(double value, String name) {
        requireFinite(value, name);
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }

    private static void writeUuid(NBTTagCompound tag, String key, UUID id) {
        tag.setLong(key + "Most", id.getMostSignificantBits());
        tag.setLong(key + "Least", id.getLeastSignificantBits());
    }

    private static UUID readUuid(NBTTagCompound tag, String key) {
        if (!tag.hasKey(key + "Most", 99) || !tag.hasKey(key + "Least", 99)) {
            throw new IllegalArgumentException("Missing persisted UUID: " + key);
        }
        return new UUID(tag.getLong(key + "Most"), tag.getLong(key + "Least"));
    }

    private static int requireDispenserCoordinate(Integer coordinate) {
        if (coordinate == null) {
            throw new IllegalStateException("Continuous spell session has no dispenser anchor");
        }
        return coordinate;
    }
}
