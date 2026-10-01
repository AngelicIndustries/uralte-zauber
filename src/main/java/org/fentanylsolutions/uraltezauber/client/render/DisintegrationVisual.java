package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/** The effect packet starts an explicitly synchronized, client-only death animation. No entity/skin copies. */
public final class DisintegrationVisual {

    private static final String START = "uraltezauber.disintegrateVisual";
    private static final ResourceLocation[] FRAMES = new ResourceLocation[19];
    static {
        for (int i = 0; i < FRAMES.length; i++) FRAMES[i] = new ResourceLocation(
            "uraltezauber:textures/entity/disintegrate_overlay/disintegrate_overlay_" + i + ".png");
    }

    public static void begin(EntityLivingBase entity) {
        if (entity != null && entity.worldObj.isRemote) entity.getEntityData()
            .setLong(START, entity.worldObj.getTotalWorldTime());
    }

    public static ResourceLocation texture(EntityLivingBase entity) {
        if (entity.isInvisible() || !entity.getEntityData()
            .hasKey(START)) return null;
        long age = entity.worldObj.getTotalWorldTime() - entity.getEntityData()
            .getLong(START);
        return age < 0 || age >= 20 ? null : FRAMES[Math.min(18, (int) age)];
    }

    private DisintegrationVisual() {}
}
