package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.Resurrection;

public final class ResurrectionBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin) && source != SpellCastSource.NPC && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayerMP player)) return false;
        var profile = context.getProfile();
        return Resurrection.cast(
            player,
            profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.RANGE),
            Resurrection.waitTicks(
                profile.base(BuiltInSpellProperties.WAIT_TIME),
                profile.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY)));
    }
}
