package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;

public final class SpellProtections {

    private static final Map<ResourceLocation, SpellProtectionProvider> PROVIDERS = new LinkedHashMap<>();

    public static synchronized void registerProvider(ResourceLocation id, SpellProtectionProvider provider) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(provider, "provider");
        if (PROVIDERS.putIfAbsent(id, provider) != null) {
            throw new IllegalArgumentException("Duplicate spell protection provider: " + id);
        }
    }

    public static boolean canDamage(Entity owner, Entity target) {
        return canDamage(SpellOwnership.resolve(owner), target);
    }

    public static boolean canDamage(OwnerIdentity owner, Entity target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        for (SpellProtectionProvider provider : providers()) {
            if (!provider.canDamage(owner, target)) {
                return false;
            }
        }
        return true;
    }

    public static boolean canMove(Entity owner, Entity target) {
        return canMove(SpellOwnership.resolve(owner), target);
    }

    public static boolean canMove(OwnerIdentity owner, Entity target) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        for (SpellProtectionProvider provider : providers()) {
            if (!provider.canMove(owner, target)) {
                return false;
            }
        }
        return true;
    }

    public static boolean canEditBlock(Entity owner, World world, int x, int y, int z) {
        return canEditBlock(SpellOwnership.resolve(owner), world, x, y, z);
    }

    public static boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        if (world.isRemote) {
            return false;
        }
        if (!ArcaneLocks.canBreak(owner, world, x, y, z)) return false;
        for (SpellProtectionProvider provider : providers()) {
            if (!provider.canEditBlock(owner, world, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private static synchronized SpellProtectionProvider[] providers() {
        return PROVIDERS.values()
            .toArray(new SpellProtectionProvider[0]);
    }

    private SpellProtections() {}
}
