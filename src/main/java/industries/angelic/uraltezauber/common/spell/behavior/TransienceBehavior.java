package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class TransienceBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || ModPotions.transience == null
            || player.isPotionActive(ModPotions.transience)) return false;
        int duration = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (duration <= 0) return false;
        player.addPotionEffect(new PotionEffect(ModPotions.transience.id, duration));
        player.addPotionEffect(new PotionEffect(Potion.invisibility.id, duration));
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.TRANSIENCE, player);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.transience", 1, 1);
        return true;
    }

    /**
     * Not on one already transient by other means, and nothing is drawn for it. The caster's own sustained Transience
     * steps aside for a recast before the cast looks; a client, which can't tell whose it is, takes one lasting as
     * long as only a sustained one does for theirs.
     */
    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        if (ModPotions.transience == null) return Price.DIAL;
        PotionEffect effect = caster.getActivePotionEffect(ModPotions.transience);
        if (effect == null) return Price.DIAL;
        boolean replaced = caster.worldObj.isRemote ? effect.getDuration() >= SustainedCasts.SUSTAINED_TICKS / 4
            : SustainedCasts.active(caster.getUniqueID())
                .stream()
                .anyMatch(entry -> entry.spell.equals(definition.getId()));
        return replaced ? Price.DIAL : Price.refused("message.uraltezauber.cast.already_affected");
    }
}
