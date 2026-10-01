package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Vanilla arrow physics with persistent spell ownership for a summoned skeleton. */
public class EntitySkeletonMinionArrow extends EntityArrow implements ISpellOwned, IEntityAdditionalSpawnData {

    private static final UUID NO_OWNER = new UUID(0, 0);
    private static final String OWNER_MOST_KEY = "uralteZauberOwnerMost";
    private static final String OWNER_LEAST_KEY = "uralteZauberOwnerLeast";
    private static final String SLOWING_KEY = "uralteZauberSlowingArrow";

    private UUID ownerId = NO_OWNER;
    private Entity ownerEntity;
    private boolean slowing;

    public EntitySkeletonMinionArrow(World world) {
        super(world);
        canBePickedUp = 0;
    }

    public EntitySkeletonMinionArrow(World world, EntitySkeletonMinion shooter, EntityLivingBase target, float speed,
        float inaccuracy) {
        super(world, shooter, target, speed, inaccuracy);
        setOwner(SpellOwnership.resolve(shooter));
        slowing = shooter.getMinionVariant() == EntitySkeletonMinion.Variant.STRAY;
        canBePickedUp = 0;
    }

    public boolean attackProtected(Entity target, float amount) {
        Entity minion = shootingEntity instanceof EntitySkeletonMinion ? shootingEntity : this;
        boolean attacked = SpellDamage.attackMinionProjectile(
            damageSpellId(),
            this,
            minion,
            getOwnerIdentity(),
            target,
            amount,
            SpellDamageType.MAGIC);
        if (attacked && slowing && target instanceof EntityLivingBase living) {
            living.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 600, 0));
        }
        return attacked;
    }

    @Override
    public UUID getSpellOwnerId() {
        return ownerId;
    }

    protected net.minecraft.util.ResourceLocation damageSpellId() {
        return shootingEntity instanceof EntitySkeletonMinion skeleton ? skeleton.getSummoningSpellId()
            : SpellIds.SUMMON_SKELETON;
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
        compound.setBoolean(SLOWING_KEY, slowing);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        ownerId = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        ownerEntity = null;
        slowing = compound.getBoolean(SLOWING_KEY);
        canBePickedUp = 0;
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        buffer.writeBoolean(slowing);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        ownerEntity = null;
        slowing = buffer.readBoolean();
        canBePickedUp = 0;
    }

    void setOwner(OwnerIdentity owner) {
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
    }

    void setSlowing(boolean slowing) {
        this.slowing = slowing;
    }

    boolean isSlowing() {
        return slowing;
    }

    private OwnerIdentity getOwnerIdentity() {
        Entity loadedOwner = getSpellOwnerEntity();
        return loadedOwner == null ? OwnerIdentity.of(ownerId) : OwnerIdentity.of(ownerId, loadedOwner);
    }
}
