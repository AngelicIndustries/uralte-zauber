package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class SatietyBehavior implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.hasCaster() && origin.requireCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && source != SpellCastSource.NPC;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.hasCaster() && context.requireCaster() instanceof EntityPlayer player) || !player.getFoodStats()
            .needFood()) return false;
        int hunger = context.getProfile()
            .scale(BuiltInSpellProperties.HUNGER_POINTS, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR);
        double saturation = context.getProfile()
            .base(BuiltInSpellProperties.SATURATION_MODIFIER);
        if (hunger <= 0 || !Double.isFinite(saturation) || saturation < 0) return false;
        player.getFoodStats()
            .addStats(Math.min(20, hunger), (float) Math.min(20, saturation));
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.SATIETY, player);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.satiety", .7F, 1.2F);
        return true;
    }

    /** Nothing to restore when full, and nothing drawn for it. */
    @Override
    public Price price(net.minecraft.entity.player.EntityPlayer caster,
        industries.angelic.uraltezauber.api.spell.SpellDefinition definition,
        industries.angelic.uraltezauber.common.magic.ChannelProfile profile, int notch) {
        return caster.getFoodStats()
            .needFood() ? Price.DIAL : Price.refused("message.uraltezauber.cast.not_hungry");
    }
}
