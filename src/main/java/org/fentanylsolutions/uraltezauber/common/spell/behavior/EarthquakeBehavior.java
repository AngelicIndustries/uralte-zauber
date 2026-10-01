package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityEarthquake;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class EarthquakeBehavior implements SpellBehavior {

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
        var profile = context.getProfile();
        double radius = profile.scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        double speed = profile.getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.SPREAD_SPEED);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 64 || speed <= 0 || speed > 4 || radius / speed > 1200)
            return false;
        int duration = Math.max(1, (int) (radius / speed));
        float damage = (float) (10 * profile.getModifiers()
            .get(BuiltInSpellModifiers.POTENCY));
        if (!Float.isFinite(damage)) return false;
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y - 0.01), bz = MathHelper.floor_double(z);
        if (!World.doesBlockHaveSolidTopSurface(context.getWorld(), bx, by, bz)) return false;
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
