package industries.angelic.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import industries.angelic.uraltezauber.api.ownership.ISpellOwned;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import io.netty.buffer.ByteBuf;

/**
 * Shared server-authoritative state for Wizardry's thrown bomb projectiles.
 */
public abstract class EntityBomb extends EntityThrowable
    implements ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String BLAST_MULTIPLIER_KEY = "blastMultiplier";
    private static final double LAUNCH_Y_OFFSET = ProjectileFlight.LAUNCH_Y_OFFSET;
    private static final double DISPENSER_LAUNCH_HEIGHT = ProjectileFlight.DISPENSER_LAUNCH_HEIGHT;

    private UUID ownerId;
    private Entity ownerEntity;
    private final SeekingRingGuidance ringGuidance = new SeekingRingGuidance(this);

    @Override
    public void onUpdate() {
        ringGuidance.tick(getSpellOwnerEntity());
        super.onUpdate();
    }

    @Override
    protected float getGravityVelocity() {
        return (float) ProjectileFlight.THROWN.gravity;
    }

    private float blastMultiplier = 1;

    protected EntityBomb(World world) {
        super(world);
        ownerId = getUniqueID();
    }

    protected EntityBomb(World world, EntityLivingBase caster, double range, float blastMultiplier) {
        super(world, caster);
        ownerId = caster.getUniqueID();
        ownerEntity = caster;
        this.blastMultiplier = requireNonNegativeFinite(blastMultiplier, BLAST_MULTIPLIER_KEY);
        setPosition(caster.posX, caster.posY + caster.getEyeHeight() - LAUNCH_Y_OFFSET, caster.posZ);
        Vec3 look = caster.getLookVec();
        setThrowableHeading(look.xCoord, look.yCoord, look.zCoord, calculateLaunchVelocity(range, caster), 1);
    }

    protected EntityBomb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction, double range,
        float blastMultiplier) {
        this(world, owner, x, y, z, blastMultiplier);
        setThrowableHeading(
            direction.xCoord,
            direction.yCoord,
            direction.zCoord,
            calculateLaunchVelocity(range, DISPENSER_LAUNCH_HEIGHT),
            1);
    }

    protected EntityBomb(World world, OwnerIdentity owner, double x, double y, double z, float blastMultiplier) {
        super(world);
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        this.blastMultiplier = requireNonNegativeFinite(blastMultiplier, BLAST_MULTIPLIER_KEY);
        setPosition(x, y, z);
    }

    static float calculateLaunchVelocity(double range, EntityLivingBase caster) {
        if (range <= 0 || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be a positive finite number");
        }
        double launchHeight = caster.getEyeHeight() - LAUNCH_Y_OFFSET;
        return ProjectileFlight.THROWN.launchSpeed(range, launchHeight);
    }

    static float calculateLaunchVelocity(double range, double launchHeight) {
        if (range <= 0 || !Double.isFinite(range) || launchHeight <= 0 || !Double.isFinite(launchHeight)) {
            throw new IllegalArgumentException("range and launchHeight must be positive finite numbers");
        }
        return ProjectileFlight.THROWN.launchSpeed(range, launchHeight);
    }

    @Override
    public UUID getSpellOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        if (worldObj == null) {
            return null;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        if (player != null) {
            ownerEntity = player;
            return player;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof Entity entity && ownerId.equals(entity.getUniqueID())) {
                ownerEntity = entity;
                return entity;
            }
        }
        return null;
    }

    @Override
    public EntityLivingBase getThrower() {
        Entity owner = getSpellOwnerEntity();
        return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : super.getThrower();
    }

    @Override
    public void setThrower(Entity entity) {
        if (entity != null) {
            ownerId = entity.getUniqueID();
            ownerEntity = entity;
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setFloat(BLAST_MULTIPLIER_KEY, blastMultiplier);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        blastMultiplier = requireNonNegativeFinite(compound.getFloat(BLAST_MULTIPLIER_KEY), BLAST_MULTIPLIER_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeFloat(blastMultiplier);
        writeBombSpawnData(buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        blastMultiplier = requireNonNegativeFinite(buffer.readFloat(), BLAST_MULTIPLIER_KEY);
        readBombSpawnData(buffer);
    }

    protected void writeBombSpawnData(ByteBuf buffer) {}

    protected void readBombSpawnData(ByteBuf buffer) {}

    public final float getBlastMultiplier() {
        return blastMultiplier;
    }

    /**
     * How much larger than its spell's weakest form the blast looks: its radius over that form's, so that a blast the
     * dial widened looks wider. The blast multiplier stands in where the spell has no such radius.
     */
    protected final float visualScale(net.minecraft.util.ResourceLocation spell,
        industries.angelic.uraltezauber.api.spell.property.SpellPropertyKey<Double> key, double radius) {
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition = industries.angelic.uraltezauber.common.spell.SpellDataManager
            .current()
            .get(spell);
        double weakest = definition == null || !definition.getBaseProperties()
            .contains(key) ? 0
                : definition.getBaseProperties()
                    .require(key);
        return weakest > 0 && radius > 0 && Double.isFinite(radius) ? (float) (radius / weakest) : getBlastMultiplier();
    }

    protected final OwnerIdentity getOwnerIdentity() {
        Entity owner = getSpellOwnerEntity();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private static float requireNonNegativeFinite(float value, String name) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
