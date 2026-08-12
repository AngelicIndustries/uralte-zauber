package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Supplies Oakflesh's armor bonus, which has no attribute equivalent in 1.7. */
public final class OakfleshEffectHandler {

    public static final OakfleshEffectHandler INSTANCE = new OakfleshEffectHandler();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onLivingHurt(LivingHurtEvent event) {
        if (event.source == null || event.source.isUnblockable() || event.ammount <= 0 || ModPotions.oakflesh == null) {
            return;
        }
        PotionEffect effect = event.entityLiving.getActivePotionEffect(ModPotions.oakflesh);
        if (effect == null) {
            return;
        }
        double bonus = GameplayConfig.oakfleshArmorBonus * (effect.getAmplifier() + 1D);
        event.ammount = applyArmorBonus(event.ammount, event.entityLiving.getTotalArmorValue(), bonus);
    }

    static float applyArmorBonus(float incomingDamage, int existingArmor, double bonusArmor) {
        if (incomingDamage <= 0 || !Double.isFinite(bonusArmor) || bonusArmor <= 0) {
            return incomingDamage;
        }
        double clampedExisting = Math.max(0, Math.min(20, existingArmor));
        double clampedBoosted = Math.min(20, clampedExisting + bonusArmor);
        double existingMultiplier = (25 - clampedExisting) / 25;
        double boostedMultiplier = (25 - clampedBoosted) / 25;
        return (float) (incomingDamage * boostedMultiplier / existingMultiplier);
    }

    private OakfleshEffectHandler() {}
}
