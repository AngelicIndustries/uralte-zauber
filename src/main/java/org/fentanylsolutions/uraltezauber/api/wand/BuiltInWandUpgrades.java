package org.fentanylsolutions.uraltezauber.api.wand;

import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.UralteZauber;

/**
 * Stable IDs for Wizardry's nine special wand upgrades.
 */
public final class BuiltInWandUpgrades {

    public static final ResourceLocation STORAGE = id("storage");
    public static final ResourceLocation SIPHON = id("siphon");
    public static final ResourceLocation CONDENSER = id("condenser");
    public static final ResourceLocation RANGE = id("range");
    public static final ResourceLocation DURATION = id("duration");
    public static final ResourceLocation COOLDOWN = id("cooldown");
    public static final ResourceLocation BLAST = id("blast");
    public static final ResourceLocation ATTUNEMENT = id("attunement");
    public static final ResourceLocation MELEE = id("melee");

    private static boolean registered;

    public static synchronized void register() {
        if (registered) {
            return;
        }
        WandUpgradeRegistry.register(STORAGE);
        WandUpgradeRegistry.register(SIPHON);
        WandUpgradeRegistry.register(CONDENSER);
        WandUpgradeRegistry.register(RANGE);
        WandUpgradeRegistry.register(DURATION);
        WandUpgradeRegistry.register(COOLDOWN);
        WandUpgradeRegistry.register(BLAST);
        WandUpgradeRegistry.register(ATTUNEMENT);
        WandUpgradeRegistry.register(MELEE);
        registered = true;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(UralteZauber.MODID, path);
    }

    private BuiltInWandUpgrades() {}
}
