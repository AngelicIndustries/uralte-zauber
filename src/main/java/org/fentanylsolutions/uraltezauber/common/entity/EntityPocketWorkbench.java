package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.compat.hand.CastingHand;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.network.ByteBufUtils;
import io.netty.buffer.ByteBuf;

/**
 * An owned, in-world 3x3 crafting grid inspired by Translocators' 1.7.10 grid.
 * Ingredients and result previews are server-owned data-watcher values, so no
 * client can invent a recipe result or remotely mutate the construct.
 */
public final class EntityPocketWorkbench extends EntityMagicConstruct {

    public static final int SLOT_COUNT = 9;
    public static final double GRID_SIZE = 1.2;
    public static final double CELL_SIZE = GRID_SIZE / 3;
    public static final double GRID_HEIGHT = 0.18;

    private static final int FIRST_INGREDIENT_WATCHER = 20;
    private static final int RESULT_WATCHER = FIRST_INGREDIENT_WATCHER + SLOT_COUNT;
    private static final int ROTATION_WATCHER = RESULT_WATCHER + 1;
    private static final String ITEMS_KEY = "items";
    private static final String SLOT_KEY = "slot";
    private static final String ROTATION_KEY = "rotation";
    private static final double MAX_INTERACTION_DISTANCE_SQUARED = 36;
    private static final double RESULT_INTERACTION_HEIGHT = 1.04;
    private static final double RESULT_INTERACTION_RADIUS = 0.36;
    private static final float WIDTH = 1.55F;
    private static final float HEIGHT = 1.2F;

    private boolean contentsReturned;

    public EntityPocketWorkbench(World world) {
        super(world);
        noClip = true;
        setSize(WIDTH, HEIGHT);
    }

    public EntityPocketWorkbench(World world, OwnerIdentity owner, double x, double y, double z, int rotation) {
        this(world);
        initializeConstruct(owner, PERMANENT);
        setGridRotation(rotation);
        setPosition(x, y, z);
    }

