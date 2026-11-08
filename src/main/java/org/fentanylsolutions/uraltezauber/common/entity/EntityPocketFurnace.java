package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.item.ItemStackConfigMatcher;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.PocketFurnaceStats;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import io.netty.buffer.ByteBuf;

/** Finite-capacity construct which visibly smelts dropped items inside its circle. */
public final class EntityPocketFurnace extends EntityMagicConstruct {

    private static final String EFFECT_RADIUS_KEY = "effectRadius";
    private static final String CAPACITY_KEY = "capacity";
    private static final String COOK_TIME_KEY = "cookTime";
    private static final String COOK_PROGRESS_KEY = "cookProgress";
    private static final String ACTIVE_ITEM_MOST_KEY = "activeItemMost";
    private static final String ACTIVE_ITEM_LEAST_KEY = "activeItemLeast";
    private static final int COOKING_WATCHER = 20;
    private static final int CAPACITY_WATCHER = 21;
    private static final byte COMPLETION_STATUS = 42;
    private static final String FALLBACK_COOK_SOUND = "uraltezauber:entity.pocket_furnace.cook";
    private static final String COMPLETE_SOUND = "uraltezauber:entity.pocket_furnace.complete";
    private static final float HEIGHT = 0.35F;
    private static final double ITEM_HEIGHT = 0.85;
    private static final int COOK_SOUND_INTERVAL = 30;

    private double effectRadius = 0.75;
    private int remainingCapacity = 5;
    private int cookTime = 60;
    private int cookProgress;
    private UUID activeItemId;
    private float previousVisualRotation;
    private float visualRotation;

    public EntityPocketFurnace(World world) {
        super(world);
        updateSize();
    }

    public EntityPocketFurnace(World world, OwnerIdentity owner, double x, double y, double z,
        PocketFurnaceStats stats) {
        this(world);
        initializeConstruct(owner, stats.getLifetime());
        setStats(stats);
        setPosition(x, y, z);
    }

    EntityPocketFurnace(World world, OwnerIdentity owner, int lifetime, double effectRadius, int capacity, int cookTime,
        int cookProgress, UUID activeItemId) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectRadius = requirePositiveFinite(effectRadius, EFFECT_RADIUS_KEY);
        this.remainingCapacity = requirePositive(capacity, CAPACITY_KEY);
        this.cookTime = requirePositive(cookTime, COOK_TIME_KEY);
        this.cookProgress = requireProgress(cookProgress, cookTime);
        this.activeItemId = activeItemId;
        updateWatchers();
        updateSize();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(COOKING_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(CAPACITY_WATCHER, Integer.valueOf(5));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (worldObj.isRemote) {
            previousVisualRotation = visualRotation;
            visualRotation += isCooking() ? 2.2F : 0.8F;
            UralteZauber.proxy.spawnPocketFurnaceAmbient(this);
        } else {
            if ((ticksExisted == 1 || ticksExisted % 20 == 0)
                && !ActiveConstructs.claimOrValidate(this, ConstructType.POCKET_FURNACE)) {
                despawn();
                return;
            }
            updateCooking();
        }
    }

    private void updateCooking() {
        if (remainingCapacity <= 0) {
            despawn();
            return;
        }
        int blockX = MathHelper.floor_double(posX);
        int blockY = MathHelper.floor_double(posY - 0.01);
        int blockZ = MathHelper.floor_double(posZ);
        if (!SpellProtections.canEditBlock(getOwnerIdentity(), worldObj, blockX, blockY, blockZ)) {
            resetCooking();
            return;
        }
        EntityItem item = findCookingItem();
        if (item == null) {
            resetCooking();
            return;
        }
        UUID itemId = item.getUniqueID();
        if (!itemId.equals(activeItemId)) {
            activeItemId = itemId;
            cookProgress = 0;
        }
        setCooking(true);
        cookProgress++;
        if (cookProgress % COOK_SOUND_INTERVAL == 0) {
            playSound(
                EtFuturumAssets.soundOrFallback(EtFuturumAssets.FURNACE_FIRE_CRACKLE, FALLBACK_COOK_SOUND),
                0.35F,
                0.9F + rand.nextFloat() * 0.2F);
        }
        if (cookProgress < cookTime) {
            return;
        }
        if (!completeBatch(item)) {
            if (activeItemId != null) {
                cookProgress = Math.max(0, cookTime - 1);
            }
            return;
        }
        playSound(COMPLETE_SOUND, 0.8F, 0.9F + rand.nextFloat() * 0.2F);
        worldObj.setEntityState(this, COMPLETION_STATUS);
        resetCooking();
        if (remainingCapacity <= 0) {
            despawn();
        }
    }

