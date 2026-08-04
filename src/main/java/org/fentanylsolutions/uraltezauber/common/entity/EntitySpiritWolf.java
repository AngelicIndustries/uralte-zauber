package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIFollowOwner;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILeapAtTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Permanent, player-owned companion used by Summon Spirit Wolf. */
public final class EntitySpiritWolf extends EntityWolf implements ISummonedCreature, IEntityAdditionalSpawnData {

    public static final int DISPEL_TICKS = 10;

    private static final UUID NO_OWNER = new UUID(0, 0);
    private static final int DISPEL_TIMER_WATCHER = 21;
    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.spirit_wolf.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final String VANISH_SOUND = UralteZauber.MODID + ":entity.spirit_wolf.vanish";
    private static final String OWNER_NAME_KEY = "uralteZauberOwnerName";
    private static final String ATTACK_DAMAGE_KEY = "uralteZauberAttackDamage";
    private static final String MAX_HEALTH_KEY = "uralteZauberMaxHealth";
    private static final String DISPEL_TIMER_KEY = "uralteZauberDispelTimer";
    private static final float BASE_ATTACK_DAMAGE = 4;
    private static final double BASE_MAX_HEALTH = 20;

    private String ownerName = "";
    private float spellAttackDamage = BASE_ATTACK_DAMAGE;
    private double spellMaxHealth = BASE_MAX_HEALTH;

    public EntitySpiritWolf(World world) {
        super(world);
        experienceValue = 0;
        configureTasks();
    }

    public EntitySpiritWolf(World world, EntityPlayer owner, double potency) {
        this(world, owner.getUniqueID(), owner.getCommandSenderName(), potency);
    }

    EntitySpiritWolf(World world, UUID ownerId, String ownerName, double potency) {
        this(world);
        Objects.requireNonNull(ownerId, "ownerId");
        this.ownerName = Objects.requireNonNull(ownerName, "ownerName");
        setTamed(true);
        func_152115_b(ownerId.toString());
        applySpellStats(potency);
        setHealth(getMaxHealth());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DISPEL_TIMER_WATCHER, Integer.valueOf(0));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (worldObj.isRemote) {
            if (ticksExisted == 1) {
                UralteZauber.proxy.spawnSpiritWolfAppearance(this);
            }
            UralteZauber.proxy.spawnSpiritWolfAmbientParticle(this);
            return;
        }

        int timer = getDispelTimer();
        if (timer > 0) {
            if (timer >= DISPEL_TICKS) {
                setDead();
            } else {
                dataWatcher.updateObject(DISPEL_TIMER_WATCHER, Integer.valueOf(timer + 1));
            }
        } else if (ticksExisted == 1 || ticksExisted % 20 == 0) {
            dismissIfNoLongerActive();
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (isTamed() && func_152114_e(player)
            && player.isSneaking()
            && held != null
            && held.getItem() instanceof WandItem) {
            if (ticksExisted > 20 && !worldObj.isRemote) {
                startDismissal(true);
            }
            return true;
        }

        // 1.7's wolf interaction hard-codes 20 health. Preserve the modern
        // behavior for potency-enhanced wolves whose maximum is higher.
        if (isTamed() && held != null && held.getItem() instanceof ItemFood food && food.isWolfsFavoriteMeat()) {
            if (getHealth() < getMaxHealth()) {
                if (!player.capabilities.isCreativeMode) {
                    held.stackSize--;
                }
                heal(food.func_150905_g(held));
                if (held.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
                }
            }
            return true;
        }

        boolean consumeOwnerInteraction = isTamed() && func_152114_e(player) && !isBreedingItem(held);
        return super.interact(player) || consumeOwnerInteraction;
    }

    public void startDismissal(boolean playSound) {
        if (worldObj == null || worldObj.isRemote || getDispelTimer() > 0 || isDead) {
            return;
        }
        dataWatcher.updateObject(DISPEL_TIMER_WATCHER, Integer.valueOf(1));
        if (playSound) {
            playSound(VANISH_SOUND, 0.7F, rand.nextFloat() * 0.4F + 1);
        }
    }

