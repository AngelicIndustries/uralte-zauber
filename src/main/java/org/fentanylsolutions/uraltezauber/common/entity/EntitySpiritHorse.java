package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Owner-bound spectral mount used by Summon Spirit Horse. */
public final class EntitySpiritHorse extends EntityHorse implements IEntityAdditionalSpawnData {

    public static final int DISPEL_TICKS = 10;
    public static final int UNMOUNTED_LIFETIME_TICKS = 200;

    private static final UUID NO_OWNER = new UUID(0, 0);
    private static final int DISPEL_TIMER_WATCHER = 23;
    private static final String JUMP_STRENGTH_ATTRIBUTE = "horse.jumpStrength";
    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.spirit_horse.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final String VANISH_SOUND = UralteZauber.MODID + ":entity.spirit_horse.vanish";
    private static final String OWNER_NAME_KEY = "uralteZauberOwnerName";
    private static final String MOVEMENT_SPEED_KEY = "uralteZauberMovementSpeed";
    private static final String JUMP_STRENGTH_KEY = "uralteZauberJumpStrength";
    private static final String DISPEL_TIMER_KEY = "uralteZauberDispelTimer";
    private static final double BASE_MOVEMENT_SPEED = 0.22499999403953552;
    private static final double BASE_JUMP_STRENGTH = 0.7;
    private static final double BASE_MAX_HEALTH = 24;

    private String ownerName = "";
    private double spellMovementSpeed = BASE_MOVEMENT_SPEED;
    private double spellJumpStrength = BASE_JUMP_STRENGTH;
    private int idleTicks;

    public EntitySpiritHorse(World world) {
        super(world);
        experienceValue = 0;
    }

    public EntitySpiritHorse(World world, EntityPlayer owner, double potency) {
        this(world, owner.getUniqueID(), owner.getCommandSenderName(), potency);
    }

    EntitySpiritHorse(World world, UUID ownerId, String ownerName, double potency) {
        this(world);
        Objects.requireNonNull(ownerId, "ownerId");
        this.ownerName = Objects.requireNonNull(ownerName, "ownerName");
        func_152120_b(ownerId.toString());
        setHorseTamed(true);
        setHorseSaddled(true);
        applySpellStats(potency);
        setHealth(getMaxHealth());
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DISPEL_TIMER_WATCHER, Integer.valueOf(0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(BASE_MAX_HEALTH);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (worldObj.isRemote) {
            if (ticksExisted == 1) {
                UralteZauber.proxy.spawnSpiritHorseAppearance(this);
            }
            UralteZauber.proxy.spawnSpiritHorseAmbientParticle(this);
            return;
        }

        int timer = getDispelTimer();
        if (timer > 0) {
            if (timer >= DISPEL_TICKS) {
                setDead();
            } else {
                dataWatcher.updateObject(DISPEL_TIMER_WATCHER, Integer.valueOf(timer + 1));
            }
            return;
        }

        if (riddenByEntity == null) {
            idleTicks++;
        } else {
            idleTicks = 0;
        }
        if (idleTicks > UNMOUNTED_LIFETIME_TICKS) {
            startDismissal(true);
        }
    }

    @Override
    public boolean interact(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (isOwner(player) && player.isSneaking() && held != null && held.getItem() instanceof WandItem) {
            if (ticksExisted > 20 && !worldObj.isRemote) {
                startDismissal(true);
            }
            return true;
        }
        return super.interact(player);
    }

    @Override
    public void openGUI(EntityPlayer player) {}

    @Override
    public void setEating(boolean eating) {
        // Spectral mounts do not graze. Routing every haystack-state write to
        // false also sanitizes vanilla horse NBT that happens to contain it.
        super.setEating(false);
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
    public int getTotalArmorValue() {
        return 0;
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
    public void dropChestItems() {}

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    public UUID getSpellOwnerId() {
        try {
            String ownerId = func_152119_ch();
            return ownerId == null || ownerId.isEmpty() ? NO_OWNER : UUID.fromString(ownerId);
        } catch (IllegalArgumentException ignored) {
            return NO_OWNER;
        }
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
        return ownerName == null || ownerName.isEmpty()
            ? StatCollector.translateToLocalFormatted(NAMEPLATE_FALLBACK_KEY, entityName)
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
                    .clearActiveSpiritHorseId(getUniqueID());
            }
        }
        super.setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setString(OWNER_NAME_KEY, ownerName);
        compound.setDouble(MOVEMENT_SPEED_KEY, spellMovementSpeed);
        compound.setDouble(JUMP_STRENGTH_KEY, spellJumpStrength);
        compound.setInteger(DISPEL_TIMER_KEY, getDispelTimer());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        ownerName = compound.getString(OWNER_NAME_KEY);
        double movementSpeed = compound.getDouble(MOVEMENT_SPEED_KEY);
        double jumpStrength = compound.getDouble(JUMP_STRENGTH_KEY);
        applyStoredStats(movementSpeed, jumpStrength);
        dataWatcher.updateObject(
            DISPEL_TIMER_WATCHER,
            Integer.valueOf(MathHelper.clamp_int(compound.getInteger(DISPEL_TIMER_KEY), 0, DISPEL_TICKS)));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        ByteBufUtils.writeUTF8String(buffer, ownerName);
        buffer.writeDouble(spellMovementSpeed);
        buffer.writeDouble(spellJumpStrength);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerName = ByteBufUtils.readUTF8String(buffer);
        applyStoredStats(buffer.readDouble(), buffer.readDouble());
    }

    double getSpellMovementSpeed() {
        return spellMovementSpeed;
    }

    double getSpellJumpStrength() {
        return spellJumpStrength;
    }

    private void applySpellStats(double potency) {
        if (!(potency > 0) || !Double.isFinite(potency)) {
            throw new IllegalArgumentException("potency must be positive and finite");
        }
        double movementSpeed = BASE_MOVEMENT_SPEED * potency;
        double amplifiedPotency = 1 + (potency - 1) * 0.25;
        double jumpStrength = BASE_JUMP_STRENGTH * amplifiedPotency;
        if (!isPositiveFinite(movementSpeed) || !isPositiveFinite(jumpStrength)) {
            throw new IllegalArgumentException("potency produces invalid spirit horse attributes");
        }
        applyStoredStats(movementSpeed, jumpStrength);
    }

    private void applyStoredStats(double movementSpeed, double jumpStrength) {
        spellMovementSpeed = isPositiveFinite(movementSpeed) ? movementSpeed : BASE_MOVEMENT_SPEED;
        spellJumpStrength = isPositiveFinite(jumpStrength) ? jumpStrength : BASE_JUMP_STRENGTH;
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(BASE_MAX_HEALTH);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(spellMovementSpeed);
        IAttributeInstance jumpAttribute = getAttributeMap().getAttributeInstanceByName(JUMP_STRENGTH_ATTRIBUTE);
        if (jumpAttribute == null) {
            throw new IllegalStateException("Vanilla horse jump-strength attribute is unavailable");
        }
        jumpAttribute.setBaseValue(spellJumpStrength);
    }

    private boolean isOwner(EntityPlayer player) {
        return player != null && player.getUniqueID()
            .equals(getSpellOwnerId());
    }

    private EntityLivingBase getLoadedOwner() {
        if (worldObj == null) {
            return null;
        }
        UUID ownerId = getSpellOwnerId();
        return NO_OWNER.equals(ownerId) ? null : worldObj.func_152378_a(ownerId);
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

    private static boolean isPositiveFinite(double value) {
        return value > 0 && Double.isFinite(value);
    }
}
