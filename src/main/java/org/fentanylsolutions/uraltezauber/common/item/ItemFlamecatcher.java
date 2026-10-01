package org.fentanylsolutions.uraltezauber.common.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFlamecatcherArrow;

/** Limited-shot, fast-drawing conjured bow. Projectile properties are snapshotted at conjuration. */
public final class ItemFlamecatcher extends ItemSpectralBow {

    public static final int DEFAULT_LIFETIME = 900;
    private static final String DATA = "uraltezauber:flamecatcher";

    ItemFlamecatcher() {
        super("flamecatcher", DEFAULT_LIFETIME);
    }

    public static void initialize(ItemStack stack, int shots, float damage, int burn, double range) {
        if (stack.getTagCompound() == null) stack.setTagCompound(new NBTTagCompound());
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("shots", Math.max(0, Math.min(10000, shots)));
        data.setFloat("damage", finite(damage, 16));
        data.setInteger("burn", Math.max(0, Math.min(3600, burn)));
        data.setInteger("flight", Math.max(1, Math.min(1200, (int) (range / 3))));
        stack.getTagCompound()
            .setTag(DATA, data);
    }

    private static NBTTagCompound data(ItemStack stack) {
        if (stack.getTagCompound() == null || !stack.getTagCompound()
            .hasKey(DATA, 10)) initialize(stack, 5, 16, 15, 40);
        return stack.getTagCompound()
            .getCompoundTag(DATA);
    }

    public static int shotsRemaining(ItemStack stack) {
        return Math.max(0, data(stack).getInteger("shots"));
    }

    public static boolean consumeShot(ItemStack stack, long time) {
        int shots = shotsRemaining(stack);
        if (shots <= 0 || ConjuredItemData.isDismissing(stack)) return false;
        data(stack).setInteger("shots", shots - 1);
        if (shots == 1) ConjuredItemData.beginDismissal(stack, time, TRANSITION_TICKS);
        return true;
    }

    @Override
    protected boolean fireArrow(ItemStack stack, World world, EntityPlayer player, float power) {
        if (shotsRemaining(stack) <= 0) return false;
        NBTTagCompound values = data(stack);
        EntityFlamecatcherArrow arrow = new EntityFlamecatcherArrow(
            world,
            player,
            finite(values.getFloat("damage"), 16),
            values.getInteger("burn"),
            values.getInteger("flight"));
        arrow.aim(player, power * 2);
        if (!world.spawnEntityInWorld(arrow)) return false;
        consumeShot(stack, world.getTotalWorldTime());
        player.inventory.markDirty();
        return true;
    }

    @Override
    protected float drawPower(int charge) {
        return getDrawPower(Math.max(0, Math.min(10, charge)) * 2);
    }

    @Override
    protected int pullIconStage(int ticks) {
        return getPullIconStage(Math.max(0, Math.min(10, ticks)) * 2);
    }

    @Override
    protected String firingSound() {
        return "uraltezauber:item.flamecatcher.shoot";
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.epic;
    }

    private static float finite(float value, float fallback) {
        return Float.isFinite(value) && value >= 0 ? value : fallback;
    }
}
