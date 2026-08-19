package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTornado;
import org.fentanylsolutions.uraltezauber.common.spell.TornadoStats;

/** Official caster-centred moving construct behavior for Tornado. */
public final class TornadoBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.tornado";

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return true;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return SpellBehaviorEffects.supportsDirectedCast(origin, source);
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        TornadoStats stats = TornadoStats.resolve(context.getProfile());
        if (!stats.isSupported()) {
            return false;
        }

        double x = context.getX();
        double y = (int) context.getY();
        double z = context.getZ();
        if (context.hasCaster()) {
            EntityLivingBase caster = context.requireCaster();
            x = caster.posX;
            y = caster.posY;
            z = caster.posZ;
        }

        double velocityX = context.getDirection().xCoord * stats.getSpeed();
        double velocityZ = context.getDirection().zCoord * stats.getSpeed();
        World world = context.getWorld();
        EntityTornado tornado = new EntityTornado(world, context.getOwner(), x, y, z, stats, velocityX, velocityZ);
        List<EntityTornado> overlaps = world.getEntitiesWithinAABB(EntityTornado.class, tornado.boundingBox);
        if (!overlaps.isEmpty() || !world.spawnEntityInWorld(tornado)) {
            return false;
        }
        SpellBehaviorEffects.playSound(context, CAST_SOUND, 1, 1);
        return true;
    }
}
