package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SixthSenseStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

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
