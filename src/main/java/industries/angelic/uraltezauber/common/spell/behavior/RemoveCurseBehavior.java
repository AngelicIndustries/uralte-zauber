package industries.angelic.uraltezauber.common.spell.behavior;

import java.util.ArrayList;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.common.effect.PotionPermanentCurse;
import industries.angelic.uraltezauber.common.magic.CastPayment;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

public final class RemoveCurseBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public boolean cast(SpellCastContext context) {
        EntityLivingBase target = SpellBehaviorTargets.casterOrNearestInOriginBlock(context);
        if (target == null) return false;
        // Each level of each curse lifted costs on top of the dial
        int levels = curseLevels(target);
        if (levels == 0 || !CastPayment.atLeast(CastPayment.paid() + levelsCost(levels), "remove curse")
            || !remove(target)) return false;
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.REMOVE_CURSE, target);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.remove_curse", .7F, 1.2F);
        return true;
    }

    /** The caster's own curses, each level of each on top of the dial; nothing to cast for with none. */
    @Override
    public Price price(EntityPlayer caster, industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        ChannelProfile profile, int notch) {
        int levels = curseLevels(caster);
        return levels == 0 ? Price.refused("message.uraltezauber.remove_curse.no_curse")
            : Price.of(profile.cost(notch) + levelsCost(levels));
    }

    private static double levelsCost(int levels) {
        return levels * MagicConfig.removeCurseManaPerLevel * MagicKnobsConfig.spellCost;
    }

    /** The levels of every curse on {@code target}, each counted from one. */
    public static int curseLevels(EntityLivingBase target) {
        int levels = 0;
        for (PotionEffect effect : new ArrayList<PotionEffect>(target.getActivePotionEffects()))
            if (PotionPermanentCurse.isCurse(Potion.potionTypes[effect.getPotionID()]))
                levels += 1 + Math.max(0, effect.getAmplifier());
        return levels;
    }

    public static boolean remove(EntityLivingBase target) {
        boolean removed = false;
        for (PotionEffect effect : new ArrayList<PotionEffect>(target.getActivePotionEffects()))
            if (PotionPermanentCurse.isCurse(Potion.potionTypes[effect.getPotionID()])) {
                target.removePotionEffect(effect.getPotionID()); // Runs attribute and soulbinding unlink callbacks.
                removed = true;
            }
        return removed;
    }
}
