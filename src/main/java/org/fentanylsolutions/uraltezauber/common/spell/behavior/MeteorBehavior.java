package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.entity.EntityMeteor;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class MeteorBehavior implements SpellBehavior {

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
        float strength = (float) context.getProfile()
            .scale(BuiltInSpellProperties.EXPLOSION_POWER, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Float.isFinite(strength) || strength < 0 || strength > 32) return false;
        EntityMeteor meteor;
        if (context.getCaster() instanceof EntityPlayer player
            && ArtefactAccess.isActive(player, ModItems.RING_METEOR)) {
            // This mode doesn't need a block target or open sky; gravity/drag and impact remain shared.
            meteor = aimedMeteor(context, strength);
            if (meteor == null) return false;
        } else {
            double range = context.getProfile()
                .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
            if (range <= 0) return false;
            MovingObjectPosition hit = RayCasting.trace(context.getOrigin(), range, false, true, 0, true)
                .getHit();
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
                || !context.getWorld()
                    .canBlockSeeTheSky(hit.blockX, hit.blockY + 1, hit.blockZ))
                return false;
            meteor = new EntityMeteor(
                context.getWorld(),
                context.getOwner(),
                hit.blockX + .5,
                hit.blockY + 50,
                hit.blockZ + .5,
                strength);
        }
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(meteor);
        if (spawned) SpellBehaviorEffects.playSound(context, "uraltezauber:spell.meteor", 3, 1);
        return spawned;
    }

    static EntityMeteor aimedMeteor(SpellCastContext context, float strength) {
        double speed = 2 * context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(speed) || speed <= 0 || speed > 128) return null;
        Vec3 direction = context.getDirection();
        EntityMeteor meteor = new EntityMeteor(
            context.getWorld(),
            context.getOwner(),
            context.getX(),
            context.getY(),
            context.getZ(),
            strength);
        meteor.motionX = direction.xCoord * speed;
        meteor.motionY = direction.yCoord * speed;
        meteor.motionZ = direction.zCoord * speed;
        return meteor;
    }
}
