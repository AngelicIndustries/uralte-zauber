package industries.angelic.uraltezauber.common.entity;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.uraltezauber.api.ownership.ISpellOwned;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.config.MagicConfig;
import io.netty.buffer.ByteBuf;

/** Persistent owner and lifetime state shared by stationary magical constructs. */
public abstract class EntityMagicConstruct extends Entity implements ISpellOwned, IEntityAdditionalSpawnData {

    public static final int PERMANENT = -1;
    /** The lifetime of a sustained construct: it stands until its caster stops paying, not this long. */
    public static final int SUSTAINED_LIFETIME = 20 * 60 * 60 * 24 * 365;

    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final String LIFETIME_KEY = "lifetime";
    private static final String SUSTAINED_SPELL_KEY = "sustainedSpell";
    private static final int RELEASE_TICKS = 10;
    private static final byte RELEASE_STATE = 60;

    private UUID ownerId;
    private Entity ownerEntity;
    private int lifetime = 600;
    /** The spell whose caster keeps this construct standing, or {@code null} for one that lasts its lifetime. */
    private ResourceLocation sustainedSpell;
    private boolean letGo;

    protected EntityMagicConstruct(World world) {
        super(world);
        ownerId = getUniqueID();
        noClip = true;
        setSize(1, 1);
    }

    protected final void initializeConstruct(OwnerIdentity owner, int lifetime) {
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
        ResourceLocation raising = SustainedCasts.raisingSpell();
        if (raising != null && SustainedCasts.claim(ownerId, new SustainedPart())) {
            sustainedSpell = raising;
            this.lifetime = SUSTAINED_LIFETIME;
        } else this.lifetime = requireLifetime(lifetime);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        // Left standing by a cast its caster no longer pays for, as after a restart
        if (!worldObj.isRemote && sustainedSpell != null
            && ticksExisted % SustainedCasts.INTERVAL == 0
            && !SustainedCasts.holds(ownerId, this)) letGo();
        if (!worldObj.isRemote && lifetime != PERMANENT && ticksExisted > lifetime) {
            despawn();
        }
    }

    /** Covers {@code ticks} of a sustained construct's upkeep, so that its caster doesn't pay them. */
    protected final void creditUpkeep(int ticks) {
        if (sustainedSpell != null) SustainedCasts.credit(ownerId, this, ticks);
    }

    /** Whether this construct stands while its caster pays an upkeep. */
    public final boolean isSustainedCast() {
        return sustainedSpell != null;
    }

    /** Lets a sustained construct go: it fades and costs nothing more. */
    public final void letGo() {
        if (sustainedSpell == null || isDead) return;
        sustainedSpell = null;
        letGo = true;
        endIn(RELEASE_TICKS);
        worldObj.setEntityState(this, RELEASE_STATE);
    }

    /** Whether it was let go and is fading, so that a cast replacing it may stand where it stands. */
    public final boolean isLetGo() {
        return letGo;
    }

    /** Whether a new cast of its spell by its caster is being raised just now, to stand in its place. */
    public final boolean isBeingReplaced() {
        return sustainedSpell != null && SustainedCasts.replacing(ownerId, sustainedSpell);
    }

    /** Whether any of these constructs still stands in the way of a new one: any not let go, nor being replaced. */
    public static boolean anyStanding(List<? extends EntityMagicConstruct> constructs) {
        for (EntityMagicConstruct construct : constructs)
            if (!construct.letGo && !construct.isBeingReplaced()) return true;
        return false;
    }

    /**
     * As {@link #anyStanding}, asked before {@code caster} casts {@code spell}: their own sustained construct of it
     * gives way, as the cast will replace it. A client can't tell a sustained construct, and lets any of the caster's
     * own give way.
     */
    public static boolean anyStandingAhead(List<? extends EntityMagicConstruct> constructs, EntityPlayer caster,
        ResourceLocation spell) {
        for (EntityMagicConstruct construct : constructs) {
            boolean own = caster.getUniqueID()
                .equals(construct.ownerId);
            if (caster.worldObj.isRemote ? !own : !construct.letGo && !(own && spell.equals(construct.sustainedSpell)))
                return true;
        }
        return false;
    }

    /** This construct, as a part of the sustained cast that made it. */
    private final class SustainedPart implements SustainedCasts.Part {

        @Override
        public boolean stands() {
            // One that never made it into the world, or whose chunk was put away, stands no more
            return !isDead && addedToChunk && sustainedSpell != null;
        }

        @Override
        public void release() {
            letGo();
        }

        @Override
        public boolean inReach(EntityPlayer caster) {
            double tether = MagicConfig.sustainedTetherBlocks;
            return caster.worldObj == worldObj && caster.getDistanceSq(posX, posY, posZ) <= tether * tether;
        }

