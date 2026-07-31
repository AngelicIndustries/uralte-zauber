package org.fentanylsolutions.uraltezauber.common.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.junit.Test;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class EntityPocketFurnaceTest {

    @Test
    public void spawnDataRetainsFiniteOwnerAndActiveCookingState() {
        EntityZombie caster = new EntityZombie((World) null);
        UUID activeItem = UUID.randomUUID();
        EntityPocketFurnace original = new EntityPocketFurnace(
            null,
            OwnerIdentity.of(caster),
            600,
            0.75,
            7,
            60,
            23,
            activeItem);
        ByteBuf buffer = Unpooled.buffer();

        original.writeSpawnData(buffer);
        EntityPocketFurnace decoded = new EntityPocketFurnace(null);
        decoded.readSpawnData(buffer);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(600, decoded.getLifetime());
        assertEquals(0.75, decoded.getEffectRadius(), 0);
        assertEquals(1.5, decoded.width, 0);
        assertEquals(7, decoded.getRemainingCapacity());
        assertEquals(60, decoded.getCookTime());
        assertEquals(23, decoded.getCookProgress());
        assertEquals(activeItem, decoded.getActiveItemId());
        assertTrue(decoded.isCooking());
        assertTrue(decoded.isWandDispellable());
    }

    @Test
    public void persistentDataRetainsCompactCookingState() {
        EntityZombie caster = new EntityZombie((World) null);
        UUID activeItem = UUID.randomUUID();
        EntityPocketFurnace original = new EntityPocketFurnace(
            null,
            OwnerIdentity.of(caster),
            400,
            0.8,
            4,
            50,
            12,
            activeItem);
        NBTTagCompound data = new NBTTagCompound();
        original.writeEntityToNBT(data);

        EntityPocketFurnace decoded = new EntityPocketFurnace(null);
        decoded.readEntityFromNBT(data);

        assertEquals(caster.getUniqueID(), decoded.getSpellOwnerId());
        assertEquals(400, decoded.getLifetime());
        assertEquals(0.8, decoded.getEffectRadius(), 0);
        assertEquals(4, decoded.getRemainingCapacity());
        assertEquals(50, decoded.getCookTime());
        assertEquals(12, decoded.getCookProgress());
        assertEquals(activeItem, decoded.getActiveItemId());
    }

    @Test
    public void outputPlanningPreservesRecipeYieldAndSplitsAtItemLimit() {
        ItemStack recipeResult = new ItemStack(new Item(), 3, 0);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("source", "test");
        recipeResult.setTagCompound(tag);

        List<ItemStack> outputs = EntityPocketFurnace.createOutputStacks(recipeResult, 25);

        assertEquals(2, outputs.size());
        assertEquals(64, outputs.get(0).stackSize);
        assertEquals(11, outputs.get(1).stackSize);
        assertEquals(
            "test",
            outputs.get(0)
                .getTagCompound()
                .getString("source"));
        assertEquals(3, recipeResult.stackSize);
    }
}
