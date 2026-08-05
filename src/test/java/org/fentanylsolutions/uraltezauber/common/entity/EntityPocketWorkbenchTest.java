package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants.NBT;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityPocketWorkbenchTest {

    @Test
    public void spawnDataRetainsOwnerRotationAndEmptySlots() {
        EntityZombie owner = new EntityZombie((World) null);
        EntityPocketWorkbench original = new EntityPocketWorkbench(null, OwnerIdentity.of(owner), 3, ingredients());
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityPocketWorkbench decoded = new EntityPocketWorkbench(null);
        decoded.readSpawnData(buffer);

        assertEquals(owner.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(EntityMagicConstruct.PERMANENT, decoded.getLifetime());
        assertEquals(3, decoded.getGridRotation());
        for (int slot = 0; slot < EntityPocketWorkbench.SLOT_COUNT; slot++) {
            assertNull(decoded.getIngredient(slot));
        }
        assertNull(decoded.getResult());
        assertTrue(decoded.isWandDispellable());
    }

    @Test
    public void persistentDataWritesCompactOneItemSlotState() {
        EntityZombie owner = new EntityZombie((World) null);
        ItemStack[] ingredients = ingredients();
        Item item = new Item();
        ingredients[2] = new ItemStack(item, 8, 17);
        ingredients[6] = new ItemStack(item, 4, 29);
        EntityPocketWorkbench original = new EntityPocketWorkbench(null, OwnerIdentity.of(owner), 5, ingredients);
        NBTTagCompound data = new NBTTagCompound();

        original.writeEntityToNBT(data);
        NBTTagList items = data.getTagList("items", NBT.TAG_COMPOUND);

        assertEquals(
            owner.getUniqueID()
                .getMostSignificantBits(),
            data.getLong("ownerMost"));
        assertEquals(EntityMagicConstruct.PERMANENT, data.getInteger("lifetime"));
        assertEquals(1, data.getByte("rotation"));
        assertEquals(2, items.tagCount());
        assertEquals(
            2,
            items.getCompoundTagAt(0)
                .getByte("slot"));
        assertEquals(
            1,
            items.getCompoundTagAt(0)
                .getByte("Count"));
        assertEquals(
            17,
            items.getCompoundTagAt(0)
                .getShort("Damage"));
        assertEquals(
            6,
            items.getCompoundTagAt(1)
                .getByte("slot"));
        assertEquals(
            1,
            items.getCompoundTagAt(1)
                .getByte("Count"));
        assertEquals(
            29,
            items.getCompoundTagAt(1)
                .getShort("Damage"));
    }

    @Test
    public void slotPickingFollowsTheRenderedQuarterRotation() {
        assertEquals(0, EntityPocketWorkbench.slotAt(-0.59, -0.59, 0));
        assertEquals(4, EntityPocketWorkbench.slotAt(0, 0, 0));
        assertEquals(8, EntityPocketWorkbench.slotAt(0.59, 0.59, 0));
        assertEquals(-1, EntityPocketWorkbench.slotAt(0.6, 0, 0));

        assertEquals(2, EntityPocketWorkbench.slotAt(-0.59, -0.59, 1));
        assertEquals(8, EntityPocketWorkbench.slotAt(-0.59, -0.59, 2));
        assertEquals(6, EntityPocketWorkbench.slotAt(-0.59, -0.59, 3));
    }

    @Test
    public void recipeMatrixRotatesClockwiseWithoutMovingItsCentre() {
        InventoryCrafting matrix = new InventoryCrafting(new TestContainer(), 3, 3);
        Item item = new Item();
        for (int slot = 0; slot < EntityPocketWorkbench.SLOT_COUNT; slot++) {
            matrix.setInventorySlotContents(slot, new ItemStack(item, 1, slot));
        }

        EntityPocketWorkbench.rotateMatrix(matrix);

        assertEquals(
            6,
            matrix.getStackInSlot(0)
                .getItemDamage());
        assertEquals(
            3,
            matrix.getStackInSlot(1)
                .getItemDamage());
        assertEquals(
            0,
            matrix.getStackInSlot(2)
                .getItemDamage());
        assertEquals(
            7,
            matrix.getStackInSlot(3)
                .getItemDamage());
        assertEquals(
            4,
            matrix.getStackInSlot(4)
                .getItemDamage());
        assertEquals(
            1,
            matrix.getStackInSlot(5)
                .getItemDamage());
        assertEquals(
            8,
            matrix.getStackInSlot(6)
                .getItemDamage());
        assertEquals(
            5,
            matrix.getStackInSlot(7)
                .getItemDamage());
        assertEquals(
            2,
            matrix.getStackInSlot(8)
                .getItemDamage());
    }

    @Test
    public void identicalIngredientComparisonIgnoresHeldStackSizeButKeepsNbt() {
        Item item = new Item();
        ItemStack one = new ItemStack(item, 1, 7);
        ItemStack many = new ItemStack(item, 48, 7);

        assertTrue(EntityPocketWorkbench.sameIngredient(one, many));

        NBTTagCompound tag = new NBTTagCompound();
        tag.setBoolean("different", true);
        many.setTagCompound(tag);
        assertFalse(EntityPocketWorkbench.sameIngredient(one, many));
    }

    @Test
    public void craftingConsumesEveryDisplayedIngredientRatherThanOnlyOne() {
        ItemStack[] ingredients = ingredients();
        Item cobblestone = new Item();
        for (int slot = 0; slot < EntityPocketWorkbench.SLOT_COUNT; slot++) {
            if (slot != 4) {
                ingredients[slot] = new ItemStack(cobblestone);
            }
        }
        EntityZombie owner = new EntityZombie((World) null);
        EntityPocketWorkbench workbench = new EntityPocketWorkbench(null, OwnerIdentity.of(owner), 0, ingredients);

        assertEquals(8, workbench.consumeIngredients());
        for (int slot = 0; slot < EntityPocketWorkbench.SLOT_COUNT; slot++) {
            assertNull(workbench.getIngredient(slot));
        }
    }

    private static ItemStack[] ingredients() {
        return new ItemStack[EntityPocketWorkbench.SLOT_COUNT];
    }

    private static final class TestContainer extends Container {

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }
    }
}
