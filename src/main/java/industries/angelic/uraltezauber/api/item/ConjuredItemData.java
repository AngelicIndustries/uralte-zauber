package industries.angelic.uraltezauber.api.item;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Versioned, absolute-time state shared by all conjured items. */
public final class ConjuredItemData {

    public static final int SCHEMA_VERSION = 1;

    private static final String ROOT_KEY = "uraltezauber:conjured";
    private static final String VERSION_KEY = "v";
    private static final String EXPIRES_AT_KEY = "expires_at";
    private static final String DURATION_KEY = "duration";
    private static final String USAGE_KEY = "usage";
    private static final String POTENCY_KEY = "potency";
    private static final String DISMISSING_KEY = "dismissing";
    private static final String SUSTAINED_KEY = "sustained";

    private static final int TIMER_START_COLOR = 0x8bffe0;
    private static final int TIMER_END_COLOR = 0x2ed1e4;

    public static boolean isConjuredItem(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ConjuredItem;
    }

    public static boolean isInitialized(ItemStack stack) {
        NBTTagCompound data = data(stack);
        if (!isConjuredItem(stack) || data == null
            || data.getInteger(VERSION_KEY) != SCHEMA_VERSION
            || !data.hasKey(EXPIRES_AT_KEY, 99)
            || !data.hasKey(DURATION_KEY, 99)
            || !data.hasKey(USAGE_KEY, 99)
            || !data.hasKey(POTENCY_KEY, 99)) {
            return false;
        }
        long expiresAt = data.getLong(EXPIRES_AT_KEY);
        int duration = data.getInteger(DURATION_KEY);
        int usage = data.getInteger(USAGE_KEY);
        double potency = data.getDouble(POTENCY_KEY);
        return expiresAt > 0 && duration > 0 && usage >= 0 && Double.isFinite(potency) && potency >= 0;
    }

    public static void initialize(ItemStack stack, long currentWorldTime, int duration, double potency) {
        requireConjured(stack);
        if (currentWorldTime < 0) {
            throw new IllegalArgumentException("Current world time must be non-negative");
        }
        if (duration <= 0) {
            throw new IllegalArgumentException("Conjured item duration must be positive");
        }
        if (!Double.isFinite(potency) || potency < 0) {
            throw new IllegalArgumentException("Conjured item potency must be a non-negative finite number");
        }

        NBTTagCompound root = stack.getTagCompound();
        if (root == null) {
            root = new NBTTagCompound();
            stack.setTagCompound(root);
        }
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger(VERSION_KEY, SCHEMA_VERSION);
        data.setLong(EXPIRES_AT_KEY, saturatingAdd(currentWorldTime, duration));
        data.setInteger(DURATION_KEY, duration);
        data.setInteger(USAGE_KEY, 0);
        data.setDouble(POTENCY_KEY, potency);
        root.setTag(ROOT_KEY, data);
        stack.setItemDamage(0);
    }

    /** Initialises command-created or otherwise malformed conjured stacks. */
    public static void ensureInitialized(ItemStack stack, long currentWorldTime, int defaultDuration) {
        if (!isInitialized(stack)) {
            initialize(stack, currentWorldTime, defaultDuration, 1);
        }
    }

    public static int getDuration(ItemStack stack, int fallback) {
        NBTTagCompound data = data(stack);
        int value = data == null ? 0 : data.getInteger(DURATION_KEY);
        return value > 0 ? value : fallback;
    }

    public static double getPotency(ItemStack stack) {
        NBTTagCompound data = data(stack);
        if (data == null || !data.hasKey(POTENCY_KEY)) {
            return 1;
        }
        double potency = data.getDouble(POTENCY_KEY);
        return Double.isFinite(potency) && potency >= 0 ? potency : 1;
    }

    public static int getUsage(ItemStack stack) {
        NBTTagCompound data = data(stack);
        return data == null ? 0 : Math.max(0, data.getInteger(USAGE_KEY));
    }

    public static void addUsage(ItemStack stack, int amount) {
        if (amount <= 0 || !isInitialized(stack)) {
            return;
        }
        NBTTagCompound data = data(stack);
        int usage = Math.max(0, data.getInteger(USAGE_KEY));
        data.setInteger(USAGE_KEY, usage > Integer.MAX_VALUE - amount ? Integer.MAX_VALUE : usage + amount);
    }

