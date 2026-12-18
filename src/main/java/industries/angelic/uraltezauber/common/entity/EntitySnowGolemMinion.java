package industries.angelic.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.minion.ISummonedCreature;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.minion.EntityAIMinionOwnerTarget;
import industries.angelic.uraltezauber.common.minion.SummonedCreatureData;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import io.netty.buffer.ByteBuf;

/** Temporary, owner-aware vanilla snow golem used by Summon Snow Golem. */
public final class EntitySnowGolemMinion extends EntitySnowman
    implements ISummonedCreature, IEntityAdditionalSpawnData {

    public static final int TRANSITION_TICKS = 16;

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.snow_golem_minion.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final String DESPAWN_SOUND = UralteZauber.MODID + ":entity.snow_golem_minion.despawn";
    private static final int AMBIENT_PARTICLE_CHANCE = 8;

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(1);
    }

    public void empower(double potency, double health) {
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(potency);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(getMaxHealth() * health);
        setHealth(getMaxHealth());
    }

    public EntitySnowGolemMinion(World world) {
        super(world);
        experienceValue = 0;
        configureTargets();
    }

    public EntitySnowGolemMinion(World world, OwnerIdentity owner, int lifetimeTicks) {
        this(world);
        summonedData.setOwner(owner);
        summonedData.setRemainingLifetimeTicks(lifetimeTicks);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }
        if (!worldObj.isRemote && !isDead && summonedData.getRemainingLifetimeTicks() == TRANSITION_TICKS) {
            playSound(DESPAWN_SOUND, 1, 1);
        }
        if (worldObj.isRemote) {
            if (ticksExisted == 1) {
                UralteZauber.proxy.spawnSnowGolemTransition(this, true);
            }
            int remaining = summonedData.getRemainingLifetimeTicks();
            if (ticksExisted <= TRANSITION_TICKS || remaining <= TRANSITION_TICKS) {
                UralteZauber.proxy.spawnSnowGolemTransitionParticle(this);
            } else if (rand.nextInt(AMBIENT_PARTICLE_CHANCE) == 0) {
                UralteZauber.proxy.spawnSnowGolemAmbientParticle(this);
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
            UralteZauber.proxy.spawnSnowGolemTransition(this, false);
        }
        super.setDead();
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        if (!isValidMinionTarget(target)) {
            return;
        }
        EntitySpellSnowball snowball = new EntitySpellSnowball(
            worldObj,
            this,
            getOwnerIdentity(),
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
        double deltaX = target.posX - posX;
        double deltaY = target.posY + target.getEyeHeight() - 1.100000023841858 - snowball.posY;
        double deltaZ = target.posZ - posZ;
        float arc = MathHelper.sqrt_double(deltaX * deltaX + deltaZ * deltaZ) * 0.2F;
        snowball.setThrowableHeading(deltaX, deltaY + arc, deltaZ, 1.6F, 12);
        playSound("random.bow", 1, 1 / (getRNG().nextFloat() * 0.4F + 0.8F));
        worldObj.spawnEntityInWorld(snowball);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!GameplayConfig.allowFriendlyFire && attacker != null && isAlliedWithOwner(attacker)) {
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
        if (target == null || isValidMinionTarget(target)) {
            super.setRevengeTarget(target);
        }
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || isValidMinionTarget(target)) {
            super.setAttackTarget(target);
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
        return SpellIds.SUMMON_SNOW_GOLEM;
    }

    @Override
    public void dismiss() {
        if (worldObj != null && !worldObj.isRemote) {
            playSound(DESPAWN_SOUND, 1, 1);
        }
        setDead();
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
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected boolean canDespawn() {
        return false;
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

    private void configureTargets() {
        targetTasks.taskEntries.clear();
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAIMinionOwnerTarget(this, false));
        targetTasks.addTask(3, new EntityAIMinionOwnerTarget(this, true));
        IEntitySelector selector = entity -> entity instanceof EntityLivingBase living && isValidMinionTarget(living);
        targetTasks
            .addTask(4, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 0, true, false, selector));
    }

    private OwnerIdentity getOwnerIdentity() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private boolean isAlliedWithOwner(Entity target) {
        return SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
    }
}
