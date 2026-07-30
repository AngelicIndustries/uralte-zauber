package org.fentanylsolutions.uraltezauber.api.wand;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Registry of stable special-upgrade IDs.
 *
 * <p>
 * Add-ons register during pre-initialization. The registry freezes during
 * initialization so server and client agree on which upgrade items are valid.
 * </p>
 */
public final class WandUpgradeRegistry {

    private static final Set<ResourceLocation> ENTRIES = new LinkedHashSet<>();
    private static final Map<ResourceLocation, ItemStack> DISPLAY_STACKS = new LinkedHashMap<>();

    private static boolean frozen;

    public static synchronized void register(ResourceLocation id) {
        Objects.requireNonNull(id, "id");
        if (frozen) {
            throw new IllegalStateException("Wand upgrade registry is frozen");
        }
        if (!ENTRIES.add(id)) {
            throw new IllegalArgumentException("Duplicate wand upgrade ID: " + id);
        }
    }

    public static synchronized boolean contains(ResourceLocation id) {
        return id != null && ENTRIES.contains(id);
    }

    public static synchronized void bindDisplayStack(ResourceLocation id, ItemStack stack) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(stack, "stack");
        if (frozen) {
            throw new IllegalStateException("Wand upgrade registry is frozen");
        }
        if (!ENTRIES.contains(id)) {
            throw new IllegalArgumentException("Cannot bind an unregistered wand upgrade ID: " + id);
        }
        if (!(stack.getItem() instanceof WandUpgradeItem upgrade) || !id.equals(upgrade.getWandUpgradeId(stack))) {
            throw new IllegalArgumentException("Display stack does not represent wand upgrade " + id);
        }
        ItemStack display = stack.copy();
        display.stackSize = 1;
        if (DISPLAY_STACKS.putIfAbsent(id, display) != null) {
            throw new IllegalArgumentException("Wand upgrade already has a display stack: " + id);
        }
    }

    public static synchronized ItemStack getDisplayStack(ResourceLocation id) {
        ItemStack stack = DISPLAY_STACKS.get(id);
        return stack == null ? null : stack.copy();
    }

    public static synchronized Set<ResourceLocation> values() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(ENTRIES));
    }

    public static synchronized void freeze() {
        frozen = true;
    }

    public static synchronized boolean isFrozen() {
        return frozen;
    }

    private WandUpgradeRegistry() {}
}
