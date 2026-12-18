package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.command.IEntitySelector;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;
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

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.minion.ISummonedCreature;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.minion.EntityAIMinionOwnerTarget;
import industries.angelic.uraltezauber.common.minion.SummonedCreatureData;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import io.netty.buffer.ByteBuf;

/** Temporary owner-aware skeleton used by Summon Skeleton. */
public final class EntitySkeletonMinion extends EntitySkeleton
    implements ISummonedCreature, IEntityAdditionalSpawnData {

    public enum Variant {

        NORMAL,
        STRAY,
        WITHER;

        private static Variant fromOrdinal(int ordinal) {
            return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : NORMAL;
        }
    }

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.skeleton_minion.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final int AMBIENT_PARTICLE_CHANCE = 8;
    private static final String WITHER_SUMMON_KEY = "uralteZauberWitherSkeletonSummon";
    private static final String VARIANT_KEY = "uralteZauberSkeletonVariant";

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectPlayed;
    private boolean witherSkeletonSummon;
    private boolean legionSummon;
    private Variant variant = Variant.NORMAL;
    // Lazily created: vanilla calls setCombatTask from its constructor.
    private EntityAIAttackOnCollide minionMeleeAttack;

    public EntitySkeletonMinion(World world) {
        super(world);
        experienceValue = 0;
        setSkeletonType(0);
        getLastActiveItems()[0] = new ItemStack(Items.bow);
        equipmentDropChances[0] = 0;
        setCanPickUpLoot(false);
        setCombatTask();
        configureTargets();
    }

    public EntitySkeletonMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
        double healthMultiplier) {
        this(world, owner, lifetimeTicks, potency, healthMultiplier, Variant.NORMAL);
    }

    public EntitySkeletonMinion(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
        double healthMultiplier, Variant summonedVariant) {
        this(world);
        summonedData.setOwner(owner);
        summonedData.setRemainingLifetimeTicks(lifetimeTicks);
        setMinionVariant(summonedVariant);
        witherSkeletonSummon = summonedVariant == Variant.WITHER;
        double baseAttackDamage = summonedVariant == Variant.WITHER ? 4
            : getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue();
        getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(baseAttackDamage * requireNonNegativeFinite(potency, "potency"));
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(
            getEntityAttribute(SharedMonsterAttributes.maxHealth).getBaseValue()
                * requirePositiveFinite(healthMultiplier, "healthMultiplier"));
        getLastActiveItems()[0] = new ItemStack(summonedVariant == Variant.WITHER ? Items.stone_sword : Items.bow);
        equipmentDropChances[0] = 0;
        setCombatTask();
        setHealth(getMaxHealth());
    }

    @Override
    public void setCombatTask() {
        super.setCombatTask();
        // Vanilla skeleton melee is restricted to EntityPlayer, even when target AI selects a hostile mob.
        // Keep vanilla bow switching, but replace melee with an unrestricted task; our target/damage gates
        // still enforce owner orders, alliances and spell protection for every skeleton variant.
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<EntityAITasks.EntityAITaskEntry>(
            tasks.taskEntries)) {
            if (entry.action instanceof EntityAIAttackOnCollide) tasks.removeTask(entry.action);
        }
        ItemStack held = getHeldItem();
        if (held == null || held.getItem() != Items.bow) {
            if (minionMeleeAttack == null) minionMeleeAttack = new EntityAIAttackOnCollide(this, 1.2, false);
            tasks.addTask(4, minionMeleeAttack);
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }
        if (ticksExisted == 1 && worldObj.isRemote) {
            spawnSmoke();
        }
        if (worldObj.isRemote && rand.nextInt(AMBIENT_PARTICLE_CHANCE) == 0) {
            UralteZauber.proxy.spawnSkeletonMinionAmbientParticle(this);
        }
        if (summonedData.tickLifetime()) {
            setDead();
        }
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
    public void attackEntityWithRangedAttack(EntityLivingBase target, float distanceFactor) {
        if (!isValidMinionTarget(target)) {
            return;
        }
        EntitySkeletonMinionArrow arrow = new EntitySkeletonMinionArrow(
            worldObj,
            this,
            target,
            1.6F,
            14 - worldObj.difficultySetting.getDifficultyId() * 4);
        ItemStack bow = getHeldItem();
        int power = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, bow);
        int punch = EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, bow);
        arrow.setDamage(
            distanceFactor * 2 + rand.nextGaussian() * 0.25 + worldObj.difficultySetting.getDifficultyId() * 0.11F);
        // The bow bypasses the melee attack attribute where the summon stores its potency.
        arrow.setDamage(
            arrow.getDamage() * getEntityAttribute(SharedMonsterAttributes.attackDamage).getBaseValue()
                / SharedMonsterAttributes.attackDamage.getDefaultValue());
        if (power > 0) {
            arrow.setDamage(arrow.getDamage() + power * 0.5 + 0.5);
        }
        if (punch > 0) {
            arrow.setKnockbackStrength(punch);
        }
        if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, bow) > 0) {
            arrow.setFire(100);
        }
        playSound("random.bow", 1, 1 / (getRNG().nextFloat() * 0.4F + 0.8F));
        worldObj.spawnEntityInWorld(arrow);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            return false;
        }
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
        boolean attacked = SpellDamage
            .attackIndirect(getSummoningSpellId(), this, this, target, damage, SpellDamageType.MAGIC);
        if (attacked && variant == Variant.WITHER) {
            living.addPotionEffect(new PotionEffect(Potion.wither.id, 200, 0));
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
    public boolean canAttackClass(Class<? extends Entity> entityType) {
        ItemStack heldItem = getHeldItem();
        return !EntityFlying.class.isAssignableFrom(entityType)
            || heldItem != null && heldItem.getItem() instanceof ItemBow;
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
        return legionSummon ? SpellIds.SUMMON_SKELETON_LEGION
            : witherSkeletonSummon ? SpellIds.SUMMON_WITHER_SKELETON : SpellIds.SUMMON_SKELETON;
    }

    public void equipLegion(int index) {
        legionSummon = true;
        setCurrentItemOrArmor(0, new ItemStack(index % 2 == 0 ? Items.bow : Items.iron_sword));
        setCurrentItemOrArmor(4, new ItemStack(Items.chainmail_helmet));
        setCurrentItemOrArmor(3, new ItemStack(Items.chainmail_chestplate));
        java.util.Arrays.fill(equipmentDropChances, 0);
        setCombatTask();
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
        String entityName = StatCollector.translateToLocal(switch (variant) {
            case STRAY -> "entity.uraltezauber.skeleton_minion.stray.name";
            case WITHER -> "entity.uraltezauber.skeleton_minion.wither.name";
            default -> ENTITY_NAME_KEY;
        });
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
        setSkeletonType(variant == Variant.WITHER ? 1 : 0);
        setCombatTask();
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        setMinionVariant(Variant.NORMAL);
        getLastActiveItems()[0] = new ItemStack(Items.bow);
        equipmentDropChances[0] = 0;
        setCombatTask();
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
    protected void dropRareDrop(int looting) {}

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
        compound.setBoolean(WITHER_SUMMON_KEY, witherSkeletonSummon);
        compound.setBoolean("LegionSummon", legionSummon);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        summonedData.readFromNbt(compound);
        setMinionVariant(Variant.fromOrdinal(compound.getByte(VARIANT_KEY)));
        witherSkeletonSummon = compound.getBoolean(WITHER_SUMMON_KEY);
        legionSummon = compound.getBoolean("LegionSummon");
        equipmentDropChances[0] = 0;
        setCanPickUpLoot(false);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        summonedData.writeSpawnData(buffer);
        buffer.writeByte(variant.ordinal());
        buffer.writeBoolean(witherSkeletonSummon);
        buffer.writeBoolean(legionSummon);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        summonedData.readSpawnData(buffer);
        setMinionVariant(Variant.fromOrdinal(buffer.readUnsignedByte()));
        witherSkeletonSummon = buffer.readBoolean();
        legionSummon = buffer.readBoolean();
    }

    @Override
    protected String getLivingSound() {
        return variant == Variant.STRAY ? EtFuturumAssets.sound("entity.stray.ambient") : super.getLivingSound();
    }

    @Override
    protected String getHurtSound() {
        return variant == Variant.STRAY ? EtFuturumAssets.sound("entity.stray.hurt") : super.getHurtSound();
    }

    @Override
    protected String getDeathSound() {
        return variant == Variant.STRAY ? EtFuturumAssets.sound("entity.stray.death") : super.getDeathSound();
    }

    @Override
    protected void func_145780_a(int x, int y, int z, net.minecraft.block.Block block) {
        if (variant == Variant.STRAY) {
            playSound(EtFuturumAssets.sound("entity.stray.step"), 0.15F, 1);
        } else {
            super.func_145780_a(x, y, z, block);
        }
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
