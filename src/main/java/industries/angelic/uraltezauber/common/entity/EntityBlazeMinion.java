package industries.angelic.uraltezauber.common.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.minion.ISummonedCreature;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.minion.SummonedCreatureData;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import io.netty.buffer.ByteBuf;

/** Temporary owner-aware blaze used by Summon Blaze. */
public final class EntityBlazeMinion extends EntityBlaze implements ISummonedCreature, IEntityAdditionalSpawnData {

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.blaze_minion.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final double TARGET_RANGE = 16;

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;
    private int rangedAttackStep;

    public EntityBlazeMinion(World world) {
        super(world);
        experienceValue = 0;
        setCanPickUpLoot(false);
    }

    public EntityBlazeMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
        double healthMultiplier) {
        this(world);
        summonedData.setOwner(owner);
        summonedData.setRemainingLifetimeTicks(lifetimeTicks);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(
            getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue()
                * requireNonNegativeFinite(potency, "potency"));
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(
            getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue()
                * requirePositiveFinite(healthMultiplier, "healthMultiplier"));
        setHealth(getMaxHealth());
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }
        if (ticksExisted == 1 && worldObj.isRemote) {
            spawnFlames();
        }
        if (summonedData.tickLifetime()) {
            setDead();
        }
    }

    @Override
    public void setDead() {
        if (worldObj != null && worldObj.isRemote && !removalEffectPlayed && ticksExisted > 1) {
            removalEffectPlayed = true;
            spawnFlames();
        }
        super.setDead();
    }

    @Override
    protected Entity findPlayerToAttack() {
        EntityLivingBase owner = getSummoner();
        if (owner != null) {
            EntityLivingBase candidate = owner.getAITarget();
            if (canSelectTarget(candidate)) {
                return candidate;
            }
            candidate = owner.getLastAttacker();
            if (canSelectTarget(candidate)) {
                return candidate;
            }
        }

        List<EntityLivingBase> candidates = worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            boundingBox.expand(TARGET_RANGE, TARGET_RANGE, TARGET_RANGE));
        EntityLivingBase nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            if (!canSelectTarget(candidate)) {
                continue;
            }
            double distance = getDistanceSqToEntity(candidate);
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    @Override
    protected void attackEntity(Entity target, float distance) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            setTarget(null);
            return;
        }
        if (attackTime <= 0 && distance < 2
            && target.boundingBox.maxY > boundingBox.minY
            && target.boundingBox.minY < boundingBox.maxY) {
            attackTime = 20;
            attackEntityAsMob(target);
        } else if (distance < 30) {
            double deltaX = target.posX - posX;
            double deltaY = target.boundingBox.minY + target.height / 2 - (posY + height / 2);
            double deltaZ = target.posZ - posZ;
            if (attackTime == 0) {
                rangedAttackStep++;
                if (rangedAttackStep == 1) {
                    attackTime = 60;
                    func_70844_e(true);
                } else if (rangedAttackStep <= 4) {
                    attackTime = 6;
                } else {
                    attackTime = 100;
                    rangedAttackStep = 0;
                    func_70844_e(false);
                }

                if (rangedAttackStep > 1) {
                    float inaccuracy = MathHelper.sqrt_float(distance) * 0.5F;
                    worldObj.playAuxSFXAtEntity(null, 1009, (int) posX, (int) posY, (int) posZ, 0);
                    EntityBlazeMinionFireball fireball = new EntityBlazeMinionFireball(
                        worldObj,
                        this,
                        deltaX + rand.nextGaussian() * inaccuracy,
                        deltaY,
                        deltaZ + rand.nextGaussian() * inaccuracy);
                    fireball.setSpellDamage(
                        (float) (5 * getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue() / 6));
                    fireball.posY = posY + height / 2 + 0.5;
                    worldObj.spawnEntityInWorld(fireball);
                }
            }
            rotationYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
            hasAttacked = true;
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            return false;
        }
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        return SpellDamage.attackIndirect(SpellIds.SUMMON_BLAZE, this, this, target, damage, SpellDamageType.MAGIC);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!GameplayConfig.allowFriendlyFire && attacker != null && isAlliedWithOwner(attacker)) {
            return false;
        }
        boolean attacked = super.attackEntityFrom(source, amount);
        if (attacked && getEntityToAttack() instanceof EntityLivingBase living && !isValidMinionTarget(living)) {
            setTarget(null);
        }
        return attacked;
    }

    @Override
    public void setTarget(Entity target) {
        if (target == null || target instanceof EntityLivingBase living && isValidMinionTarget(living)) {
            super.setTarget(target);
        }
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        if (target == this || !target.isEntityAlive()
            || target instanceof EntityPlayer player && player.capabilities.disableDamage) {
            return false;
        }
        EntityLivingBase owner = getSummoner();
        boolean ownerOrderedTarget = owner != null
            && (owner.getAITarget() == target || owner.getLastAttacker() == target);
        if (!(target instanceof IMob) && !ownerOrderedTarget) {
            return false;
        }
        return SpellDamage.canAffect(this, target);
    }

    @Override
    public boolean canAttackClass(Class<? extends Entity> entityType) {
        return true;
    }

    @Override
    public UUID getSpellOwnerId() {
        return summonedData.getOwnerId();
    }

    @Override
    public Entity getSpellOwnerEntity() {
        return getSummoner();
    }

    @Override
    public EntityLivingBase getSummoner() {
        return summonedData.getOwnerEntity();
    }

    @Override
    public int getRemainingLifetimeTicks() {
        return summonedData.getRemainingLifetimeTicks();
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_BLAZE;
    }

    @Override
    public Team getTeam() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? super.getTeam() : owner.getTeam();
    }

    @Override
    public String getCommandSenderName() {
        return getSummonedDisplayName();
    }

    @Override
    public String getCustomNameTag() {
        return getSummonedDisplayName();
    }

    @Override
    public IChatComponent func_145748_c_() {
        return new ChatComponentText(getSummonedDisplayName());
    }

    public String getSummonedDisplayName() {
        String entityName = StatCollector.translateToLocal(ENTITY_NAME_KEY);
        String ownerName = summonedData.getOwnerName();
        return ownerName.isEmpty() ? StatCollector.translateToLocalFormatted(NAMEPLATE_FALLBACK_KEY, entityName)
            : StatCollector.translateToLocalFormatted(NAMEPLATE_KEY, ownerName, entityName);
    }

    @Override
    public boolean hasCustomNameTag() {
        return summonedData.hasOwner();
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    protected Item getDropItem() {
        return null;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {}

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean getCanSpawnHere() {
        return worldObj.difficultySetting != EnumDifficulty.PEACEFUL;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        summonedData.writeToNbt(compound);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        summonedData.readFromNbt(compound);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        summonedData.writeSpawnData(buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        summonedData.readSpawnData(buffer);
    }

    OwnerIdentity getOwnerIdentity() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private boolean canSelectTarget(EntityLivingBase target) {
        return target != null && !target.isInvisible() && canEntityBeSeen(target) && isValidMinionTarget(target);
    }

    private boolean isAlliedWithOwner(Entity target) {
        return SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
    }

    private void spawnFlames() {
        for (int index = 0; index < 15; index++) {
            worldObj.spawnParticle(
                "flame",
                posX + rand.nextFloat() - 0.5,
                posY + rand.nextFloat() * height,
                posZ + rand.nextFloat() - 0.5,
                0,
                0,
                0);
        }
    }

    private static double requireNonNegativeFinite(double value, String name) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static double requirePositiveFinite(double value, String name) {
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }
}
