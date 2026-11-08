package org.fentanylsolutions.uraltezauber.common.block;

import net.minecraft.block.Block;

/**
 * Matches a block against configured registry names: {@code modid:block} or {@code modid:block:metadata}. Vanilla
 * entries may omit the minecraft namespace.
 */
public final class BlockConfigMatcher {

    public static boolean matches(Block block, int metadata, String[] entries) {
        if (block == null || entries == null || entries.length == 0) return false;
        String name = String.valueOf(Block.blockRegistry.getNameForObject(block));
        for (String entry : entries) {
            if (entry == null) continue;
            String wanted = entry.trim();
            if (wanted.isEmpty()) continue;
            String[] parts = wanted.split(":");
            if (parts.length == 1) wanted = "minecraft:" + wanted;
            else if (parts.length == 2 && parts[1].matches("\\d+")) wanted = "minecraft:" + wanted;
            if (wanted.equals(name) || wanted.equals(name + ":" + metadata)) return true;
        }
        return false;
    }

    private BlockConfigMatcher() {}
}
