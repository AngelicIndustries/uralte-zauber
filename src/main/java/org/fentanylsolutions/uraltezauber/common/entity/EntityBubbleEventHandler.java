package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraftforge.event.entity.living.LivingAttackEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Bursts an ordinary Bubble as soon as its captive is attacked. */
public final class EntityBubbleEventHandler {

    public static final EntityBubbleEventHandler INSTANCE = new EntityBubbleEventHandler();

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (!event.entityLiving.worldObj.isRemote && event.entityLiving.ridingEntity instanceof EntityBubble bubble
            && bubble.burstsWhenCaptiveIsAttacked()) {
            bubble.pop();
        }
    }

    private EntityBubbleEventHandler() {}
}
