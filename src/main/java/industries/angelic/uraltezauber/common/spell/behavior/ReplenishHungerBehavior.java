package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.FoodStats;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Exact player-side hunger restoration from Wizardry 1.12. */
public final class ReplenishHungerBehavior
    implements SpellBehavior, industries.angelic.uraltezauber.common.magic.PricedSpell {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.replenish_hunger";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        // The official positional overload only plays effects because the
        // actual food mutation exists solely in its EntityPlayer overload.
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) {
            return false;
        }
        int hungerPoints = context.getProfile()
            .scale(BuiltInSpellProperties.HUNGER_POINTS, BuiltInSpellModifiers.POTENCY, SpellRounding.FLOOR);
        float saturationModifier = context.getProfile()
            .base(BuiltInSpellProperties.SATURATION_MODIFIER)
            .floatValue();
        if (!replenish(player.getFoodStats(), hungerPoints, saturationModifier)) {
            return false;
        }

        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.REPLENISH_HUNGER, player);
        float pitch = 1.2F + 0.4F * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 0.7F, pitch);
        return true;
    }

    static boolean replenish(FoodStats foodStats, int hungerPoints, float saturationModifier) {
        if (!foodStats.needFood()) {
            return false;
        }
        foodStats.addStats(hungerPoints, saturationModifier);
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
