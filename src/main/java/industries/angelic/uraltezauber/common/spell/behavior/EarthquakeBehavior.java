package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.casting.SpellBehavior;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.common.entity.EntityEarthquake;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.PricedSpell;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class EarthquakeBehavior implements SpellBehavior, PricedSpell {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    public Price price(EntityPlayer caster, SpellDefinition definition, ChannelProfile profile, int notch) {
        return supported(caster.worldObj, caster.posX, caster.boundingBox.minY, caster.posZ) ? Price.DIAL
            : Price.refused("message.uraltezauber.cast.solid_ground");
    }

    private static boolean supported(World world, double x, double y, double z) {
        return World.doesBlockHaveSolidTopSurface(
            world,
            MathHelper.floor_double(x),
            MathHelper.floor_double(y - 0.01),
            MathHelper.floor_double(z));
    }

    @Override
    public boolean cast(SpellCastContext context) {
        var profile = context.getProfile();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double speed = profile.base(BuiltInSpellProperties.SPREAD_SPEED);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 64 || speed <= 0 || speed > 4 || radius / speed > 1200)
            return false;
        int duration = Math.max(1, (int) (radius / speed));
        float damage = (float) (10 * profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY));
        if (!Float.isFinite(damage)) return false;
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        if (!supported(context.getWorld(), x, y, z)) return false;
        EntityEarthquake quake = new EntityEarthquake(context.getWorld());
        quake.initialize(context.getOwner(), x, y, z, duration, radius, damage, 0);
        quake.setSpreadSpeed(speed);
        if (!context.getWorld()
            .spawnEntityInWorld(quake)) return false;
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.EARTHQUAKE, context.getWorld(), x, y, z, radius);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.earthquake", 2, 1);
        return true;
    }
}
