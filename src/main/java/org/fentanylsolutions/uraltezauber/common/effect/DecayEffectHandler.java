package org.fentanylsolutions.uraltezauber.common.effect;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDecay;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Spreads a temporary Decay patch beneath infected grounded creatures. */
public final class DecayEffectHandler {

    public static final DecayEffectHandler INSTANCE = new DecayEffectHandler();

    private static final int SPREAD_INTERVAL_TICKS = 8;

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void onLivingUpdate(LivingUpdateEvent event) {
        EntityLivingBase target = event.entityLiving;
        if (target.ticksExisted % SPREAD_INTERVAL_TICKS != 0 || target.worldObj.isRemote
            || !target.onGround
            || !target.isPotionActive(ModPotions.decay)) {
            return;
        }
        List<Entity> intersecting = target.worldObj.getEntitiesWithinAABBExcludingEntity(target, target.boundingBox);
        for (Entity entity : intersecting) {
            if (entity instanceof EntityDecay) {
                return;
            }
        }

        int effectDuration = configuredEffectDuration();
        if (effectDuration <= 0) {
            return;
        }
        EntityDecay patch = new EntityDecay(
            target.worldObj,
            OwnerIdentity.of(target),
            target.posX,
            target.posY,
            target.posZ,
            EntityDecay.DEFAULT_SPREAD_LIFETIME,
            effectDuration);
        target.worldObj.spawnEntityInWorld(patch);
    }

    static int configuredEffectDuration() {
        return SpellDataManager.current()
            .require(SpellIds.DECAY)
            .getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_DURATION);
    }

    private DecayEffectHandler() {}
}
