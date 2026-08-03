package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;

final class SpellBehaviorTargets {

    static EntityLivingBase casterOrNearestInOriginBlock(SpellCastContext context) {
        if (context.hasCaster()) {
            return context.requireCaster();
        }
        return nearestInOriginBlock(context.getWorld(), context.getX(), context.getY(), context.getZ());
    }

    static EntityLivingBase nearestInOriginBlock(World world, double originX, double originY, double originZ) {
        int x = MathHelper.floor_double(originX);
        int y = MathHelper.floor_double(originY);
        int z = MathHelper.floor_double(originZ);
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
        List<EntityLivingBase> candidates = world.getEntitiesWithinAABB(EntityLivingBase.class, area);
        EntityLivingBase nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            double distance = candidate.getDistanceSq(originX, originY, originZ);
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private SpellBehaviorTargets() {}
}
