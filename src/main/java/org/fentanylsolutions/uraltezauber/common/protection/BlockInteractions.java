package org.fentanylsolutions.uraltezauber.common.protection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.protection.BlockInteractionProvider;

public final class BlockInteractions {

    private static final Map<ResourceLocation, BlockInteractionProvider> PROVIDERS = new LinkedHashMap<>();

    public static synchronized void registerProvider(ResourceLocation id, BlockInteractionProvider provider) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(provider, "provider");
        if (PROVIDERS.putIfAbsent(id, provider) != null) {
            throw new IllegalArgumentException("Duplicate block interaction provider: " + id);
        }
    }

    public static boolean canInteract(EntityPlayer player, World world, int x, int y, int z) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(world, "world");
        if (world.isRemote || player.worldObj != world) {
            return false;
        }
        if (!ArcaneLocks.canAccess(player, world, x, y, z)) return false;
        for (BlockInteractionProvider provider : providers()) {
            if (!provider.canInteract(player, world, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private static synchronized BlockInteractionProvider[] providers() {
        return PROVIDERS.values()
            .toArray(new BlockInteractionProvider[0]);
    }

    private BlockInteractions() {}
}
