package org.fentanylsolutions.uraltezauber.api.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.junit.Test;

public class ConjuredItemDataTest {

    private static final Item CONJURED_ITEM = new TestConjuredItem();

    @Test
    public void absoluteExpiryAndUseBothConsumeLifetime() {
        ItemStack stack = new ItemStack(CONJURED_ITEM);
        ConjuredItemData.initialize(stack, 1000, 1200, 1.5);

        assertTrue(ConjuredItemData.isInitialized(stack));
        assertEquals(1200, ConjuredItemData.getDuration(stack, 1));
        assertEquals(1.5, ConjuredItemData.getPotency(stack), 0);
        assertEquals(1200, ConjuredItemData.getRemainingLifetime(stack, 1000, 1));

        ConjuredItemData.addUsage(stack, 3);
        assertEquals(3, ConjuredItemData.getUsage(stack));
        assertEquals(1187, ConjuredItemData.getRemainingLifetime(stack, 1010, 1));
        assertEquals(13, ConjuredItemData.getConsumedLifetime(stack, 1010, 1));
        assertFalse(ConjuredItemData.hasExpired(stack, 2196, 1));
        assertTrue(ConjuredItemData.hasExpired(stack, 2197, 1));
    }

    @Test
    public void initializationPreservesUnrelatedStackDataAndRepairsMalformedState() {
        ItemStack stack = new ItemStack(CONJURED_ITEM);
        NBTTagCompound root = new NBTTagCompound();
        root.setString("addon:data", "kept");
        root.setTag("uraltezauber:conjured", new NBTTagCompound());
        stack.setTagCompound(root);

        ConjuredItemData.ensureInitialized(stack, 20, 60);

        assertEquals(
            "kept",
            stack.getTagCompound()
                .getString("addon:data"));
        assertEquals(60, ConjuredItemData.getRemainingLifetime(stack, 20, 1));
        assertEquals(1, ConjuredItemData.getPotency(stack), 0);
    }

    @Test
    public void rejectsInvalidInitialStateAndNonConjuredItems() {
        assertThrows(
            IllegalArgumentException.class,
            () -> ConjuredItemData.initialize(new ItemStack(new Item()), 0, 20, 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> ConjuredItemData.initialize(new ItemStack(CONJURED_ITEM), -1, 20, 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> ConjuredItemData.initialize(new ItemStack(CONJURED_ITEM), 0, 0, 1));
        assertThrows(
            IllegalArgumentException.class,
            () -> ConjuredItemData.initialize(new ItemStack(CONJURED_ITEM), 0, 20, Double.NaN));
    }

    @Test
    public void incompleteCurrentSchemaIsReinitializedInsteadOfImmediatelyExpiring() {
        ItemStack stack = new ItemStack(CONJURED_ITEM);
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("v", ConjuredItemData.SCHEMA_VERSION);
        data.setInteger("duration", 1200);
        data.setInteger("usage", 0);
        data.setDouble("potency", 1);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag("uraltezauber:conjured", data);
        stack.setTagCompound(root);

        assertFalse(ConjuredItemData.isInitialized(stack));
        ConjuredItemData.ensureInitialized(stack, 400, 1200);
        assertEquals(1200, ConjuredItemData.getRemainingLifetime(stack, 400, 1));
    }

    @Test
    public void animationAndTimerColorMatchOfficialEndpoints() {
        assertEquals(0, ConjuredItemData.getAnimationFrame(0, 1200, 8));
        assertEquals(7, ConjuredItemData.getAnimationFrame(7, 1200, 8));
        assertEquals(-1, ConjuredItemData.getAnimationFrame(8, 1200, 8));
        assertEquals(-1, ConjuredItemData.getAnimationFrame(1192, 1200, 8));
        assertEquals(7, ConjuredItemData.getAnimationFrame(1193, 1200, 8));
        assertEquals(0, ConjuredItemData.getAnimationFrame(1200, 1200, 8));
        assertEquals(0x8bffe0, ConjuredItemData.getTimerBarColor(0));
        assertEquals(0x2ed1e4, ConjuredItemData.getTimerBarColor(1));
    }

    @Test
    public void dismissalUsesTheExistingExpiryTransitionWithoutExtendingIt() {
        ItemStack stack = new ItemStack(CONJURED_ITEM);
        ConjuredItemData.initialize(stack, 100, 1200, 1);

        assertTrue(ConjuredItemData.beginDismissal(stack, 200, 8));
        assertTrue(ConjuredItemData.isDismissing(stack));
        assertEquals(8, ConjuredItemData.getRemainingLifetime(stack, 200, 1200));
        assertFalse(ConjuredItemData.beginDismissal(stack, 201, 8));
        assertTrue(ConjuredItemData.hasExpired(stack, 208, 1200));

        ItemStack nearlyExpired = new ItemStack(CONJURED_ITEM);
        ConjuredItemData.initialize(nearlyExpired, 100, 5, 1);
        assertTrue(ConjuredItemData.beginDismissal(nearlyExpired, 102, 8));
        assertEquals(3, ConjuredItemData.getRemainingLifetime(nearlyExpired, 102, 5));
    }

    private static final class TestConjuredItem extends Item implements ConjuredItem {
    }
}
