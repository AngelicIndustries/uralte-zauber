package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellFangs;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;

public final class FangsBehavior implements SpellBehavior {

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
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(range) || range < 1 || range > 128 || !Float.isFinite(damage)) return false;
        double x = context.getX(), y = context.hasCaster() ? context.requireCaster().boundingBox.minY : context.getY(),
            z = context.getZ();
        Vec3 direction = context.getDirection();
        if (context.getSource() == SpellCastSource.NPC) {
            if (!(context.getCaster() instanceof EntityLiving mob) || mob.getAttackTarget() == null) return false;
            var target = mob.getAttackTarget();
            direction = Vec3.createVectorHelper(target.posX - x, target.boundingBox.minY - y, target.posZ - z)
                .normalize();
        } else if (context.hasCaster()) direction = Vec3.createVectorHelper(direction.xCoord, 0, direction.zCoord)
            .normalize();
        boolean circle = context.getCaster() instanceof net.minecraft.entity.player.EntityPlayer player
            && player.isSneaking()
            && org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.RING_EVOKER);
        if (!circle && direction.lengthVector() < 1e-6) return false;
        boolean spawned = false;
        if (circle) {
            for (int ring = 0; ring < 2; ring++) {
                int count = ring == 0 ? 5 : 8;
                double radius = ring == 0 ? 1.5 : 2.5;
                for (int i = 0; i < count; i++) {
                    double angle = i * Math.PI * 2 / count + (ring == 0 ? 0 : Math.PI * .4);
                    spawned |= spawn(
                        context,
                        x + Math.cos(angle) * radius,
                        y,
                        z + Math.sin(angle) * radius,
                        damage,
                        ring * 3,
                        angle);
                }
            }
        } else for (int i = 0; i < (int) range; i++) {
            double px = x + direction.xCoord * (i + 1) * 1.25, py = y + direction.yCoord * (i + 1) * 1.25,
                pz = z + direction.zCoord * (i + 1) * 1.25;
            spawned |= spawn(context, px, py, pz, damage, i, Math.atan2(direction.zCoord, direction.xCoord));
        }
        if (spawned) {
            SpellBehaviorEffects.playSound(context, "uraltezauber:spell.fangs", 1, 1);
            if (context.hasCaster()) UralteZauberNetwork.sendSpellEntityEffect(SpellIds.FANGS, context.requireCaster());
        }
        return spawned;
    }

    private static boolean spawn(SpellCastContext context, double x, double y, double z, float damage, int delay,
        double angle) {
        Double floor = floor(context, x, y, z);
        if (floor == null) return false;
        var fangs = new EntitySpellFangs(context.getWorld());
        fangs.initialize(context.getOwner(), x, floor, z, delay + 23, .25, damage, 0);
        fangs.delay(delay);
        fangs.rotationYaw = (float) Math.toDegrees(angle);
        return context.getWorld()
            .spawnEntityInWorld(fangs);
    }

    private static Double floor(SpellCastContext context, double x, double y, double z) {
        var world = context.getWorld();
        int bx = MathHelper.floor_double(x), bz = MathHelper.floor_double(z), by = MathHelper.floor_double(y);
        Double best = null;
        double distance = Double.MAX_VALUE;
        for (int dy = -5; dy <= 5; dy++) {
            int cy = by + dy;
            if (!world.blockExists(bx, cy, bz) || !world.blockExists(bx, cy + 1, bz)
                || !world.getBlock(bx, cy, bz)
                    .isNormalCube()
                || world.getBlock(bx, cy + 1, bz)
                    .getMaterial()
                    .blocksMovement()
                || !SpellProtections.canEditBlock(context.getOwner(), world, bx, cy, bz)) continue;
            Double top = CollisionSurface.topOfBlock(world, bx, cy, bz);
            if (top != null && Math.abs(top - y) < distance) {
                distance = Math.abs(top - y);
                best = top;
            }
        }
        return best;
    }
}