    /** Shortens an item's remaining lifetime so its normal expiry animation plays instead of deleting it abruptly. */
    public static boolean beginDismissal(ItemStack stack, long currentWorldTime, int transitionTicks) {
        if (!isInitialized(stack) || currentWorldTime < 0 || transitionTicks <= 0 || isDismissing(stack)) {
            return false;
        }
        NBTTagCompound data = data(stack);
        int duration = data.getInteger(DURATION_KEY);
        int remaining = getRemainingLifetime(stack, currentWorldTime, duration);
        int dismissalDuration = Math.min(remaining, transitionTicks);
        if (dismissalDuration <= 0) {
            return false;
        }
        data.setLong(EXPIRES_AT_KEY, saturatingAdd(currentWorldTime, dismissalDuration));
        data.setInteger(USAGE_KEY, 0);
        data.setBoolean(DISMISSING_KEY, true);
        return true;
    }

    public static boolean isDismissing(ItemStack stack) {
        NBTTagCompound data = data(stack);
        return isInitialized(stack) && data != null && data.getBoolean(DISMISSING_KEY);
    }

    public static int getRemainingLifetime(ItemStack stack, long currentWorldTime, int fallbackDuration) {
        NBTTagCompound data = data(stack);
        if (!isInitialized(stack) || data == null) {
            return Math.max(0, fallbackDuration);
        }
        int duration = data.getInteger(DURATION_KEY);
        long remainingByTime = data.getLong(EXPIRES_AT_KEY) - currentWorldTime;
        long remaining = Math.min(duration, remainingByTime) - Math.max(0, data.getInteger(USAGE_KEY));
        if (remaining <= 0) {
            return 0;
        }
        return remaining >= duration ? duration : (int) remaining;
    }

    public static int getConsumedLifetime(ItemStack stack, long currentWorldTime, int fallbackDuration) {
        int duration = getDuration(stack, fallbackDuration);
        return duration - getRemainingLifetime(stack, currentWorldTime, fallbackDuration);
    }

    /** Marks an item as lasting while its caster pays for it, under an id that finds it again. */
    public static void markSustained(ItemStack stack, long id) {
        NBTTagCompound data = data(stack);
        if (data != null) data.setLong(SUSTAINED_KEY, id);
    }

    /** Whether an item shows the time it has left: not one lasting while its caster pays, until it is let go. */
    public static boolean showsTimer(ItemStack stack) {
        return !isSustained(stack) || isDismissing(stack);
    }

    /** Whether an item lasts while its caster pays for it. */
    public static boolean isSustained(ItemStack stack) {
        NBTTagCompound data = data(stack);
        return data != null && data.hasKey(SUSTAINED_KEY);
    }

    /** The id a sustained item was marked with, or 0. */
    public static long getSustainedId(ItemStack stack) {
        NBTTagCompound data = data(stack);
        return data == null ? 0 : data.getLong(SUSTAINED_KEY);
    }

    public static boolean hasExpired(ItemStack stack, long currentWorldTime, int fallbackDuration) {
        return isInitialized(stack) && getRemainingLifetime(stack, currentWorldTime, fallbackDuration) <= 0;
    }

    /** Returns -1 for the normal icon or the corresponding eight-frame transition icon. */
    public static int getAnimationFrame(int consumedLifetime, int duration, int frameCount) {
        if (frameCount <= 0 || duration <= 0) {
            return -1;
        }
        int consumed = Math.max(0, Math.min(duration, consumedLifetime));
        if (consumed < frameCount) {
            return consumed;
        }
        int remaining = duration - consumed;
        return remaining < frameCount ? remaining : -1;
    }

    public static int getTimerBarColor(double consumedFraction) {
        double factor = Math.max(0, Math.min(1, consumedFraction));
        int red = mixChannel(TIMER_START_COLOR >> 16, TIMER_END_COLOR >> 16, factor);
        int green = mixChannel(TIMER_START_COLOR >> 8, TIMER_END_COLOR >> 8, factor);
        int blue = mixChannel(TIMER_START_COLOR, TIMER_END_COLOR, factor);
        return red << 16 | green << 8 | blue;
    }

    private static int mixChannel(int start, int end, double factor) {
        return (int) Math.round((start & 0xff) * (1 - factor) + (end & 0xff) * factor);
    }

    private static NBTTagCompound data(ItemStack stack) {
        if (stack == null || stack.getTagCompound() == null
            || !stack.getTagCompound()
                .hasKey(ROOT_KEY, 10)) {
            return null;
        }
        return stack.getTagCompound()
            .getCompoundTag(ROOT_KEY);
    }

    private static void requireConjured(ItemStack stack) {
        if (!isConjuredItem(stack)) {
            throw new IllegalArgumentException("Item stack is not a conjured item");
        }
    }

    private static long saturatingAdd(long value, int increment) {
        return value > Long.MAX_VALUE - increment ? Long.MAX_VALUE : value + increment;
    }

    private ConjuredItemData() {}
}
