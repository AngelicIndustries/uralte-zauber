package org.fentanylsolutions.uraltezauber.common.entity;

import org.fentanylsolutions.uraltezauber.UralteZauber;

import cpw.mods.fml.common.registry.EntityRegistry;

public final class ModEntities {

    private static final int MAGIC_MISSILE_ID = 0;
    private static final int ZOMBIE_MINION_ID = 1;

    public static void register() {
        EntityRegistry.registerModEntity(
            EntityMagicMissile.class,
            "magic_missile",
            MAGIC_MISSILE_ID,
            UralteZauber.MODID,
            64,
            1,
            true);
        EntityRegistry.registerModEntity(
            EntityZombieMinion.class,
            "zombie_minion",
            ZOMBIE_MINION_ID,
            UralteZauber.MODID,
            80,
            3,
            false);
    }

    private ModEntities() {}
}
