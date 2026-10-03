package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.item.ItemMagicCrystal;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpectralDust;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;

public final class TileEntityImbuementAltar extends TileEntityRitualItem {

    public static final int DURATION = 140;
    // South, west, north, east; immediate neighbours, at the same height.
    public static final int[] DX = { 0, -1, 0, 1 };
    public static final int[] DZ = { 1, 0, -1, 0 };
    private int progress;
    private UUID lastUser;
    private ItemStack[] ritualInputs;
    private SpellElement displayElement;
    private boolean completing;
    private boolean clientEffectSpawned;
    private long ritualId;
    private long clientEffectRitualId;
    private boolean ritualCompleted;

    public UUID getLastUser() {
        return lastUser;
    }

    public boolean isActive() {
        return progress > 0;
    }

    public long getRitualId() {
        return ritualId;
    }

    public boolean isRitualCompleted() {
        return ritualCompleted;
    }

    public SpellElement getDisplayElement() {
        return displayElement;
    }

    public float getProgress(float partialTicks) {
        return isActive() ? Math.min(1, (progress + partialTicks) / DURATION) : 0;
    }

    public TileEntityReceptacle receptacle(int index) {
        int x = xCoord + DX[index], z = zCoord + DZ[index];
        if (!worldObj.blockExists(x, yCoord, z)) return null;
        return worldObj.getTileEntity(x, yCoord, z) instanceof TileEntityReceptacle tile ? tile : null;
    }

    @Override
    public void setStack(ItemStack replacement) {
        clearRitual();
        super.setStack(replacement);
    }

    /** Neighbour changes can cancel a ritual, but only a wand interaction may start one. */
    public void checkRecipe() {
        if (worldObj == null || worldObj.isRemote || completing || !isActive()) return;
        for (int i = 0; i < 4; i++) if (!worldObj.blockExists(xCoord + DX[i], yCoord, zCoord + DZ[i])) return;
        if (!inputsUnchanged()) {
            clearRitual();
            changed();
        }
    }

    /** Called by the altar's protected wand interaction; the activating player owns the restoration bias. */
    public boolean startRitual(UUID user) {
        if (worldObj == null || worldObj.isRemote || completing || isActive() || stack == null) return false;
        for (int i = 0; i < 4; i++) if (!worldObj.blockExists(xCoord + DX[i], yCoord, zCoord + DZ[i])) return false;
        ItemStack[] inputs = new ItemStack[5];
        inputs[0] = stack.copy();
        SpellElement[] elements = new SpellElement[4];
        for (int i = 0; i < 4; i++) {
            TileEntityReceptacle tile = receptacle(i);
            if (tile == null || tile.getElement() == null) return false;
            inputs[i + 1] = tile.getStack();
            elements[i] = tile.getElement();
        }
        if (ImbuementRecipes.resolve(stack, elements, worldObj, user, true) == null) return false;
        lastUser = user;
        ritualId++;
        ritualCompleted = false;
        ritualInputs = inputs;
        displayElement = elements[0];
        for (SpellElement element : elements) if (element != displayElement) displayElement = SpellElement.MAGIC;
        progress = 1;
        changed();
        return true;
    }

    private boolean inputsUnchanged() {
        if (ritualInputs == null || !ItemStack.areItemStacksEqual(stack, ritualInputs[0])) return false;
        for (int i = 0; i < 4; i++) {
            TileEntityReceptacle tile = receptacle(i);
            if (tile == null || !ItemStack.areItemStacksEqual(tile.stack, ritualInputs[i + 1])) return false;
        }
        return true;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            if (isActive()) {
                progress = Math.min(DURATION, progress + 1);
                if (!clientEffectSpawned || clientEffectRitualId != ritualId) {
                    org.fentanylsolutions.uraltezauber.UralteZauber.proxy.spawnImbuementEffect(this);
                    clientEffectRitualId = ritualId;
                }
            }
            clientEffectSpawned = isActive();
            return;
        }
        if (!isActive()) return;
        // Do not force-load neighbours or discard a saved ritual at a chunk boundary.
        for (int i = 0; i < 4; i++) if (!worldObj.blockExists(xCoord + DX[i], yCoord, zCoord + DZ[i])) return;
        if (!inputsUnchanged()) {
            clearRitual();
            changed();
            return;
        }
        if (++progress < DURATION) {
            // Persist real progress, but avoid sending tile packets every tick.
            markDirty();
            return;
        }
        SpellElement[] elements = new SpellElement[4];
        for (int i = 0; i < 4; i++) elements[i] = ItemSpectralDust.elementOf(ritualInputs[i + 1]);
        ItemStack result = ImbuementRecipes.resolve(stack, elements, worldObj, lastUser, false);
        // Event handlers may mutate the world: validate all five inputs again before committing.
        if (result != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this && inputsUnchanged()) {
            completing = true;
            try {
                // Server tile ticks are serialized. Clear all ingredients before any neighbour notification.
                TileEntityReceptacle[] vessels = new TileEntityReceptacle[4];
                for (int i = 0; i < 4; i++) {
                    vessels[i] = receptacle(i);
                    vessels[i].stack = null;
                }
                stack = result;
                clearRitual();
                ritualCompleted = true;
                for (TileEntityReceptacle vessel : vessels) vessel.setStack(null);
                worldObj.playAuxSFX(2005, xCoord, yCoord + 1, zCoord, 0);
            } finally {
                completing = false;
            }
        }
        clearRitual();
        changed();
    }

    private void clearRitual() {
        progress = 0;
        ritualInputs = null;
        displayElement = null;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Progress", progress);
        tag.setLong("RitualId", ritualId);
        tag.setBoolean("RitualCompleted", ritualCompleted);
        if (lastUser != null) tag.setString("LastUser", lastUser.toString());
        if (displayElement != null) tag.setInteger("DisplayElement", ItemMagicCrystal.metadataFor(displayElement));
        if (ritualInputs != null) {
            NBTTagList inputs = new NBTTagList();
            for (ItemStack input : ritualInputs) inputs.appendTag(input.writeToNBT(new NBTTagCompound()));
            tag.setTag("RitualInputs", inputs);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        clearRitual();
        ritualId = tag.getLong("RitualId");
        ritualCompleted = tag.getBoolean("RitualCompleted");
        lastUser = null;
        try {
            if (tag.hasKey("LastUser", 8)) lastUser = UUID.fromString(tag.getString("LastUser"));
        } catch (IllegalArgumentException ignored) {}
        NBTTagList inputs = tag.getTagList("RitualInputs", 10);
        int saved = tag.getInteger("Progress");
        if (saved <= 0 || inputs.tagCount() != 5) return;
        ItemStack[] restored = new ItemStack[5];
        for (int i = 0; i < 5; i++) {
            restored[i] = ItemStack.loadItemStackFromNBT(inputs.getCompoundTagAt(i));
            if (restored[i] == null || restored[i].stackSize != 1) return;
        }
        ritualInputs = restored;
        progress = Math.min(DURATION - 1, saved);
        displayElement = ItemMagicCrystal.elementFor(tag.getInteger("DisplayElement"));
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }
}
