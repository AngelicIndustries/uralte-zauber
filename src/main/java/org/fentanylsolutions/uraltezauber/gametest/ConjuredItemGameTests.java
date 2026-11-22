package org.fentanylsolutions.uraltezauber.gametest;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;

/** In-world tests of conjured items staying with their caster, run with {@code /uztest conjureditem}. */
public final class ConjuredItemGameTests {

    private ConjuredItemGameTests() {}

    private static int block(double coordinate) {
        return (int) Math.floor(coordinate);
    }

    @GameTest(description = "A block that takes a held conjured sword into its inventory gives it back to its caster")
    public static void aDisplayBlockGivesBackAConjuredSword(TestContext t) {
        ItemStack sword = new ItemStack(ModItems.SPECTRAL_SWORD);
        ConjuredItemData.initialize(
            sword,
            t.world()
                .getTotalWorldTime(),
            1200,
            1);
        TestPlayer caster = t.player("Knight", 0, 0)
            .hold(0, sword);
        t.setBlock(2, 0, 0, Blocks.chest);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                int x = block(t.x(2)), y = block(t.y(0)), z = block(t.z(0));
                ForgeEventFactory.onPlayerInteract(
                    caster.entity(),
                    PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                    x,
                    y,
                    z,
                    1,
                    t.world());
                // As Bibliocraft's sword pedestal does: straight from the hand into the block's inventory
                IInventory chest = (IInventory) t.world()
                    .getTileEntity(x, y, z);
                chest.setInventorySlotContents(0, caster.entity().inventory.getCurrentItem());
                caster.entity().inventory.setInventorySlotContents(caster.entity().inventory.currentItem, null);
            })
            .waitTicks(2)
            .then(() -> {
                IInventory chest = (IInventory) t.world()
                    .getTileEntity(block(t.x(2)), block(t.y(0)), block(t.z(0)));
                t.check(chest.getStackInSlot(0) == null, "the sword should not stay in the block");
                boolean back = false;
                for (ItemStack stack : caster.entity().inventory.mainInventory)
                    back |= stack != null && stack.getItem() == ModItems.SPECTRAL_SWORD;
                t.check(back, "the sword should be back with its caster");
            })
            .succeed();
    }

    @GameTest(description = "A listed display block refuses the click of a player holding a conjured sword")
    public static void aListedDisplayBlockRefusesAConjuredSword(TestContext t) {
        String[] listed = org.fentanylsolutions.uraltezauber.config.GameplayConfig.conjuredItemDisplayBlocks;
        org.fentanylsolutions.uraltezauber.config.GameplayConfig.conjuredItemDisplayBlocks = new String[] {
            "minecraft:chest" };
        t.cleanup(() -> org.fentanylsolutions.uraltezauber.config.GameplayConfig.conjuredItemDisplayBlocks = listed);
        ItemStack sword = new ItemStack(ModItems.SPECTRAL_SWORD);
        ConjuredItemData.initialize(
            sword,
            t.world()
                .getTotalWorldTime(),
            1200,
            1);
        TestPlayer caster = t.player("Squire", 0, 0)
            .hold(0, sword);
        t.setBlock(2, 0, 0, Blocks.chest);
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(
                    caster.entity(),
                    PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                    block(t.x(2)),
                    block(t.y(0)),
                    block(t.z(0)),
                    1,
                    t.world());
                t.check(event.isCanceled(), "the chest, listed, should refuse the click");
                caster.hold(0, null);
                event = ForgeEventFactory.onPlayerInteract(
                    caster.entity(),
                    PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                    block(t.x(2)),
                    block(t.y(0)),
                    block(t.z(0)),
                    1,
                    t.world());
                t.check(!event.isCanceled(), "with empty hands it should open as ever");
            })
            .succeed();
    }
}
