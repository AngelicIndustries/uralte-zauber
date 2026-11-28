package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SixthSenseStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Player-only sensory buff matching Wizardry 1.12's executable spell. */
public final class SixthSenseBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.sixth_sense";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return false;
        }
        SixthSenseStats stats = SixthSenseStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        player.addPotionEffect(
            new PotionEffect(ModPotions.sixthSense.id, stats.getDurationTicks(), stats.getRangeAmplifier()));
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.SIXTH_SENSE, player);
        float pitch = 1.1F + (context.getWorld().rand.nextFloat() - 0.5F) * 0.2F;
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, pitch);
        return true;
    }
}
