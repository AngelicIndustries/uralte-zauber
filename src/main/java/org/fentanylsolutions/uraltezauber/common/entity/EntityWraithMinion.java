package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureData;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Shared owner, lifetime, targeting, movement, and persistence contract for elemental wraith minions. */
public abstract class EntityWraithMinion extends EntityMob implements ISummonedCreature, IEntityAdditionalSpawnData {

    protected static final double TARGET_RANGE = 16;

    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;
    private float heightOffset = 0.5F;
    private int heightOffsetUpdateTime;

    protected EntityWraithMinion(World world) {
        super(world);
        isImmuneToFire = false;
        experienceValue = 0;
        setCanPickUpLoot(false);
    }

    protected EntityWraithMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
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
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(TARGET_RANGE);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }
        if (ticksExisted == 1 && worldObj.isRemote) {
            spawnTransitionEffects();
        }
        if (summonedData.tickLifetime()) {
            setDead();
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!worldObj.isRemote) {
            heightOffsetUpdateTime--;
            if (heightOffsetUpdateTime <= 0) {
                heightOffsetUpdateTime = 100;
                heightOffset = 0.5F + (float) rand.nextGaussian() * 3;
            }
            Entity target = getEntityToAttack();
            if (target != null && target.posY + target.getEyeHeight() > posY + getEyeHeight() + heightOffset) {
                motionY += (0.3 - motionY) * 0.3;
            }
            if (rand.nextInt(24) == 0) {
                playWraithAmbientSound();
            }
        }
        if (!onGround && motionY < 0) {
            motionY *= 0.6;
        }
        if (worldObj.isRemote) {
            spawnAmbientParticles();
        }
        super.onLivingUpdate();
    }

    @Override
    public void setDead() {
        if (worldObj != null && worldObj.isRemote && !removalEffectPlayed && ticksExisted > 1) {
            removalEffectPlayed = true;
            spawnTransitionEffects();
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
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            return false;
        }
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        return SpellDamage.attackIndirect(getSummoningSpellId(), this, this, target, damage, SpellDamageType.MAGIC);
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
    public abstract ResourceLocation getSummoningSpellId();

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
        String entityName = StatCollector.translateToLocal(getWraithEntityNameKey());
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
    protected void fall(float distance) {}

    @Override
    protected String getLivingSound() {
        return null;
    }

    @Override
    protected String getHurtSound() {
        return "mob.blaze.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.blaze.death";
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        return 15728880;
    }

    @Override
    public float getBrightness(float partialTick) {
        return 1;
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
        isImmuneToFire = false;
        setCanPickUpLoot(false);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        summonedData.writeSpawnData(buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        summonedData.readSpawnData(buffer);
    }

    protected abstract String getWraithEntityNameKey();

    protected abstract void playWraithAmbientSound();

    protected abstract void spawnAmbientParticles();

    protected abstract void spawnTransitionEffects();

    private boolean canSelectTarget(EntityLivingBase target) {
        return target != null && !target.isInvisible() && canEntityBeSeen(target) && isValidMinionTarget(target);
    }

    private OwnerIdentity getOwnerIdentity() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private boolean isAlliedWithOwner(Entity target) {
        return SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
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
