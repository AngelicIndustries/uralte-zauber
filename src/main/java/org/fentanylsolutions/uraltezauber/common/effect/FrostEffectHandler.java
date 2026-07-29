package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class FrostEffectHandler {

    public static final FrostEffectHandler INSTANCE = new FrostEffectHandler();

    private static final float FATIGUE_PER_LEVEL = 0.45F;

    @SubscribeEvent
    public void onBreakSpeed(BreakSpeed event) {
        PotionEffect frost = event.entityPlayer.getActivePotionEffect(ModPotions.frost);
        if (frost != null) {
            event.newSpeed = event.originalSpeed * (1 - FATIGUE_PER_LEVEL * (frost.getAmplifier() + 1));
        }
    }

    @SubscribeEvent
    public void onLivingJump(LivingJumpEvent event) {
        PotionEffect frost = event.entityLiving.getActivePotionEffect(ModPotions.frost);
        if (frost == null) {
            return;
        }
        if (frost.getAmplifier() == 0) {
            event.entityLiving.motionY *= 0.5;
        } else {
            event.entityLiving.motionY = 0;
        }
    }

    private FrostEffectHandler() {}
}
