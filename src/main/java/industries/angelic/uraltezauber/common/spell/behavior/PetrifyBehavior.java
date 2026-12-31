package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.PetrifyStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.statue.PetrifiedStatueCapture;

/** Official Advanced Sorcery ray which replaces a mob with a breakable stone statue. */
public final class PetrifyBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.petrify";
    private static final float SOUND_VOLUME = 1;
    private static final float SOUND_PITCH = 1.1F;
    private static final float SOUND_PITCH_VARIATION = 0.2F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (target instanceof EntityLiving living && SpellDamage.canAffect(context.getOwner(), living)) {
            int durationTicks = PetrifyStats.minimumDurationTicks(context.getProfile());
            if (PetrifyStats.isSupported(durationTicks)
                && PetrifiedStatueCapture.capture(living, context.getOrigin(), durationTicks)
                && context.getCaster() != null
                && industries.angelic.uraltezauber.common.magic.SustainedCasts.raisingPlayer() == context.getCaster())
                // Raised as a sustained cast, the statue stands while it is paid for
                industries.angelic.uraltezauber.common.magic.SustainedCasts.claim(
                    context.getCaster()
                        .getUniqueID(),
                    new StatuePart(living));
        }
        // Upstream consumes the cast whenever any entity intercepts the ray,
        // even when that entity cannot be converted or there is no room.
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    /**
     * The cast goes off at any entity, but turns to stone only a living creature it may affect and that is not a
     * statue yet.
     */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLiving living) || living.isDead
            || living.deathTime > 0
            || living.getHealth() <= 0) return NOT_A_TARGET;
        String refusal = super.refuseEntity(context, trace, target);
        if (refusal != null) return refusal;
        return industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(living)
            ? "message.uraltezauber.cast.statue"
            : null;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.PETRIFY,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        float pitch = SOUND_PITCH + SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, SOUND_VOLUME, pitch);
    }

    /** A creature turned to stone, as a part of the sustained cast that did it; its caster looks at it to let it go. */
    private static final class StatuePart implements industries.angelic.uraltezauber.common.magic.SustainedCasts.Part {

        private final EntityLiving statue;

        private StatuePart(EntityLiving statue) {
            this.statue = statue;
        }

        @Override
        public boolean stands() {
            return statue.isEntityAlive()
                && industries.angelic.uraltezauber.common.statue.FrozenEntityState.isPetrified(statue);
        }

        @Override
        public void release() {
            if (stands()) industries.angelic.uraltezauber.common.statue.FrozenEntityState.releasePetrified(statue);
        }

        /** It never crumbles free in the dark while it is paid for. */
        @Override
        public void refresh() {
            industries.angelic.uraltezauber.common.statue.FrozenEntityState
                .holdPetrified(statue, industries.angelic.uraltezauber.common.magic.SustainedCasts.SUSTAINED_TICKS);
        }

        @Override
        public Object subject() {
            return statue;
        }

        @Override
        public boolean placed() {
            return true;
        }

        @Override
        public Object shown() {
            return statue;
        }
    }
}
