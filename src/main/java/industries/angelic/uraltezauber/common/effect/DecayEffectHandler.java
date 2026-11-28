package industries.angelic.uraltezauber.common.effect;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.entity.EntityDecay;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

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
