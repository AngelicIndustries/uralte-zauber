package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectIds;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.transportation.TeleportationSpace;
import org.fentanylsolutions.uraltezauber.common.transportation.TetheredTeleport;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Blink through thin walls without tunnelling through unbreakable or unloaded blocks. */
public final class PhaseStepBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC
            && source != SpellCastSource.DISPENSER;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range <= 0 || range > 128) return false;
        MovingObjectPosition hit = RayCasting
            .traceBlocks(
                context.getOrigin(),
                range,
                TetheredTeleport.landsOnWater(TetheredTeleport.mount(player)),
                true)
            .getHit();
        if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            int side = hit.sideHit;
            int thickness = maximumThickness(
                context.getProfile()
                    .getDefinition()
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.WALL_THICKNESS),
                context.getProfile()
                    .getModifiers()
                    .get(BuiltInSpellModifiers.RANGE),
                GameplayConfig.rangeIncreasePerLevel);
            if (side == 1) thickness++;
            for (int i = 0; i <= thickness; i++) {
                int x = hit.blockX - Facing.offsetsXForSide[side] * i;
                int y = hit.blockY - Facing.offsetsYForSide[side] * i;
                int z = hit.blockZ - Facing.offsetsZForSide[side] * i;
                if (!passableWall(context.getWorld(), x, y, z) || !passableWall(context.getWorld(), x, y + 1, z)) break;
                if (teleport(context, player, Vec3.createVectorHelper(x + 0.5, y, z + 0.5))) return true;
            }
            return teleport(
                context,
                player,
                Vec3.createVectorHelper(
                    hit.blockX + Facing.offsetsXForSide[side] + 0.5,
                    hit.blockY + Facing.offsetsYForSide[side],
                    hit.blockZ + Facing.offsetsZForSide[side] + 0.5));
        }
        Vec3 direction = context.getDirection();
        return teleport(
            context,
            player,
            Vec3.createVectorHelper(
                player.posX + direction.xCoord * range,
                player.posY + direction.yCoord * range,
                player.posZ + direction.zCoord * range));
    }

    static int maximumThickness(int base, double multiplier, double increment) {
        return Math.max(0, Math.min(64, base + (increment > 0 ? (int) ((multiplier - 1) / increment + 0.5) : 0)));
    }

    private static boolean passableWall(World world, int x, int y, int z) {
        return y >= 0 && y < world.getHeight()
            && world.blockExists(x, y, z)
            && (GameplayConfig.teleportThroughUnbreakableBlocks || world.getBlock(x, y, z)
                .getBlockHardness(world, x, y, z) >= 0);
    }

    private static boolean teleport(SpellCastContext context, EntityPlayer player, Vec3 destination) {
        World world = context.getWorld();
        int x = MathHelper.floor_double(destination.xCoord), y = MathHelper.floor_double(destination.yCoord),
            z = MathHelper.floor_double(destination.zCoord);
        if (y < 0 || y + player.height >= world.getHeight()
            || !world.checkChunksExist(x - 2, y, z - 2, x + 2, y + 3, z + 2)) return false;
        Entity mount = TetheredTeleport.mount(player);
        Vec3 safe = mount == null ? null : TetheredTeleport.find(player, mount, destination);
        if (safe == null) {
            mount = null;
            safe = TeleportationSpace.find(player, destination);
        }
        if (safe == null || player.getDistanceSq(safe.xCoord, safe.yCoord, safe.zCoord) < 0.01) return false;
        double oldX = player.posX, oldY = player.posY, oldZ = player.posZ;
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.phase_step", 1, 1);
        TetheredTeleport.move(player, mount, safe.xCoord, safe.yCoord, safe.zCoord);
        world.playSoundAtEntity(player, "uraltezauber:spell.phase_step", 1, 1);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, player, oldX, oldY, oldZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, player);
        return true;
    }
}