    EntityPocketWorkbench(World world, OwnerIdentity owner, int rotation, ItemStack[] ingredients) {
        this(world);
        initializeConstruct(owner, PERMANENT);
        setGridRotation(rotation);
        if (ingredients == null || ingredients.length != SLOT_COUNT) {
            throw new IllegalArgumentException("Pocket workbench requires exactly nine ingredient slots");
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            setIngredientRaw(slot, ingredients[slot]);
        }
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            dataWatcher.addObjectByDataType(FIRST_INGREDIENT_WATCHER + slot, 5);
        }
        dataWatcher.addObjectByDataType(RESULT_WATCHER, 5);
        dataWatcher.addObject(ROTATION_WATCHER, Byte.valueOf((byte) 0));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!isDead && !worldObj.isRemote && (ticksExisted == 1 || ticksExisted % 20 == 0)) {
            if (!ActiveConstructs.claimOrValidate(this, ConstructType.POCKET_WORKBENCH)) {
                despawn();
                return;
            }
            int x = MathHelper.floor_double(posX);
            int y = MathHelper.floor_double(posY - 0.01);
            int z = MathHelper.floor_double(posZ);
            if (!worldObj.isSideSolid(x, y, z, ForgeDirection.UP)) {
                despawn();
            }
        }
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        if (tryDismiss(player)) {
            return true;
        }
        if (player.isSneaking() || getDistanceSqToEntity(player) > MAX_INTERACTION_DISTANCE_SQUARED) {
            return true;
        }
        if (!worldObj.isRemote) {
            if (targetsResult(player)) {
                craft(player);
            } else {
                int slot = targetedSlot(player);
                if (slot >= 0) {
                    activateSlot(slot, player);
                }
            }
            player.swingItem();
        }
        return true;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!(attacker instanceof EntityPlayer player)
            || getDistanceSqToEntity(player) > MAX_INTERACTION_DISTANCE_SQUARED) {
            return false;
        }
        if (tryDismiss(player)) {
            return true;
        }
        if (!worldObj.isRemote) {
            craft(player);
        }
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public float getCollisionBorderSize() {
        return 0.12F;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean isWandDispellable() {
        return true;
    }

    @Override
    public void despawn() {
        if (worldObj != null && !worldObj.isRemote) {
            ActiveConstructs.release(this, ConstructType.POCKET_WORKBENCH);
            returnContents();
            playSound("uraltezauber:spell.pocket_workbench", 0.65F, 0.75F);
        }
        super.despawn();
    }

    public ItemStack getIngredient(int slot) {
        requireSlot(slot);
        return dataWatcher.getWatchableObjectItemStack(FIRST_INGREDIENT_WATCHER + slot);
    }

    public ItemStack getResult() {
        return dataWatcher.getWatchableObjectItemStack(RESULT_WATCHER);
    }

    public int getGridRotation() {
        return dataWatcher.getWatchableObjectByte(ROTATION_WATCHER) & 3;
    }

    private boolean tryDismiss(EntityPlayer player) {
        if (!player.isSneaking() || !getSpellOwnerId().equals(player.getUniqueID())) {
            return false;
        }
        if (!worldObj.isRemote) {
            despawn();
        }
        return true;
    }

    private void activateSlot(int slot, EntityPlayer player) {
        CastingHand hand = PlayerHandCompat.getActiveHand(player);
        ItemStack held = PlayerHandCompat.getItem(player, hand);
        ItemStack stored = getIngredient(slot);
        if (held == null) {
            if (stored != null) {
                setIngredientRaw(slot, null);
                giveOrDrop(stored, player);
            }
        } else if (!sameIngredient(held, stored)) {
            ItemStack inserted = held.copy();
            inserted.stackSize = 1;
            if (!consumeOneHeldItem(player, hand, held)) {
                return;
            }
            setIngredientRaw(slot, inserted);
            if (stored != null) {
                giveOrDrop(stored, player);
            }
        } else {
            return;
        }
        refreshResult();
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        playSound("random.pop", 0.25F, 1.3F);
    }

    private static boolean consumeOneHeldItem(EntityPlayer player, CastingHand hand, ItemStack held) {
        int slot = PlayerHandCompat.getSlot(player, hand);
        if (slot >= 0) {
            ItemStack inventoryStack = player.inventory.getStackInSlot(slot);
            if (inventoryStack == held || sameIngredient(inventoryStack, held)) {
                return player.inventory.decrStackSize(slot, 1) != null;
            }
        }
        held.stackSize--;
        if (held.stackSize <= 0) {
            PlayerHandCompat.setItem(player, hand, null);
        }
        return true;
    }

    private boolean craft(EntityPlayer player) {
        MatchedRecipe match = findMatchingRecipe();
        if (match == null) {
            return false;
        }
        ItemStack crafted = match.result.copy();
        giveOrDrop(crafted, player);
        FMLCommonHandler.instance()
            .firePlayerCraftingEvent(player, crafted, match.matrix);
        crafted.onCrafting(worldObj, player, crafted.stackSize);

        consumeIngredients();
        refreshResult();
        player.inventory.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        player.swingItem();
        playSound("uraltezauber:block.arcane_workbench.bind_spell", 0.45F, 1.35F);
        return true;
    }

    int consumeIngredients() {
        int consumed = 0;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack ingredient = getIngredient(slot);
            if (ingredient == null) {
                continue;
            }
            consumed++;
            ItemStack container = null;
            if (ingredient.getItem()
                .hasContainerItem(ingredient)) {
                container = ingredient.getItem()
                    .getContainerItem(ingredient);
                if (container != null && container.isItemStackDamageable()
                    && container.getItemDamage() > container.getMaxDamage()) {
                    container = null;
                }
            }
            setIngredientRaw(slot, container);
        }
        return consumed;
    }

    private MatchedRecipe findMatchingRecipe() {
        InventoryCrafting matrix = createMatrix();
        for (int rotation = 0; rotation < 4; rotation++) {
            ItemStack result = CraftingManager.getInstance()
                .findMatchingRecipe(matrix, worldObj);
            if (result != null) {
                return new MatchedRecipe(matrix, result);
            }
            rotateMatrix(matrix);
        }
        return null;
    }

    private InventoryCrafting createMatrix() {
        InventoryCrafting matrix = new InventoryCrafting(new CraftingContainer(), 3, 3);
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack ingredient = getIngredient(slot);
            matrix.setInventorySlotContents(slot, ingredient == null ? null : ingredient.copy());
        }
        return matrix;
    }

    private void refreshResult() {
        MatchedRecipe match = findMatchingRecipe();
        dataWatcher.updateObject(RESULT_WATCHER, match == null ? null : match.result.copy());
    }

    private void setIngredientRaw(int slot, ItemStack stack) {
        requireSlot(slot);
        ItemStack copy = stack == null ? null : stack.copy();
        if (copy != null) {
            copy.stackSize = 1;
        }
        dataWatcher.updateObject(FIRST_INGREDIENT_WATCHER + slot, copy);
    }

    private void setGridRotation(int rotation) {
        dataWatcher.updateObject(ROTATION_WATCHER, Byte.valueOf((byte) Math.floorMod(rotation, 4)));
    }

    private int targetedSlot(EntityPlayer player) {
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1);
        if (Math.abs(look.yCoord) < 1.0E-5) {
            return -1;
        }
        double distance = (posY + GRID_HEIGHT - eye.yCoord) / look.yCoord;
        if (distance < 0 || distance * distance > MAX_INTERACTION_DISTANCE_SQUARED) {
            return -1;
        }
        double worldX = eye.xCoord + look.xCoord * distance - posX;
        double worldZ = eye.zCoord + look.zCoord * distance - posZ;
        return slotAt(worldX, worldZ, getGridRotation());
    }

    private boolean targetsResult(EntityPlayer player) {
        if (getResult() == null) {
            return false;
        }
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
        Vec3 look = player.getLook(1);
        Vec3 end = eye.addVector(look.xCoord * 6, look.yCoord * 6, look.zCoord * 6);
        double centerY = posY + RESULT_INTERACTION_HEIGHT;
        AxisAlignedBB resultBounds = AxisAlignedBB.getBoundingBox(
            posX - RESULT_INTERACTION_RADIUS,
            centerY - RESULT_INTERACTION_RADIUS,
            posZ - RESULT_INTERACTION_RADIUS,
            posX + RESULT_INTERACTION_RADIUS,
            centerY + RESULT_INTERACTION_RADIUS,
            posZ + RESULT_INTERACTION_RADIUS);
        return resultBounds.isVecInside(eye) || resultBounds.calculateIntercept(eye, end) != null;
    }

    static int slotAt(double worldX, double worldZ, int rotation) {
        double localX;
        double localZ;
        switch (Math.floorMod(rotation, 4)) {
            case 1 -> {
                localX = -worldZ;
                localZ = worldX;
            }
            case 2 -> {
                localX = -worldX;
                localZ = -worldZ;
            }
            case 3 -> {
                localX = worldZ;
                localZ = -worldX;
            }
            default -> {
                localX = worldX;
                localZ = worldZ;
            }
        }
        double half = GRID_SIZE / 2;
        if (localX < -half || localX >= half || localZ < -half || localZ >= half) {
            return -1;
        }
        int column = (int) ((localX + half) / CELL_SIZE);
        int row = (int) ((localZ + half) / CELL_SIZE);
        return row * 3 + column;
    }

    static void rotateMatrix(InventoryCrafting matrix) {
        int[] perimeter = { 0, 1, 2, 5, 8, 7, 6, 3 };
        ItemStack[] arrangement = new ItemStack[SLOT_COUNT];
        arrangement[4] = matrix.getStackInSlot(4);
        for (int index = 0; index < perimeter.length; index++) {
            arrangement[perimeter[(index + 2) % perimeter.length]] = matrix.getStackInSlot(perimeter[index]);
        }
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            matrix.setInventorySlotContents(slot, arrangement[slot]);
        }
    }

    static boolean sameIngredient(ItemStack first, ItemStack second) {
        return first != null && second != null
            && first.isItemEqual(second)
            && ItemStack.areItemStackTagsEqual(first, second);
    }

    private void giveOrDrop(ItemStack stack, EntityPlayer player) {
        if (stack == null || stack.stackSize <= 0) {
            return;
        }
        ItemStack remaining = stack.copy();
        player.inventory.addItemStackToInventory(remaining);
        if (remaining.stackSize > 0) {
            drop(remaining);
        }
    }

    private void returnContents() {
        if (contentsReturned) {
            return;
        }
        contentsReturned = true;
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack ingredient = getIngredient(slot);
            if (ingredient != null) {
                drop(ingredient.copy());
                setIngredientRaw(slot, null);
            }
        }
        dataWatcher.updateObject(RESULT_WATCHER, null);
    }

    private void drop(ItemStack stack) {
        EntityItem item = new EntityItem(
            worldObj,
            posX + (rand.nextDouble() - 0.5) * 0.25,
            posY + 0.25,
            posZ + (rand.nextDouble() - 0.5) * 0.25,
            stack);
        item.delayBeforeCanPickup = 10;
        item.motionX = (rand.nextDouble() - 0.5) * 0.08;
        item.motionY = 0.12;
        item.motionZ = (rand.nextDouble() - 0.5) * 0.08;
        worldObj.spawnEntityInWorld(item);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setByte(ROTATION_KEY, (byte) getGridRotation());
        NBTTagList items = new NBTTagList();
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ItemStack ingredient = getIngredient(slot);
            if (ingredient != null) {
                NBTTagCompound item = new NBTTagCompound();
                item.setByte(SLOT_KEY, (byte) slot);
                ingredient.writeToNBT(item);
                items.appendTag(item);
            }
        }
        compound.setTag(ITEMS_KEY, items);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        setGridRotation(compound.getByte(ROTATION_KEY));
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            setIngredientRaw(slot, null);
        }
        NBTTagList items = compound.getTagList(ITEMS_KEY, NBT.TAG_COMPOUND);
        for (int index = 0; index < items.tagCount(); index++) {
            NBTTagCompound item = items.getCompoundTagAt(index);
            int slot = item.getByte(SLOT_KEY) & 255;
            if (slot < SLOT_COUNT) {
                setIngredientRaw(slot, ItemStack.loadItemStackFromNBT(item));
            }
        }
        if (worldObj != null && !worldObj.isRemote) {
            refreshResult();
        }
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeByte(getGridRotation());
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            ByteBufUtils.writeItemStack(buffer, getIngredient(slot));
        }
        ByteBufUtils.writeItemStack(buffer, getResult());
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        setGridRotation(buffer.readUnsignedByte());
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            setIngredientRaw(slot, ByteBufUtils.readItemStack(buffer));
        }
        dataWatcher.updateObject(RESULT_WATCHER, ByteBufUtils.readItemStack(buffer));
    }

    private static void requireSlot(int slot) {
        if (slot < 0 || slot >= SLOT_COUNT) {
            throw new IndexOutOfBoundsException("Pocket workbench slot: " + slot);
        }
    }

    private static final class CraftingContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }

    private static final class MatchedRecipe {

        private final InventoryCrafting matrix;
        private final ItemStack result;

        private MatchedRecipe(InventoryCrafting matrix, ItemStack result) {
            this.matrix = matrix;
            this.result = result;
        }
    }
}
