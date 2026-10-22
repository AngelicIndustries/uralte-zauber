package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Owner-attributed vanilla blaze fireball with spell protection checks. */
public final class EntityBlazeMinionFireball extends EntitySmallFireball
    implements ISpellOwned, IEntityAdditionalSpawnData {

    private static final UUID NO_OWNER = new UUID(0, 0);
    private static final String OWNER_MOST_KEY = "uralteZauberOwnerMost";
    private static final String OWNER_LEAST_KEY = "uralteZauberOwnerLeast";
    private static final String DAMAGE_KEY = "uralteZauberDamage";
    private static final int BURN_DURATION_SECONDS = 5;

    private UUID ownerId = NO_OWNER;
    private Entity ownerEntity;
    private float damage = 5;

    public EntityBlazeMinionFireball(World world) {
        super(world);
    }

    EntityBlazeMinionFireball(World world, EntityBlazeMinion shooter, double x, double y, double z) {
        super(world, shooter, x, y, z);
        setOwner(shooter.getOwnerIdentity());
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (worldObj.isRemote) {
            return;
        }
        if (impact.entityHit != null) {
            Entity minion = shootingEntity instanceof EntityBlazeMinion ? shootingEntity : this;
            boolean attacked = SpellDamage.attackMinionProjectile(
                SpellIds.SUMMON_BLAZE,
                this,
                minion,
                getOwnerIdentity(),
                impact.entityHit,
                damage,
                SpellDamageType.FIRE);
            if (attacked && impact.entityHit.isEntityAlive()
                && !SpellDamage.isImmune(SpellDamageType.FIRE, impact.entityHit)) {
                impact.entityHit.setFire(BURN_DURATION_SECONDS);
            }
        } else {
            ForgeDirection side = ForgeDirection.getOrientation(impact.sideHit);
            int x = impact.blockX + side.offsetX;
            int y = impact.blockY + side.offsetY;
            int z = impact.blockZ + side.offsetZ;
            if (worldObj.isAirBlock(x, y, z)) {
                EntityLivingBase caster = getSpellOwnerEntity() instanceof EntityLivingBase living ? living : null;
                SpellBlockPlacement
                    .place(caster, getOwnerIdentity(), worldObj, x, y, z, impact.sideHit, Blocks.fire, 0);
            }
        }
        setDead();
    }

    @Override
    public UUID getSpellOwnerId() {
        return ownerId;
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        if (worldObj == null || NO_OWNER.equals(ownerId)) {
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
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        compound.setFloat(DAMAGE_KEY, damage);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        ownerId = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        ownerEntity = null;
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeFloat(damage);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        ownerEntity = null;
        damage = requireNonNegativeFinite(buffer.readFloat());
    }

    void setOwner(OwnerIdentity owner) {
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
    }

    float getSpellDamage() {
        return damage;
    }

    void setSpellDamage(float damage) {
        this.damage = requireNonNegativeFinite(damage);
    }

    private OwnerIdentity getOwnerIdentity() {
        Entity loadedOwner = getSpellOwnerEntity();
        return loadedOwner == null ? OwnerIdentity.of(ownerId) : OwnerIdentity.of(ownerId, loadedOwner);
    }

    private static float requireNonNegativeFinite(float value) {
        if (value < 0 || Float.isNaN(value) || Float.isInfinite(value)) {
            throw new IllegalArgumentException("damage must be a non-negative finite number");
        }
        return value;
    }
}
