package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.mana.ManaRecharging;
import org.fentanylsolutions.uraltezauber.api.mana.ManaSourceItem;
import org.fentanylsolutions.uraltezauber.api.mana.ManaStorageItem;
import org.fentanylsolutions.uraltezauber.api.spell.SpellAvailability;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spellbook.SpellBookItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeItem;
import org.fentanylsolutions.uraltezauber.api.wand.WandUpgradeRegistry;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneTomeItem;
import org.fentanylsolutions.uraltezauber.api.workbench.ArcaneWorkbenchItem;
import org.fentanylsolutions.uraltezauber.api.workbench.ScrollBindingCosts;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandBindingResult.Status;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRechargeResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandRecharging;
import org.fentanylsolutions.uraltezauber.api.workbench.WandSpecialUpgradeResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandSpecialUpgrades;
import org.fentanylsolutions.uraltezauber.api.workbench.WandSpellBinding;
import org.fentanylsolutions.uraltezauber.api.workbench.WandTierUpgradeResult;
import org.fentanylsolutions.uraltezauber.api.workbench.WandTierUpgrades;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.gui.ArcaneWorkbenchGui;
import org.fentanylsolutions.uraltezauber.common.gui.ArcaneWorkbenchItemHandler;
import org.fentanylsolutions.uraltezauber.common.item.ItemArmourUpgrade;
import org.fentanylsolutions.uraltezauber.common.item.ItemBlankScroll;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpellScroll;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.player.SpellDiscovery;
import org.fentanylsolutions.uraltezauber.common.protection.BlockInteractions;
import org.fentanylsolutions.uraltezauber.common.recipe.ArmourUpgrades;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.wand.WandUpgradeEffects;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.PosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.ModularScreen;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public final class TileEntityArcaneWorkbench extends TileEntity implements IInventory, IGuiHolder<PosGuiData> {

    public static final int FIRST_BOOK_SLOT = 0;
    public static final int BOOK_SLOT_COUNT = 8;
    public static final int CRYSTAL_SLOT = 8;
    public static final int WAND_SLOT = 9;
    public static final int CENTER_SLOT = WAND_SLOT;
    public static final int UPGRADE_SLOT = 10;
    public static final int INVENTORY_SIZE = 11;

    private static final String ITEMS_TAG = "Items";
    private static final String SLOT_TAG = "Slot";

    private final ItemStack[] inventory = new ItemStack[INVENTORY_SIZE];
    private final ArcaneWorkbenchItemHandler itemHandler = new ArcaneWorkbenchItemHandler(this);
    private int renderTicks;

    @Override
    public ModularPanel buildUI(PosGuiData guiData, PanelSyncManager syncManager, UISettings settings) {
        return ArcaneWorkbenchGui.build(this, guiData, syncManager, settings);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModularScreen createScreen(PosGuiData guiData, ModularPanel mainPanel) {
        return ArcaneWorkbenchGui.createScreen(mainPanel);
    }

    public ArcaneWorkbenchItemHandler getItemHandler() {
        return itemHandler;
    }

    @Override
    public void updateEntity() {
        if (worldObj != null && worldObj.isRemote) {
            renderTicks++;
        } else if (WandUpgradeEffects.tickCondenser(worldObj, inventory[WAND_SLOT])) {
            markChanged();
        }
    }

    public int getRenderTicks() {
        return renderTicks;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound compound = new NBTTagCompound();
        writeToNBT(compound);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager network, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB
            .getBoundingBox(xCoord - 0.4, yCoord, zCoord - 0.4, xCoord + 1.4, yCoord + 2.25, zCoord + 1.4);
    }

    public WandBindingResult applySpellBooks(EntityPlayer player) {
        WandBindingResult accessFailure = validateServerAccess(player);
        if (accessFailure != null) {
            return accessFailure;
        }

        ItemStack wandStack = inventory[WAND_SLOT];
        int spellSlots = getSpellSlotCount(wandStack);
        if (spellSlots > BOOK_SLOT_COUNT) {
            return WandBindingResult.failure(Status.SLOT_COUNT_MISMATCH, -1, null);
        }
        List<ItemStack> books = new ArrayList<>(spellSlots);
        for (int slot = 0; slot < spellSlots; slot++) {
            books.add(inventory[FIRST_BOOK_SLOT + slot]);
        }
        WandBindingResult result = WandSpellBinding.apply(wandStack, books, SpellDataManager.current());
        if (result.isSuccess()) {
            markChanged();
        }
        return result;
    }

    /**
     * Mirrors the 1.12 workbench Apply action: bind spell books first, then
     * consume crystals to recharge the same wand.
     */
    public void applyWand(EntityPlayer player) {
        upgradeWand(player);
        applySpecialUpgrade(player);
        WandBindingResult bindingResult = applySpellBooks(player);
        if (bindingResult.getStatus() == Status.WRONG_SIDE || bindingResult.getStatus() == Status.ACCESS_DENIED) {
            return;
        }
        rechargeWand(player);
    }

    public WandTierUpgradeResult upgradeWand(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) {
            return WandTierUpgradeResult.failure(WandTierUpgradeResult.Status.WRONG_SIDE);
        }
        if (!canPlayerUse(player)) {
            return WandTierUpgradeResult.failure(WandTierUpgradeResult.Status.ACCESS_DENIED);
        }
        WandTierUpgradeResult result = WandTierUpgrades.upgrade(player, inventory[WAND_SLOT], inventory[UPGRADE_SLOT]);
        if (result.isSuccess()) {
            inventory[WAND_SLOT] = result.getUpgradedWand();
            if (inventory[UPGRADE_SLOT] != null && inventory[UPGRADE_SLOT].stackSize <= 0) {
                inventory[UPGRADE_SLOT] = null;
            }
            markChanged();
        }
        return result;
    }

    public WandSpecialUpgradeResult applySpecialUpgrade(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) {
            return WandSpecialUpgradeResult.failure(WandSpecialUpgradeResult.Status.WRONG_SIDE);
        }
        if (!canPlayerUse(player)) {
            return WandSpecialUpgradeResult.failure(WandSpecialUpgradeResult.Status.ACCESS_DENIED);
        }
        WandSpecialUpgradeResult result = WandSpecialUpgrades
            .apply(player, inventory[WAND_SLOT], inventory[UPGRADE_SLOT]);
        if (result.isSuccess()) {
            inventory[WAND_SLOT] = result.getUpgradedWand();
            if (inventory[UPGRADE_SLOT] != null && inventory[UPGRADE_SLOT].stackSize <= 0) {
                inventory[UPGRADE_SLOT] = null;
            }
            markChanged();
        }
        return result;
    }

    public void applyWorkbenchItem(EntityPlayer player) {
        if (inventory[CENTER_SLOT] == null) {
            return;
        }
        if (inventory[CENTER_SLOT].getItem() instanceof WandItem) {
            applyWand(player);
        } else if (inventory[CENTER_SLOT].getItem() instanceof ItemBlankScroll) {
            bindScroll(player);
        } else if (inventory[CENTER_SLOT].getItem() instanceof ItemWizardArmour) {
            upgradeArmour(player);
            rechargeItem(player);
        } else if (inventory[CENTER_SLOT].getItem() instanceof ArcaneWorkbenchItem
            && inventory[CENTER_SLOT].getItem() instanceof ManaStorageItem) {
                rechargeItem(player);
            }
    }

    public boolean upgradeArmour(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || !canPlayerUse(player)) return false;
        ItemStack result = ArmourUpgrades.apply(inventory[CENTER_SLOT], inventory[UPGRADE_SLOT]);
        if (result == null) return false;
        inventory[CENTER_SLOT] = result;
        if (inventory[UPGRADE_SLOT].stackSize <= 0) inventory[UPGRADE_SLOT] = null;
        markChanged();
        return true;
    }

    public WandRechargeResult rechargeItem(EntityPlayer player) {
        WandRechargeResult failure = validateRechargeServerAccess(player);
        if (failure != null) return failure;
        ItemStack target = inventory[CENTER_SLOT];
        if (target == null || !(target.getItem() instanceof ArcaneWorkbenchItem workbenchItem)
            || !workbenchItem.canPlaceInArcaneWorkbench(target))
            return WandRechargeResult.failure(WandRechargeResult.Status.INVALID_WAND);
        WandRechargeResult result = ManaRecharging.recharge(target, inventory[CRYSTAL_SLOT]);
        if (result.isSuccess()) {
            if (inventory[CRYSTAL_SLOT].stackSize <= 0) inventory[CRYSTAL_SLOT] = null;
            markChanged();
        }
        return result;
    }

    public boolean bindScroll(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote || !canPlayerUse(player)) {
            return false;
        }
        ItemStack blankScrolls = inventory[CENTER_SLOT];
        ItemStack bookStack = inventory[FIRST_BOOK_SLOT];
        ItemStack crystalStack = inventory[CRYSTAL_SLOT];
        if (blankScrolls == null || !(blankScrolls.getItem() instanceof ItemBlankScroll)
            || bookStack == null
            || !(bookStack.getItem() instanceof SpellBookItem spellBook)
            || crystalStack == null
            || !(crystalStack.getItem() instanceof ManaSourceItem manaSource)) {
            return false;
        }
        ResourceLocation spellId = spellBook.getSpellId(bookStack);
        SpellDefinition definition = spellId == null ? null
            : SpellDataManager.current()
                .get(spellId);
        if (definition == null || WandData.EMPTY_SPELL.equals(spellId)
            || !definition.isAvailableFrom(SpellAvailability.SCROLL)
            || !SpellDiscovery.isVisibleTo(player, spellId)) {
            return false;
        }

        int manaPerCrystal = manaSource.getManaValue(crystalStack);
        if (manaPerCrystal <= 0) {
            return false;
        }
        long totalCost = ScrollBindingCosts.totalMana(
            definition.getManaCost(),
            blankScrolls.stackSize,
            SpellCasting.isContinuousSpell(spellId),
            ItemSpellScroll.CASTING_TIME);
        int crystalsRequired = ScrollBindingCosts.sourceItemsRequired(totalCost, manaPerCrystal);
        if (crystalStack.stackSize < crystalsRequired) {
            return false;
        }

        ItemStack output = ModItems.SPELL_SCROLL.createStack(spellId);
        output.stackSize = blankScrolls.stackSize;
        inventory[CENTER_SLOT] = output;
        crystalStack.stackSize -= crystalsRequired;
        if (crystalStack.stackSize <= 0) {
            inventory[CRYSTAL_SLOT] = null;
        }
        markChanged();
        return true;
    }

    public WandBindingResult clearWand(EntityPlayer player) {
        WandBindingResult accessFailure = validateServerAccess(player);
        if (accessFailure != null) {
            return accessFailure;
        }
        WandBindingResult result = WandSpellBinding.clear(inventory[WAND_SLOT]);
        if (result.isSuccess()) {
            markChanged();
        }
        return result;
    }

    public WandRechargeResult rechargeWand(EntityPlayer player) {
        WandRechargeResult accessFailure = validateRechargeServerAccess(player);
        if (accessFailure != null) {
            return accessFailure;
        }
        WandRechargeResult result = WandRecharging.recharge(inventory[WAND_SLOT], inventory[CRYSTAL_SLOT]);
        if (result.isSuccess()) {
            if (inventory[CRYSTAL_SLOT].stackSize <= 0) {
                inventory[CRYSTAL_SLOT] = null;
            }
            markChanged();
        }
        return result;
    }

    /**
     * Returns books from slots which the current wand can no longer expose.
     * This follows the 1.12 container behavior and prevents inaccessible
     * persistent inventory entries when a wand is removed or loses slots.
     */
    public void returnInactiveBooks(EntityPlayer player) {
        if (player == null || worldObj == null || worldObj.isRemote || !canPlayerUse(player)) {
            return;
        }
        int activeSlots = Math.min(BOOK_SLOT_COUNT, getSpellSlotCount(inventory[WAND_SLOT]));
        boolean changed = false;
        for (int slot = activeSlots; slot < BOOK_SLOT_COUNT; slot++) {
            ItemStack book = inventory[FIRST_BOOK_SLOT + slot];
            if (book == null) {
                continue;
            }
            inventory[FIRST_BOOK_SLOT + slot] = null;
            if (!player.inventory.addItemStackToInventory(book) && book.stackSize > 0) {
                player.dropPlayerItemWithRandomChoice(book, false);
            }
            changed = true;
        }
        if (changed) {
            player.inventory.markDirty();
            markChanged();
        }
    }

    public boolean canPlayerUse(EntityPlayer player) {
        if (player == null || worldObj == null
            || worldObj.getTileEntity(xCoord, yCoord, zCoord) != this
            || player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) > 64.0) {
            return false;
        }
        return worldObj.isRemote || BlockInteractions.canInteract(player, worldObj, xCoord, yCoord, zCoord);
    }

    @Override
    public int getSizeInventory() {
        return INVENTORY_SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return isValidSlot(slot) ? inventory[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (!isValidSlot(slot) || inventory[slot] == null || amount <= 0) {
            return null;
        }
        ItemStack removed;
        if (inventory[slot].stackSize <= amount) {
            removed = inventory[slot];
            inventory[slot] = null;
        } else {
            removed = inventory[slot].splitStack(amount);
            if (inventory[slot].stackSize == 0) {
                inventory[slot] = null;
            }
        }
        markChanged();
        return removed;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        if (!isValidSlot(slot)) {
            return null;
        }
        ItemStack stack = inventory[slot];
        inventory[slot] = null;
        if (stack != null) {
            markChanged();
        }
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (!isValidSlot(slot)) {
            return;
        }
        if (stack != null && stack.stackSize <= 0) {
            stack = null;
        }
        inventory[slot] = stack;
        if (stack != null) {
            stack.stackSize = Math.min(stack.stackSize, Math.min(getSlotLimit(slot), stack.getMaxStackSize()));
        }
        markChanged();
    }

    @Override
    public String getInventoryName() {
        return "container.uraltezauber.arcane_workbench";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    public int getSlotLimit(int slot) {
        return slot == CRYSTAL_SLOT || slot == CENTER_SLOT ? getInventoryStackLimit() : 1;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return canPlayerUse(player);
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (!isValidSlot(slot) || stack == null || stack.stackSize <= 0) {
            return false;
        }
        if (slot >= FIRST_BOOK_SLOT && slot < FIRST_BOOK_SLOT + BOOK_SLOT_COUNT) {
            int spellSlots = getSpellSlotCount(inventory[CENTER_SLOT]);
            return stack.getItem() instanceof SpellBookItem && slot - FIRST_BOOK_SLOT < spellSlots;
        }
        if (slot == CENTER_SLOT) {
            return stack.getItem() instanceof ArcaneWorkbenchItem workbenchItem
                && workbenchItem.canPlaceInArcaneWorkbench(stack);
        }
        if (slot == CRYSTAL_SLOT) {
            return stack.getItem() instanceof ManaSourceItem source && source.getManaValue(stack) > 0;
        }
        if (stack.getItem() instanceof ArcaneTomeItem || stack.getItem() instanceof ItemArmourUpgrade) {
            return true;
        }
        return stack.getItem() instanceof WandUpgradeItem upgrade
            && WandUpgradeRegistry.contains(upgrade.getWandUpgradeId(stack));
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        Arrays.fill(inventory, null);
        NBTTagList items = compound.getTagList(ITEMS_TAG, 10);
        for (int index = 0; index < items.tagCount(); index++) {
            NBTTagCompound itemTag = items.getCompoundTagAt(index);
            int slot = itemTag.getByte(SLOT_TAG) & 255;
            if (!isValidSlot(slot)) {
                continue;
            }
            ItemStack stack = ItemStack.loadItemStackFromNBT(itemTag);
            if (stack != null && stack.stackSize > 0) {
                stack.stackSize = Math.min(stack.stackSize, Math.min(getSlotLimit(slot), stack.getMaxStackSize()));
                inventory[slot] = stack;
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        NBTTagList items = new NBTTagList();
        for (int slot = 0; slot < inventory.length; slot++) {
            ItemStack stack = inventory[slot];
            if (stack == null || stack.stackSize <= 0) {
                continue;
            }
            NBTTagCompound itemTag = new NBTTagCompound();
            itemTag.setByte(SLOT_TAG, (byte) slot);
            stack.writeToNBT(itemTag);
            items.appendTag(itemTag);
        }
        if (items.tagCount() == 0) {
            compound.removeTag(ITEMS_TAG);
        } else {
            compound.setTag(ITEMS_TAG, items);
        }
    }

    private WandBindingResult validateServerAccess(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) {
            return WandBindingResult.failure(Status.WRONG_SIDE, -1, null);
        }
        if (!canPlayerUse(player)) {
            return WandBindingResult.failure(Status.ACCESS_DENIED, -1, null);
        }
        return null;
    }

    private WandRechargeResult validateRechargeServerAccess(EntityPlayer player) {
        if (worldObj == null || worldObj.isRemote) {
            return WandRechargeResult.failure(WandRechargeResult.Status.WRONG_SIDE);
        }
        if (!canPlayerUse(player)) {
            return WandRechargeResult.failure(WandRechargeResult.Status.ACCESS_DENIED);
        }
        return null;
    }

    private int getSpellSlotCount(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ArcaneWorkbenchItem workbenchItem)) {
            return 0;
        }
        return Math.max(0, workbenchItem.getWorkbenchSpellSlotCount(stack));
    }

    private void markChanged() {
        markDirty();
        if (worldObj != null) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    private static boolean isValidSlot(int slot) {
        return slot >= 0 && slot < INVENTORY_SIZE;
    }
}
