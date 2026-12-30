package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.metamorphosis.MetamorphosisForm;
import industries.angelic.uraltezauber.api.metamorphosis.MetamorphosisRegistry;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.metamorphosis.MetamorphosisTransformer;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellProtections;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class MetamorphosisBehavior extends RaySpellBehavior {

    private static final String FALLBACK_CAST_SOUND = UralteZauber.MODID + ":spell.metamorphosis";
    private static final float CAST_SOUND_VOLUME = 0.5F;
    private static final float CAST_SOUND_PITCH = 1;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        // This is a utility transformation, so allied targets are valid (most
        // importantly, the caster's own summoned minions). Claim/PvP providers
        // still get the same veto they receive for hostile entity interaction.
        if (!(target instanceof EntityLivingBase living) || !SpellProtections.canDamage(context.getOwner(), living)) {
            return false;
        }
        boolean reverse = context.hasCaster() && context.requireCaster()
            .isSneaking();
        MetamorphosisForm destination = MetamorphosisRegistry.resolve(living, reverse);
        if (destination == null) {
            return false;
        }

        EntityLivingBase replacement;
        try {
            replacement = MetamorphosisTransformer.transform(living, destination);
        } catch (RuntimeException exception) {
            UralteZauber.LOG.error(
                "Could not metamorphose {}",
                living.getClass()
                    .getName(),
                exception);
            return false;
        }
        if (replacement == null) {
            return false;
        }
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.METAMORPHOSIS, replacement);
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    /** Any living creature, allies too, that claims allow and that has another form to take. */
    @Override
    protected String refuseEntity(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || living.isDead) return NOT_A_TARGET;
        // Claims are known to the server alone
        if (!context.getWorld().isRemote && !SpellProtections.canDamage(context.getOwner(), living))
            return NOT_A_TARGET;
        boolean reverse = context.hasCaster() && context.requireCaster()
            .isSneaking();
        try {
            return MetamorphosisRegistry.resolve(living, reverse) == null ? "message.uraltezauber.cast.no_form" : null;
        } catch (RuntimeException exception) {
            // Clashing forms are the cast's to report
            return null;
        }
    }

    @Override
    protected boolean supportsNpcCast() {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(
            context,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.ILLUSIONER_PREPARE_MIRROR, FALLBACK_CAST_SOUND),
            CAST_SOUND_VOLUME,
            CAST_SOUND_PITCH);
    }
}
