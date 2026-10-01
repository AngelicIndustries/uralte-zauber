package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.minion.EntityAIMinionOwnerTarget;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureData;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Shared ownership, safe targeting, expiry and persistence for custom creature summons. */
public abstract class EntityArcaneMinion extends EntityCreature
    implements ISummonedCreature, IEntityAdditionalSpawnData {

    protected final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;

    protected EntityArcaneMinion(World world) {
        super(world);
        experienceValue = 0;
        setCanPickUpLoot(false);
    }

    public final void initialize(OwnerIdentity owner, int lifetime, double potency, double healthMultiplier) {
        if (lifetime <= 0 || !Double.isFinite(potency)
            || potency < 0
            || !Double.isFinite(healthMultiplier)
            || healthMultiplier <= 0) throw new IllegalArgumentException("Invalid summoned creature profile");
        summonedData.setOwner(owner);
        summonedData.setRemainingLifetimeTicks(lifetime);
        getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue() * potency);
        getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue() * healthMultiplier);
        setHealth(getMaxHealth());
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(6);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(30);
    }

    protected final void addOwnerTargetTasks() {
        targetTasks.addTask(1, new EntityAIMinionOwnerTarget(this, false));
        targetTasks.addTask(2, new EntityAIMinionOwnerTarget(this, true));
        targetTasks.addTask(
            3,
            new EntityAINearestAttackableTarget(
                this,
                EntityLivingBase.class,
                10,
                true,
                false,
                entity -> entity instanceof EntityLivingBase living && isValidMinionTarget(living)));
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }
        if (worldObj.isRemote && ticksExisted == 1) transitionEffect();
        if (summonedData.tickLifetime()) setDead();
    }

    @Override
    public void setDead() {
        if (worldObj != null && worldObj.isRemote && !removalEffectPlayed && ticksExisted > 1) {
            removalEffectPlayed = true;
            transitionEffect();
        }
        super.setDead();
    }

    protected void transitionEffect() {
        org.fentanylsolutions.uraltezauber.UralteZauber.proxy.spawnDecoyTransition(this);
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        if (target == null || target == this
            || !target.isEntityAlive()
            || target instanceof EntityPlayer p && p.capabilities.disableDamage) return false;
        EntityLivingBase owner = getSummoner();
        boolean ordered = owner != null && (owner.getAITarget() == target || owner.getLastAttacker() == target);
        return (target instanceof IMob || ordered) && SpellDamage.canAffect(this, target);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || isValidMinionTarget(target)) super.setAttackTarget(target);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!GameplayConfig.allowFriendlyFire && attacker != null
            && SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(attacker))) return false;
        return super.attackEntityFrom(source, amount);
    }

    protected final OwnerIdentity getOwnerIdentity() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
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
    public Team getTeam() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? super.getTeam() : owner.getTeam();
    }

    @Override
    public String getCommandSenderName() {
        return getCustomNameTag();
    }

    @Override
    public String getCustomNameTag() {
        String name = StatCollector.translateToLocal("entity.uraltezauber." + entityName() + ".name");
        String owner = summonedData.getOwnerName();
        return owner.isEmpty() ? name
            : StatCollector.translateToLocalFormatted("entity.uraltezauber.summoned_creature.nameplate", owner, name);
    }

    protected abstract String entityName();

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
    protected void dropFewItems(boolean hit, int looting) {}

    @Override
    protected void dropEquipment(boolean hit, int looting) {}

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        summonedData.writeToNbt(nbt);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        summonedData.readFromNbt(nbt);
        setCanPickUpLoot(false);
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        summonedData.writeSpawnData(data);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        summonedData.readSpawnData(data);
    }
}
