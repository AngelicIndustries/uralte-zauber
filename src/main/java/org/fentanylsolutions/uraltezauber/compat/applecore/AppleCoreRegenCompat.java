package org.fentanylsolutions.uraltezauber.compat.applecore;

import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import squeek.applecore.api.hunger.HealthRegenEvent;

/**
 * AppleCore lets mods allow natural regeneration through its event, which skips the shouldHeal check that the
 * enfeeblement FoodStats mixin wraps. Deny it last so the curse still wins.
 */
public final class AppleCoreRegenCompat {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void denyEnfeebledRegen(HealthRegenEvent.AllowRegen event) {
        if (ModPotions.curseOfEnfeeblement != null && event.player.isPotionActive(ModPotions.curseOfEnfeeblement)) {
            event.setResult(Event.Result.DENY);
        }
    }
}
