package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.EntityCaveSpider;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureData;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Temporary owner-aware cave spider used by Spider Swarm. */
public final class EntitySpiderMinion extends EntityCaveSpider
    implements ISummonedCreature, IEntityAdditionalSpawnData {

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.spider_minion.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final int AMBIENT_PARTICLE_CHANCE = 8;
    private static final double TARGET_RANGE = 16;

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;

    public EntitySpiderMinion(World world) {
        super(world);
        experienceValue = 0;
        setCanPickUpLoot(false);
    }

    public EntitySpiderMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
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
        if (worldObj.isRemote) {
            if (ticksExisted == 1) {
                UralteZauber.proxy.spawnSpiderMinionTransition(this);
            }
            if (rand.nextInt(AMBIENT_PARTICLE_CHANCE) == 0) {
                UralteZauber.proxy.spawnSpiderMinionAmbientParticle(this);
            }
        }
        if (summonedData.tickLifetime()) {
            setDead();
        }
    }

    @Override
    public void setDead() {
        if (worldObj != null && worldObj.isRemote && !removalEffectPlayed && ticksExisted > 1) {
            removalEffectPlayed = true;
            UralteZauber.proxy.spawnSpiderMinionTransition(this);
        }
        super.setDead();
    }

    /** Selects hostile creatures in daylight as well as owner-designated targets. */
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

    /** Retains the vanilla spider leap without its daylight disengage rule. */
    @Override
    protected void attackEntity(Entity target, float distance) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            setTarget(null);
            return;
        }
        if (distance > 2 && distance < 6 && rand.nextInt(10) == 0) {
            if (onGround) {
                double deltaX = target.posX - posX;
                double deltaZ = target.posZ - posZ;
                float horizontalDistance = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ);
                motionX = deltaX / horizontalDistance * 0.5 * 0.800000011920929 + motionX * 0.20000000298023224;
                motionZ = deltaZ / horizontalDistance * 0.5 * 0.800000011920929 + motionZ * 0.20000000298023224;
                motionY = 0.4000000059604645;
            }
        } else if (attackTime <= 0 && distance < 2
            && target.boundingBox.maxY > boundingBox.minY
            && target.boundingBox.minY < boundingBox.maxY) {
                attackTime = 20;
                attackEntityAsMob(target);
            }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            return false;
        }
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean attacked = SpellDamage
            .attackIndirect(SpellIds.SPIDER_SWARM, this, this, target, damage, SpellDamageType.MAGIC);
        int poisonDuration = getPoisonDurationTicks(worldObj.difficultySetting);
        if (attacked && poisonDuration > 0 && !worldObj.isRemote) {
            living.addPotionEffect(new PotionEffect(Potion.poison.id, poisonDuration, 0));
        }
        return attacked;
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
            || target instanceof EntityPlayer player && player.capabilities.disableDamage
            || !canAttackClass(target.getClass())) {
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
        return !EntityFlying.class.isAssignableFrom(entityType);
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
        return SpellIds.SPIDER_SWARM;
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

    /** Skips EntitySpider's jockey and random permanent potion-effect rolls. */
    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        getEntityAttribute(SharedMonsterAttributes.followRange)
            .applyModifier(new AttributeModifier("Random spawn bonus", rand.nextGaussian() * 0.05, 1));
        return data;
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

    static int getPoisonDurationTicks(EnumDifficulty difficulty) {
        return switch (difficulty) {
            case NORMAL -> 7 * 20;
            case HARD -> 15 * 20;
            default -> 0;
        };
    }

    private boolean canSelectTarget(EntityLivingBase target) {
        return target != null && !target.isInvisible() && canEntityBeSeen(target) && isValidMinionTarget(target);
    }

    private boolean isAlliedWithOwner(Entity target) {
        EntityLivingBase owner = getSummoner();
        OwnerIdentity ownerIdentity = owner == null ? OwnerIdentity.of(getSpellOwnerId())
            : OwnerIdentity.of(getSpellOwnerId(), owner);
        return SpellRelations.isAllied(ownerIdentity, SpellOwnership.resolve(target));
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
