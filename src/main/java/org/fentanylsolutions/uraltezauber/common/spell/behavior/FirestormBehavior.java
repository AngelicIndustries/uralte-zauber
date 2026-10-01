package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Instantaneous ignition, not another channeled fire ray or damaging explosion. */
public final class FirestormBehavior implements SpellBehavior {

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
        double radius = context.getProfile()
            .scale(BuiltInSpellProperties.EFFECT_RADIUS, BuiltInSpellModifiers.BLAST_RADIUS);
        if (!Double.isFinite(radius) || radius <= 0 || radius > 16) return false;
        var world = context.getWorld();
        double x = context.hasCaster() ? context.requireCaster().posX : context.getX();
        double y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY();
        double z = context.hasCaster() ? context.requireCaster().posZ : context.getZ();
        // The original deliberately does not scale burn duration with duration/potency upgrades.
        int burn = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.BURN_DURATION);
        for (Object object : world.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius))) {
            EntityLivingBase target = (EntityLivingBase) object;
            if (target.getDistanceSq(x, y, z) <= radius * radius) ignite(context, target, burn);
        }
        if (SpellBlockDamage.isAllowed(context.getOwner(), world)) {
            int reach = (int) Math.ceil(radius), bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y),
                bz = MathHelper.floor_double(z);
            for (int dx = -reach; dx <= reach; dx++) for (int dz = -reach; dz <= reach; dz++) {
                if (dx * dx + dz * dz >= radius * radius) continue;
                int px = bx + dx, pz = bz + dz;
                for (int offset = 0; offset <= reach * 2; offset++) {
                    int py = by + (offset % 2 == 0 ? offset / 2 : -(offset + 1) / 2);
                    if (py < 1 || py >= world.getHeight()
                        || !world.blockExists(px - 1, py, pz - 1)
                        || !world.blockExists(px + 1, py, pz + 1)) continue;
                    if (!world.isAirBlock(px, py, pz) || !World.doesBlockHaveSolidTopSurface(world, px, py - 1, pz))
                        continue;
                    double distance = Math.sqrt(dx * dx + (py - y) * (py - y) + dz * dz);
                    if (terrainBand(distance, radius) && world.rand.nextInt((int) (distance * 2) + 1) < radius
                        && world.getTileEntity(px, py, pz) == null
                        && Blocks.fire.canPlaceBlockAt(world, px, py, pz))
                        SpellBlockPlacement.place(context.getOrigin(), px, py, pz, 1, Blocks.fire, 0);
                    break;
                }
            }
        }
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.FIRESTORM, world, x, y, z, radius);
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.firestorm", 2, 1);
        return true;
    }

    static void ignite(SpellCastContext context, EntityLivingBase target, int seconds) {
        if (seconds > 0 && target.isEntityAlive() && SpellDamage.canAffect(context.getOwner(), target))
            target.setFire(seconds);
    }

    static boolean terrainBand(double distance, double radius) {
        return distance > 1.5 && distance < radius;
    }
}
