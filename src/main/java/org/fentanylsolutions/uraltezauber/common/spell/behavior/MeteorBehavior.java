package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMeteor;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MeteorBehavior extends RaySpellBehavior {

    @Override
    protected boolean ignoreLivingEntities() {
        return true;
    }

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity entity) {
        return false;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        if (!context.getWorld()
            .canBlockSeeTheSky(hit.blockX, hit.blockY + 1, hit.blockZ)) return false;
        float strength = (float) context.getProfile()
            .scale(BuiltInSpellProperties.EXPLOSION_POWER, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Float.isFinite(strength) || strength < 0 || strength > 32) return false;
        return context.getWorld()
            .spawnEntityInWorld(
                new EntityMeteor(
                    context.getWorld(),
                    context.getOwner(),
                    hit.blockX + 0.5,
                    hit.blockY + 50,
                    hit.blockZ + 0.5,
                    strength));
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.meteor", 3, 1);
    }
}
