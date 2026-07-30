package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Keeps affected creatures from acquiring either the task-AI target or the
 * legacy 1.7 creature target. An attack by a living entity dispels the effect,
 * matching Wizardry 1.12; environmental damage deliberately does not.
 */
public final class MindTrickEffectHandler {

    public static final MindTrickEffectHandler INSTANCE = new MindTrickEffectHandler();

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving.isPotionActive(ModPotions.mindTrick)
            && shouldDispel(event.source)) {
            event.entityLiving.removePotionEffect(ModPotions.mindTrick.id);
        }
    }

    @SubscribeEvent
    public void onLivingSetAttackTarget(LivingSetAttackTargetEvent event) {
        if (event.target != null && !event.entityLiving.worldObj.isRemote
            && event.entityLiving instanceof EntityLiving living
            && living.isPotionActive(ModPotions.mindTrick)) {
            living.setAttackTarget(null);
        }
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving instanceof EntityLiving living
            && living.isPotionActive(ModPotions.mindTrick)) {
            clearTargets(living);
        }
    }

    static boolean shouldDispel(DamageSource source) {
        return source != null && source.getEntity() instanceof EntityLivingBase;
    }

    public static void clearTargets(EntityLiving living) {
        if (living.getAttackTarget() != null) {
            living.setAttackTarget(null);
        }
        if (living instanceof EntityCreature creature && creature.getEntityToAttack() != null) {
            creature.setTarget(null);
        }
    }

    private MindTrickEffectHandler() {}
}
