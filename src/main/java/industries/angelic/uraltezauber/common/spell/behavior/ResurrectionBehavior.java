package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.Resurrection;

public final class ResurrectionBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && source != SpellCastSource.NPC && source != SpellCastSource.DISPENSER;
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        // The death records, including the tick at which an ally can return, only exist on the server.
        if (!(caster instanceof EntityPlayerMP player)) return Price.DIAL;
        var cast = ResolvedSpellProfile.resolve(definition, profile.modifiers(notch));
        return Resurrection.readyAlly(player, radius(cast), waitTicks(cast)) == null
            ? Price.refused("message.uraltezauber.cast.no_fallen_ally")
            : Price.DIAL;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayerMP player)) return false;
        return Resurrection.cast(player, radius(context.getProfile()), waitTicks(context.getProfile()));
    }

    private static double radius(ResolvedSpellProfile profile) {
        return profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.RANGE);
    }

    private static int waitTicks(ResolvedSpellProfile profile) {
        return Resurrection.waitTicks(
            profile.base(BuiltInSpellProperties.WAIT_TIME),
            profile.getModifiers()
                .get(BuiltInSpellModifiers.POTENCY));
    }
}
