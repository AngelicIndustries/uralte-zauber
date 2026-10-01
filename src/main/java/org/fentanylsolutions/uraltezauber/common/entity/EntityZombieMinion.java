package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityZombie;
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
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.minion.EntityAIMinionOwnerTarget;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureData;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/**
 * Temporary, owner-aware zombie used by Summon Zombie.
 */
public final class EntityZombieMinion extends EntityZombie implements ISummonedCreature, IEntityAdditionalSpawnData {

    public enum Variant {

        NORMAL,
        HUSK;

        private static Variant fromOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : NORMAL;
        }
    }

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.zombie_minion.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final int AMBIENT_PARTICLE_CHANCE = 8;
    private static final String VARIANT_KEY = "uralteZauberZombieVariant";

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;
    private boolean suppressSunlight;
    private Variant variant = Variant.NORMAL;
    private boolean fromApocalypse;

    public void setFromApocalypse() {
        fromApocalypse = true;
    }

    public EntityZombieMinion(World world) {
        super(world);
        experienceValue = 0;
        getNavigator().setBreakDoors(false);
        getEntityAttribute(field_110186_bp).setBaseValue(0);
        configureTasks();
    }

    public EntityZombieMinion(World world, EntityLivingBase summoner, int lifetimeTicks, double potency,
        double healthMultiplier) {
        this(world, OwnerIdentity.of(summoner), lifetimeTicks, potency, healthMultiplier);
    }

    public EntityZombieMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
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
        if (ticksExisted == 1 && worldObj.isRemote && !fromApocalypse) {
            spawnSmoke();
        }
        if (worldObj.isRemote && rand.nextInt(AMBIENT_PARTICLE_CHANCE) == 0) {
            UralteZauber.proxy.spawnMinionAmbientParticle(this);
        }
        if (summonedData.tickLifetime()) {
            setDead();
        }
    }

    @Override
    public void onLivingUpdate() {
        suppressSunlight = variant == Variant.HUSK;
        try {
            super.onLivingUpdate();
        } finally {
            suppressSunlight = false;
        }
    }

    @Override
    public float getBrightness(float partialTicks) {
        return suppressSunlight ? 0 : super.getBrightness(partialTicks);
    }

    @Override
    public void setDead() {
        if (worldObj != null && worldObj.isRemote && !removalEffectPlayed && ticksExisted > 1) {
            removalEffectPlayed = true;
            spawnSmoke();
        }
        super.setDead();
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            return false;
        }
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean attacked = SpellDamage
            .attackIndirect(getSummoningSpellId(), this, this, target, damage, SpellDamageType.MAGIC);
        if (attacked && variant == Variant.HUSK && getHeldItem() == null) {
            living.addPotionEffect(
                new PotionEffect(Potion.hunger.id, 140 * worldObj.difficultySetting.getDifficultyId(), 0));
        }
        return attacked;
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
        return fromApocalypse ? SpellIds.ZOMBIE_APOCALYPSE : SpellIds.SUMMON_ZOMBIE;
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
        String entityName = StatCollector.translateToLocal(
            variant == Variant.HUSK ? "entity.uraltezauber.zombie_minion.husk.name" : ENTITY_NAME_KEY);
        String ownerName = summonedData.getOwnerName();
        return ownerName.isEmpty() ? StatCollector.translateToLocalFormatted(NAMEPLATE_FALLBACK_KEY, entityName)
            : StatCollector.translateToLocalFormatted(NAMEPLATE_KEY, ownerName, entityName);
    }

    @Override
    public boolean hasCustomNameTag() {
        return summonedData.hasOwner();
    }

    public Variant getMinionVariant() {
        return variant;
    }

    public void setMinionVariant(Variant variant) {
        this.variant = java.util.Objects.requireNonNull(variant, "variant");
    }

    @Override
    public boolean isChild() {
        return false;
    }

    @Override
    public void setChild(boolean child) {}

    @Override
    public void onKillEntity(EntityLivingBase target) {}

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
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
        compound.setByte(VARIANT_KEY, (byte) variant.ordinal());
        compound.setBoolean("uralteZauberApocalypse", fromApocalypse);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        summonedData.readFromNbt(compound);
        variant = Variant.fromOrdinal(compound.getByte(VARIANT_KEY));
        fromApocalypse = compound.getBoolean("uralteZauberApocalypse");
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        summonedData.writeSpawnData(buffer);
        buffer.writeByte(variant.ordinal());
        buffer.writeBoolean(fromApocalypse);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        summonedData.readSpawnData(buffer);
        variant = Variant.fromOrdinal(buffer.readUnsignedByte());
        fromApocalypse = buffer.readBoolean();
    }

    @Override
    protected String getLivingSound() {
        return variant == Variant.HUSK ? EtFuturumAssets.sound("entity.husk.ambient") : super.getLivingSound();
    }

    @Override
    protected String getHurtSound() {
        return variant == Variant.HUSK ? EtFuturumAssets.sound("entity.husk.hurt") : super.getHurtSound();
    }

    @Override
    protected String getDeathSound() {
        return variant == Variant.HUSK ? EtFuturumAssets.sound("entity.husk.death") : super.getDeathSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        if (variant == Variant.HUSK) {
            playSound(EtFuturumAssets.sound("entity.husk.step"), 0.15F, 1);
        } else {
            super.func_145780_a(x, y, z, block);
        }
    }

    private void configureTasks() {
        tasks.taskEntries.clear();
        targetTasks.taskEntries.clear();
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(2, new EntityAIAttackOnCollide(this, EntityLivingBase.class, 1, true));
        tasks.addTask(7, new EntityAIWander(this, 1));
        tasks.addTask(8, new EntityAIWatchClosest(this, EntityPlayer.class, 8));
        tasks.addTask(8, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        targetTasks.addTask(2, new EntityAIMinionOwnerTarget(this, false));
        targetTasks.addTask(3, new EntityAIMinionOwnerTarget(this, true));
        IEntitySelector selector = entity -> entity instanceof EntityLivingBase living && isValidMinionTarget(living);
        targetTasks
            .addTask(4, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 10, true, false, selector));
    }

    private boolean isAlliedWithOwner(Entity target) {
        EntityLivingBase owner = getSummoner();
        OwnerIdentity ownerIdentity = owner == null ? OwnerIdentity.of(getSpellOwnerId())
            : OwnerIdentity.of(getSpellOwnerId(), owner);
        return SpellRelations.isAllied(ownerIdentity, SpellOwnership.resolve(target));
    }

    private void spawnSmoke() {
        for (int index = 0; index < 15; index++) {
            worldObj.spawnParticle(
                "largesmoke",
                posX + rand.nextFloat() - 0.5,
                boundingBox.minY + rand.nextFloat() * height,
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