    @Override
    public void dismiss() {
        startDismissal(true);
    }

    public float getOpacity(float partialTicks) {
        int timer = getDispelTimer();
        if (timer <= 0) {
            return 1;
        }
        return MathHelper.clamp_float(1 - (timer + partialTicks) / DISPEL_TICKS, 0, 1);
    }

    int getDispelTimer() {
        return dataWatcher.getWatchableObjectInt(DISPEL_TIMER_WATCHER);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidCompanionTarget(living)) {
            return false;
        }
        return SpellDamage.attackIndirect(
            SpellIds.SUMMON_SPIRIT_WOLF,
            this,
            getOwnerIdentity(),
            target,
            spellAttackDamage,
            SpellDamageType.MAGIC);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!GameplayConfig.allowFriendlyFire && attacker != null
            && SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(attacker))) {
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void setAttackTarget(EntityLivingBase target) {
        if (target == null || worldObj == null || worldObj.isRemote || isValidCompanionTarget(target)) {
            super.setAttackTarget(target);
        }
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) {
        return super.func_142018_a(target, owner) && isValidCompanionTarget(target);
    }

    private boolean isValidCompanionTarget(EntityLivingBase target) {
        return target != this && target.isEntityAlive()
            && (!(target instanceof EntityPlayer player) || !player.capabilities.disableDamage)
            && SpellDamage.canAffect(getOwnerIdentity(), target);
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        return isValidCompanionTarget(target);
    }

    @Override
    public float getTailRotation() {
        if (isAngry()) {
            return 1.5393804F;
        }
        if (!isTamed()) {
            return (float) Math.PI / 5;
        }
        float healthFraction = MathHelper.clamp_float(getHealth() / Math.max(1, getMaxHealth()), 0, 1);
        return (0.15F + healthFraction * 0.4F) * (float) Math.PI;
    }

    @Override
    public EntityWolf createChild(EntityAgeable other) {
        return null;
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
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
    public UUID getSpellOwnerId() {
        try {
            String ownerId = func_152113_b();
            return ownerId == null || ownerId.isEmpty() ? NO_OWNER : UUID.fromString(ownerId);
        } catch (IllegalArgumentException ignored) {
            return NO_OWNER;
        }
    }

    @Override
    public Entity getSpellOwnerEntity() {
        return getLoadedOwner();
    }

    @Override
    public EntityLivingBase getSummoner() {
        Entity owner = getLoadedOwner();
        return owner instanceof EntityLivingBase living ? living : null;
    }

    @Override
    public int getRemainingLifetimeTicks() {
        return 0;
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_SPIRIT_WOLF;
    }

    @Override
    public Team getTeam() {
        EntityLivingBase owner = getLoadedOwner();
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
        EntityLivingBase owner = getLoadedOwner();
        if (owner != null) {
            ownerName = owner.getCommandSenderName();
        }
        String entityName = StatCollector.translateToLocal(ENTITY_NAME_KEY);
        return ownerName.isEmpty() ? StatCollector.translateToLocalFormatted(NAMEPLATE_FALLBACK_KEY, entityName)
            : StatCollector.translateToLocalFormatted(NAMEPLATE_KEY, ownerName, entityName);
    }

    @Override
    public boolean hasCustomNameTag() {
        return !NO_OWNER.equals(getSpellOwnerId());
    }

    @Override
    public void setDead() {
        if (worldObj != null && !worldObj.isRemote) {
            EntityPlayer owner = findOnlineOwner();
            if (owner != null) {
                PlayerSpellData.getOrCreate(owner)
                    .clearActiveSpiritWolfId(getUniqueID());
            }
        }
        super.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setString(OWNER_NAME_KEY, ownerName);
        compound.setFloat(ATTACK_DAMAGE_KEY, spellAttackDamage);
        compound.setDouble(MAX_HEALTH_KEY, spellMaxHealth);
        compound.setInteger(DISPEL_TIMER_KEY, getDispelTimer());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        ownerName = compound.getString(OWNER_NAME_KEY);
        float attack = compound.getFloat(ATTACK_DAMAGE_KEY);
        double health = compound.getDouble(MAX_HEALTH_KEY);
        spellAttackDamage = isPositiveFinite(attack) ? attack : BASE_ATTACK_DAMAGE;
        spellMaxHealth = isPositiveFinite(health) ? health : BASE_MAX_HEALTH;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(spellMaxHealth);
        dataWatcher.updateObject(
            DISPEL_TIMER_WATCHER,
            Integer.valueOf(MathHelper.clamp_int(compound.getInteger(DISPEL_TIMER_KEY), 0, DISPEL_TICKS)));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, ownerName);
        buffer.writeFloat(spellAttackDamage);
        buffer.writeDouble(spellMaxHealth);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerName = ByteBufUtils.readUTF8String(buffer);
        spellAttackDamage = buffer.readFloat();
        spellMaxHealth = buffer.readDouble();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(spellMaxHealth);
    }

    float getSpellAttackDamage() {
        return spellAttackDamage;
    }

    private void applySpellStats(double potency) {
        if (!isPositiveFinite(potency)) {
            throw new IllegalArgumentException("potency must be positive and finite");
        }
        double healthMultiplier = 1 + 1.5 * (potency - 1);
        if (!isPositiveFinite(healthMultiplier)) {
            throw new IllegalArgumentException("potency produces a non-positive health multiplier");
        }
        spellAttackDamage = (float) (BASE_ATTACK_DAMAGE * potency);
        spellMaxHealth = BASE_MAX_HEALTH * healthMultiplier;
        if (!isPositiveFinite(spellAttackDamage) || !isPositiveFinite(spellMaxHealth)
            || spellMaxHealth > Float.MAX_VALUE) {
            throw new IllegalArgumentException("potency produces invalid spirit wolf attributes");
        }
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(spellMaxHealth);
    }

    private void configureTasks() {
        tasks.taskEntries.clear();
        targetTasks.taskEntries.clear();
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(2, aiSit);
        tasks.addTask(3, new EntityAILeapAtTarget(this, 0.4F));
        tasks.addTask(4, new EntityAIAttackOnCollide(this, 1, true));
        tasks.addTask(5, new EntityAIFollowOwner(this, 1, 10, 2));
        tasks.addTask(7, new EntityAIWander(this, 1));
        tasks.addTask(9, new EntityAIWatchClosest(this, EntityPlayer.class, 8));
        tasks.addTask(9, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        targetTasks.addTask(3, new EntityAIHurtByTarget(this, true));
    }

    private void dismissIfNoLongerActive() {
        EntityPlayer owner = findOnlineOwner();
        if (owner == null) {
            return;
        }
        UUID activeWolf = PlayerSpellData.getOrCreate(owner)
            .getActiveSpiritWolfId();
        if (!getUniqueID().equals(activeWolf)) {
            startDismissal(true);
        }
    }

    private EntityPlayer findOnlineOwner() {
        EntityLivingBase localOwner = getLoadedOwner();
        if (localOwner instanceof EntityPlayer player) {
            return player;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.getConfigurationManager() == null) {
            return null;
        }
        UUID ownerId = getSpellOwnerId();
        for (Object loaded : server.getConfigurationManager().playerEntityList) {
            if (loaded instanceof EntityPlayerMP player && ownerId.equals(player.getUniqueID())) {
                return player;
            }
        }
        return null;
    }

    private OwnerIdentity getOwnerIdentity() {
        Entity owner = getSpellOwnerEntity();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private EntityLivingBase getLoadedOwner() {
        return worldObj == null ? null : getOwner();
    }

    private static boolean isPositiveFinite(double value) {
        return value > 0 && Double.isFinite(value);
    }
}
