package org.fentanylsolutions.uraltezauber.client.render;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/** The effect packet starts an explicitly synchronized, client-only death animation. No entity/skin copies. */
public final class DisintegrationVisual {

    private static final String START = "uraltezauber.disintegrateVisual", LIGHT = "uraltezauber.disintegrateLight";
    /** Turning to ash, as Disintegration leaves it, and to light, as the Ray of Purification does. */
    private static final ResourceLocation[] FRAMES = frames("disintegrate_overlay"),
        LIGHT_FRAMES = frames("purify_overlay");

    private static ResourceLocation[] frames(String name) {
        ResourceLocation[] frames = new ResourceLocation[19];
        for (int i = 0; i < frames.length; i++)
            frames[i] = new ResourceLocation("uraltezauber:textures/entity/" + name + "/" + name + "_" + i + ".png");
        return frames;
    }

    public static void begin(EntityLivingBase entity) {
        begin(entity, false);
    }

    /** Starts the creature turning to ash, or to light. */
    public static void begin(EntityLivingBase entity, boolean light) {
        if (entity == null || !entity.worldObj.isRemote) return;
        entity.getEntityData()
            .setLong(START, entity.worldObj.getTotalWorldTime());
        entity.getEntityData()
            .setBoolean(LIGHT, light);
    }

    public static ResourceLocation texture(EntityLivingBase entity) {
        if (entity.isInvisible() || !entity.getEntityData()
            .hasKey(START)) return null;
        long age = entity.worldObj.getTotalWorldTime() - entity.getEntityData()
            .getLong(START);
        if (age < 0 || age >= 20) return null;
        return (entity.getEntityData()
            .getBoolean(LIGHT) ? LIGHT_FRAMES : FRAMES)[Math.min(18, (int) age)];
    }

    private DisintegrationVisual() {}
}