        @Override
        public Object subject() {
            return EntityMagicConstruct.this;
        }

        @Override
        public boolean placed() {
            return true;
        }

        @Override
        public Object shown() {
            return EntityMagicConstruct.this;
        }
    }

    /** Ends the construct in {@code ticks}, or sooner if it was ending sooner anyway. */
    protected void endIn(int ticks) {
        long end = (long) ticksExisted + Math.max(0, ticks);
        if (lifetime == PERMANENT || end < lifetime) lifetime = (int) Math.min(Integer.MAX_VALUE, end);
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == RELEASE_STATE) endIn(RELEASE_TICKS);
        else super.handleHealthUpdate(state);
    }

    /**
     * Stationary constructs deliberately intersect the floor and may overlap
     * higher neighbouring terrain. Vanilla's client sync tries to unstick such
     * entities, lifting the whole construct to the highest collision in its
     * bounding box whenever a position packet arrives.
     */
    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        setPosition(x, y, z);
        setRotation(yaw, pitch);
    }

    public void despawn() {
        setDead();
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (isWandDispellable() && getSpellOwnerId().equals(player.getUniqueID())
            && player.isSneaking()
            && held != null
            && held.getItem() instanceof WandItem) {
            if (!worldObj.isRemote) {
                despawn();
            }
            return true;
        }
        return super.interactFirst(player);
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

    public final OwnerIdentity getOwnerIdentity() {
        return OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity());
    }

    public final int getLifetime() {
        return lifetime;
    }

    protected final void extendConstructLifetime(int ticks) {
        if (lifetime != PERMANENT && ticks > 0) lifetime = (int) Math.min(Integer.MAX_VALUE, (long) lifetime + ticks);
    }

    /** Whether the owner may sneak-use a wand to dismiss this construct. */
    public boolean isWandDispellable() {
        return lifetime == PERMANENT;
    }

    /**
     * 1.7 does not mouse-target ordinary stationary entities. This mirrors the
     * official sneak-interaction through the block face beneath a construct.
     */
    @SuppressWarnings("unchecked")
    public static boolean dispelOwnedAt(EntityPlayer player, World world, double x, double y, double z) {
        AxisAlignedBB search = AxisAlignedBB.getBoundingBox(x - 0.1, y - 0.1, z - 0.1, x + 0.1, y + 0.3, z + 0.1);
        EntityMagicConstruct closest = null;
        double closestDistance = Double.MAX_VALUE;
        List<EntityMagicConstruct> constructs = world.getEntitiesWithinAABB(EntityMagicConstruct.class, search);
        for (EntityMagicConstruct construct : constructs) {
            if (!construct.isWandDispellable() || !construct.getSpellOwnerId()
                .equals(player.getUniqueID())) {
                continue;
            }
            AxisAlignedBB bounds = construct.boundingBox.expand(0.05, 0.1, 0.05);
            if (x < bounds.minX || x > bounds.maxX
                || y < bounds.minY
                || y > bounds.maxY
                || z < bounds.minZ
                || z > bounds.maxZ) {
                continue;
            }
            double distance = construct.getDistanceSq(x, y, z);
            if (distance < closestDistance) {
                closest = construct;
                closestDistance = distance;
            }
        }
        if (closest == null) {
            return false;
        }
        if (!world.isRemote) {
            closest.despawn();
        }
        return true;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setInteger(LIFETIME_KEY, lifetime);
        if (sustainedSpell != null) compound.setString(SUSTAINED_SPELL_KEY, sustainedSpell.toString());
        writeConstructToNBT(compound);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        lifetime = requireLifetime(compound.getInteger(LIFETIME_KEY));
        if (compound.hasKey(SUSTAINED_SPELL_KEY, 8))
            sustainedSpell = new ResourceLocation(compound.getString(SUSTAINED_SPELL_KEY));
        readConstructFromNBT(compound);
    }

    @Override
    public final void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeInt(lifetime);
        writeConstructSpawnData(buffer);
    }

    @Override
    public final void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        lifetime = requireLifetime(buffer.readInt());
        readConstructSpawnData(buffer);
    }

    protected void writeConstructToNBT(NBTTagCompound compound) {}

    protected void readConstructFromNBT(NBTTagCompound compound) {}

    protected void writeConstructSpawnData(ByteBuf buffer) {}

    protected void readConstructSpawnData(ByteBuf buffer) {}

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    public boolean handleWaterMovement() {
        return false;
    }

    private static int requireLifetime(int value) {
        if (value < PERMANENT) {
            throw new IllegalArgumentException("lifetime must be permanent or non-negative");
        }
        return value;
    }
}
