package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Ephemeral, server-authoritative collision barrier used by Shield. */
public final class EntityShield extends Entity implements ISpellOwned, IEntityAdditionalSpawnData {

    private static final String DEFLECT_SOUND = "uraltezauber:entity.shield.deflect";
    private static final double FOLLOW_DISTANCE = 0.3;
    private static final double COLLISION_HEIGHT_ABOVE_FEET = 1;

    private UUID ownerId;
    private EntityPlayer owner;
    private int automaticTicks;

    public void refreshAutomatic(int ticks) {
        automaticTicks = Math.max(automaticTicks, ticks);
    }

    public boolean isAutomatic() {
        return automaticTicks > 0;
    }

    public EntityShield(World world) {
        super(world);
        setSize(1.2F, 1.4F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    public EntityShield(World world, EntityPlayer owner) {
        this(world);
        this.owner = Objects.requireNonNull(owner, "owner");
        ownerId = owner.getUniqueID();
        followOwner(owner);
    }

    EntityShield(World world, UUID ownerId) {
        this(world);
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityPlayer player = getOwner();
        if (player == null || player.isDead || !player.isEntityAlive() || player.worldObj != worldObj) {
            if (!worldObj.isRemote) {
                setDead();
            }
            return;
        }
        followOwner(player);
        motionX = 0;
        motionY = 0;
        motionZ = 0;
        if (!worldObj.isRemote) {
            PlayerSpellData data = PlayerSpellData.get(player);
            if (automaticTicks > 0) automaticTicks--;
            else if (data == null || data.getActiveShieldId() != getEntityId()
                || !SpellIds.SHIELD.equals(data.getActiveSpell())) {
                    setDead();
                }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity immediate = source == null ? null : source.getSourceOfDamage();
        if (!worldObj.isRemote && immediate instanceof IProjectile) {
            worldObj.playSoundEffect(immediate.posX, immediate.posY, immediate.posZ, DEFLECT_SOUND, 0.3F, 1.3F);
        }
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public void applyEntityCollision(Entity entity) {}

    @Override
    public AxisAlignedBB getCollisionBox(Entity entity) {
        return entity == null ? null : entity.boundingBox;
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound compound) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        setDead();
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        UUID id = getSpellOwnerId();
        buffer.writeLong(id.getMostSignificantBits());
        buffer.writeLong(id.getLeastSignificantBits());
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        owner = null;
    }

    @Override
    public UUID getSpellOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    public Entity getSpellOwnerEntity() {
        return getOwner();
    }

    public EntityPlayer getOwner() {
        if (owner != null && !owner.isDead && ownerId != null && ownerId.equals(owner.getUniqueID())) {
            return owner;
        }
        if (worldObj == null || ownerId == null) {
            return null;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        owner = player instanceof EntityPlayer ? (EntityPlayer) player : null;
        return owner;
    }

    @Override
    public void setDead() {
        if (!isDead && worldObj != null && !worldObj.isRemote) {
            EntityPlayer player = getOwner();
            PlayerSpellData data = player == null ? null : PlayerSpellData.get(player);
            if (data != null) {
                data.clearActiveShieldId(getEntityId());
            }
        }
        super.setDead();
    }

    private void followOwner(EntityPlayer player) {
        Vec3 look = player.getLookVec();
        setPositionAndRotation(
            player.posX + look.xCoord * FOLLOW_DISTANCE,
            player.posY - player.yOffset + COLLISION_HEIGHT_ABOVE_FEET + look.yCoord * FOLLOW_DISTANCE,
            player.posZ + look.zCoord * FOLLOW_DISTANCE,
            player.rotationYawHead,
            player.rotationPitch);
    }
}
