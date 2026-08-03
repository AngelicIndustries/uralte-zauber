package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.IceStatueStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;
import org.fentanylsolutions.uraltezauber.common.statue.MultipartEntitySupport;

/** Official targeting with entity-local stasis and hit-to-shatter thawing. */
public final class IceStatueBehavior extends RaySpellBehavior {

    private static final String SHOOT_SOUND = UralteZauber.MODID + ":spell.ice_statue.shoot";
    private static final String FREEZE_SOUND = UralteZauber.MODID + ":spell.ice_statue.freeze";
    private static final float SOUND_VOLUME = 1;
    private static final float SOUND_PITCH = 1.4F;
    private static final float SOUND_PITCH_VARIATION = 0.4F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        EntityLivingBase living = MultipartEntitySupport.resolveLivingOwner(target);
        if (living != null) {
            if (!SpellDamage.canAffect(context.getOwner(), living)) {
                return false;
            }
            int duration = IceStatueStats.durationTicks(context.getProfile(), living);
            if (FrozenEntityState.freeze(living, duration)) {
                float pitch = 0.8F + context.getWorld().rand.nextFloat() * 0.4F;
                context.getWorld()
                    .playSoundEffect(living.posX, living.posY, living.posZ, FREEZE_SOUND, SOUND_VOLUME, pitch);
            }
        }
        // Official Ice Statue consumes a cast when any entity intercepts the ray,
        // including an unsupported target.
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.ICE_STATUE,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = SOUND_PITCH + SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, SHOOT_SOUND, SOUND_VOLUME, pitch);
    }
}
