package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;

final class SpellBehaviorTargets {

    @SuppressWarnings("unchecked")
    static EntityLivingBase casterOrNearestInOriginBlock(SpellCastContext context) {
        if (context.hasCaster()) {
            return context.requireCaster();
        }
        int x = MathHelper.floor_double(context.getX());
        int y = MathHelper.floor_double(context.getY());
        int z = MathHelper.floor_double(context.getZ());
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
        List<EntityLivingBase> candidates = context.getWorld()
            .getEntitiesWithinAABB(EntityLivingBase.class, area);
        EntityLivingBase nearest = null;
        double nearestDistance = Double.MAX_VALUE;
        for (EntityLivingBase candidate : candidates) {
            double distance = candidate.getDistanceSq(context.getX(), context.getY(), context.getZ());
            if (distance < nearestDistance) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    private SpellBehaviorTargets() {}
}