    @SuppressWarnings("unchecked")
    private EntityItem findCookingItem() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - effectRadius,
            posY - 0.1,
            posZ - effectRadius,
            posX + effectRadius,
            posY + ITEM_HEIGHT,
            posZ + effectRadius);
        List<EntityItem> items = worldObj.getEntitiesWithinAABB(EntityItem.class, area);
        EntityItem closest = null;
        double closestDistance = Double.MAX_VALUE;
        double radiusSquared = effectRadius * effectRadius;
        for (EntityItem item : items) {
            double x = item.posX - posX;
            double z = item.posZ - posZ;
            if (item.isDead || !item.onGround || x * x + z * z > radiusSquared || !canSmelt(item.getEntityItem())) {
                continue;
            }
            if (item.getUniqueID()
                .equals(activeItemId)) {
                return item;
            }
            double distance = getDistanceSqToEntity(item);
            if (distance < closestDistance) {
                closest = item;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private boolean completeBatch(EntityItem item) {
        if (item.isDead || !canSmelt(item.getEntityItem())) {
            resetCooking();
            return false;
        }
        ItemStack input = item.getEntityItem();
        ItemStack recipeResult = FurnaceRecipes.smelting()
            .getSmeltingResult(input);
        int inputCount = Math.min(input.stackSize, remainingCapacity);
        if (inputCount <= 0 || recipeResult == null || recipeResult.stackSize <= 0) {
            resetCooking();
            return false;
        }
        List<ItemStack> outputStacks = createOutputStacks(recipeResult, inputCount);
        List<EntityItem> spawnedOutputs = new ArrayList<>(outputStacks.size());
        for (ItemStack outputStack : outputStacks) {
            EntityItem output = new EntityItem(
                worldObj,
                item.posX + (rand.nextDouble() - 0.5) * 0.15,
                item.posY + 0.15,
                item.posZ + (rand.nextDouble() - 0.5) * 0.15,
                outputStack);
            output.delayBeforeCanPickup = 10;
            output.motionX = (rand.nextDouble() - 0.5) * 0.05;
            output.motionY = 0.12;
            output.motionZ = (rand.nextDouble() - 0.5) * 0.05;
            if (!worldObj.spawnEntityInWorld(output)) {
                for (EntityItem spawned : spawnedOutputs) {
                    spawned.setDead();
                }
                return false;
            }
            spawnedOutputs.add(output);
        }
        input.stackSize -= inputCount;
        if (input.stackSize <= 0) {
            item.setDead();
        } else {
            item.setEntityItemStack(input);
        }
        remainingCapacity -= inputCount;
        dataWatcher.updateObject(CAPACITY_WATCHER, Integer.valueOf(remainingCapacity));
        return true;
    }

    public static List<ItemStack> createOutputStacks(ItemStack recipeResult, int inputCount) {
        if (recipeResult == null || recipeResult.stackSize <= 0 || inputCount <= 0) {
            throw new IllegalArgumentException("recipe result and input count must be positive");
        }
        long total = (long) recipeResult.stackSize * inputCount;
        if (total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("smelting output is too large");
        }
        int maximumStackSize = Math.max(1, recipeResult.getMaxStackSize());
        List<ItemStack> outputs = new ArrayList<>((int) ((total + maximumStackSize - 1) / maximumStackSize));
        while (total > 0) {
            ItemStack output = recipeResult.copy();
            output.stackSize = (int) Math.min(total, maximumStackSize);
            outputs.add(output);
            total -= output.stackSize;
        }
        return outputs;
    }

    /**
     * Whether a Pocket Furnace smelts the stack: it has a furnace recipe and isn't a tool, weapon, armour or
     * blacklisted.
     */
    public static boolean canSmelt(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0
            || stack.getItem() == null
            || stack.getItem() instanceof ItemTool
            || stack.getItem() instanceof ItemSword
            || stack.getItem() instanceof ItemArmor
            || ItemStackConfigMatcher.matches(stack, GameplayConfig.pocketFurnaceItemBlacklist)) {
            return false;
        }
        ItemStack result = FurnaceRecipes.smelting()
            .getSmeltingResult(stack);
        return result != null && result.stackSize > 0;
    }

    private void resetCooking() {
        activeItemId = null;
        cookProgress = 0;
        setCooking(false);
    }

    private void setCooking(boolean cooking) {
        dataWatcher.updateObject(COOKING_WATCHER, Byte.valueOf((byte) (cooking ? 1 : 0)));
    }

    public boolean isCooking() {
        return dataWatcher.getWatchableObjectByte(COOKING_WATCHER) != 0;
    }

    public int getRemainingCapacity() {
        return worldObj != null && worldObj.isRemote ? dataWatcher.getWatchableObjectInt(CAPACITY_WATCHER)
            : remainingCapacity;
    }

    public double getEffectRadius() {
        return effectRadius;
    }

    public int getCookTime() {
        return cookTime;
    }

    public int getCookProgress() {
        return cookProgress;
    }

    public UUID getActiveItemId() {
        return activeItemId;
    }

    public float getVisualRotation(float partialTicks) {
        return previousVisualRotation + (visualRotation - previousVisualRotation) * partialTicks;
    }

    @Override
    public boolean isWandDispellable() {
        return true;
    }

    @Override
    public void despawn() {
        if (worldObj != null && !worldObj.isRemote) {
            ActiveConstructs.release(this, ConstructType.POCKET_FURNACE);
        }
        super.despawn();
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == COMPLETION_STATUS) {
            UralteZauber.proxy.spawnPocketFurnaceCompletion(this);
            return;
        }
        super.handleHealthUpdate(status);
    }

    private void setStats(PocketFurnaceStats stats) {
        effectRadius = requirePositiveFinite(stats.getEffectRadius(), EFFECT_RADIUS_KEY);
        remainingCapacity = requirePositive(stats.getCapacity(), CAPACITY_KEY);
        cookTime = requirePositive(stats.getCookTime(), COOK_TIME_KEY);
        updateWatchers();
        updateSize();
    }

    private void updateWatchers() {
        dataWatcher.updateObject(COOKING_WATCHER, Byte.valueOf((byte) (activeItemId == null ? 0 : 1)));
        dataWatcher.updateObject(CAPACITY_WATCHER, Integer.valueOf(remainingCapacity));
    }

    private void updateSize() {
        setSize((float) (effectRadius * 2), HEIGHT);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setDouble(EFFECT_RADIUS_KEY, effectRadius);
        compound.setInteger(CAPACITY_KEY, remainingCapacity);
        compound.setInteger(COOK_TIME_KEY, cookTime);
        compound.setInteger(COOK_PROGRESS_KEY, cookProgress);
        if (activeItemId != null) {
            compound.setLong(ACTIVE_ITEM_MOST_KEY, activeItemId.getMostSignificantBits());
            compound.setLong(ACTIVE_ITEM_LEAST_KEY, activeItemId.getLeastSignificantBits());
        }
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectRadius = requirePositiveFinite(compound.getDouble(EFFECT_RADIUS_KEY), EFFECT_RADIUS_KEY);
        remainingCapacity = requireNonNegative(compound.getInteger(CAPACITY_KEY), CAPACITY_KEY);
        cookTime = requirePositive(compound.getInteger(COOK_TIME_KEY), COOK_TIME_KEY);
        cookProgress = requireProgress(compound.getInteger(COOK_PROGRESS_KEY), cookTime);
        activeItemId = readActiveItemId(compound);
        updateWatchers();
        updateSize();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeDouble(effectRadius);
        buffer.writeInt(remainingCapacity);
        buffer.writeInt(cookTime);
        buffer.writeInt(cookProgress);
        buffer.writeBoolean(activeItemId != null);
        if (activeItemId != null) {
            buffer.writeLong(activeItemId.getMostSignificantBits());
            buffer.writeLong(activeItemId.getLeastSignificantBits());
        }
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        effectRadius = requirePositiveFinite(buffer.readDouble(), EFFECT_RADIUS_KEY);
        remainingCapacity = requireNonNegative(buffer.readInt(), CAPACITY_KEY);
        cookTime = requirePositive(buffer.readInt(), COOK_TIME_KEY);
        cookProgress = requireProgress(buffer.readInt(), cookTime);
        activeItemId = buffer.readBoolean() ? new UUID(buffer.readLong(), buffer.readLong()) : null;
        updateWatchers();
        updateSize();
    }

    private static UUID readActiveItemId(NBTTagCompound compound) {
        if (!compound.hasKey(ACTIVE_ITEM_MOST_KEY) || !compound.hasKey(ACTIVE_ITEM_LEAST_KEY)) {
            return null;
        }
        return new UUID(compound.getLong(ACTIVE_ITEM_MOST_KEY), compound.getLong(ACTIVE_ITEM_LEAST_KEY));
    }

    private static double requirePositiveFinite(double value, String name) {
        if (value <= 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a positive finite number");
        }
        return value;
    }

    private static int requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        return value;
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }

    private static int requireProgress(int value, int cookTime) {
        if (value < 0 || value >= cookTime) {
            throw new IllegalArgumentException(COOK_PROGRESS_KEY + " must be between zero and cook time");
        }
        return value;
    }
}
