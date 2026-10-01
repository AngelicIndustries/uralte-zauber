package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.entity.EntityLivingBase;

/** Hides only the shattered corpse; the original entity still completes vanilla death, drops and XP. */
public final class StatueShatterVisual {

    private static final String START = "uraltezauber:statue_shatter_visual";

    public static void begin(EntityLivingBase entity) {
        entity.getEntityData()
            .setLong(START, entity.worldObj.getTotalWorldTime());
        StatuePoseCache.release(entity);
    }

    public static boolean hidden(EntityLivingBase entity) {
        if (entity.worldObj == null || !entity.getEntityData()
            .hasKey(START)) return false;
        long age = entity.worldObj.getTotalWorldTime() - entity.getEntityData()
            .getLong(START);
        // Allow the health/death tracker a few ticks to arrive, but never hide a subsequently resurrected mob.
        if (age > 40 || age > 3 && entity.isEntityAlive()) {
            entity.getEntityData()
                .removeTag(START);
            return false;
        }
        return true;
    }

    private StatueShatterVisual() {}
}
