package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellLightningBolt;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Calls an attributed natural lightning strike onto an exposed target block. */
public final class LightningBoltBehavior extends RaySpellBehavior {

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        World world = context.getWorld();
        if (!canStrikeAt(world, hit.blockX, hit.blockY, hit.blockZ)) {
            return false;
        }
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        EntitySpellLightningBolt lightning = EntitySpellLightningBolt
            .create(world, context.getOwner(), hit.blockX, hit.blockY, hit.blockZ, damage);
        world.addWeatherEffect(lightning);
        return true;
    }

    static boolean canStrikeAt(World world, int x, int y, int z) {
        return world.canBlockSeeTheSky(x, y + 1, z);
    }

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }
}
