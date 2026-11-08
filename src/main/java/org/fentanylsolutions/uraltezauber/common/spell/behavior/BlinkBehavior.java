package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellEffectIds;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.transportation.TeleportationSpace;
import org.fentanylsolutions.uraltezauber.common.transportation.TetheredTeleport;

/** Exact base behavior of Wizardry 1.12's Blink spell. */
public final class BlinkBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.blink";

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        if (source == SpellCastSource.DISPENSER || !origin.hasCaster()) {
            return false;
        }
        return source == SpellCastSource.NPC ? origin.getCaster() instanceof EntityLiving
            : origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        return context.getSource() == SpellCastSource.NPC ? castNpc(context) : castPlayer(context);
    }

    private static boolean castPlayer(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer caster)) {
            return false;
        }
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (range <= 0) {
            return false;
        }

        Entity mount = TetheredTeleport.mount(caster);
        SpellRayTrace trace = RayCasting
            .traceBlocks(context.getOrigin(), range, TetheredTeleport.landsOnWater(mount), true);
        MovingObjectPosition hit = trace.getHit();
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return false;
        }

        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        Vec3 destination = Vec3.createVectorHelper(
            hit.blockX + side.offsetX + 0.5,
            hit.blockY + side.offsetY,
            hit.blockZ + side.offsetZ + 0.5);
        Vec3 safe = mount == null ? null : TetheredTeleport.find(caster, mount, destination);
        if (safe == null) {
            mount = null;
            safe = TeleportationSpace.find(caster, destination);
        }
        if (safe == null) {
            return false;
        }

        double departureX = caster.posX;
        double departureY = caster.posY;
        double departureZ = caster.posZ;
        playSound(caster);
        TetheredTeleport.move(caster, mount, safe.xCoord, safe.yCoord, safe.zCoord);
        playSound(caster);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, caster, departureX, departureY, departureZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, caster);
        return true;
    }

    private static boolean castNpc(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityLiving caster)) {
            return false;
        }
        EntityLivingBase target = caster.getAttackTarget();
        if (target == null) {
            return false;
        }
        World world = context.getWorld();
        float angle = (float) (Math.atan2(target.posZ - caster.posZ, target.posX - caster.posX)
            + world.rand.nextDouble() * Math.PI);
        double radius = caster.getDistance(target.posX, target.posY, target.posZ) + world.rand.nextDouble() * 3;
        int x = MathHelper.floor_double(target.posX + MathHelper.sin(angle) * radius);
        int z = MathHelper.floor_double(target.posZ - MathHelper.cos(angle) * radius);
        Integer y = nearestFloor(world, caster, (int) radius);
        if (y == null) {
            return false;
        }

        if (!blocksMovement(world, x, y, z)) {
            y--;
        }
        if (blocksMovement(world, x, y + 1, z) || blocksMovement(world, x, y + 2, z)) {
            return false;
        }

        double departureX = caster.posX;
        double departureY = caster.posY;
        double departureZ = caster.posZ;
        playSound(caster);
        caster.setPositionAndUpdate(x + 0.5, y + 1, z + 0.5);
        playSound(caster);
        caster.swingItem();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.BLINK, caster, departureX, departureY, departureZ);
        UralteZauberNetwork.sendSpellEntityEffect(SpellEffectIds.BLINK_ARRIVAL, caster);
        return true;
    }

    /** Ports getNearestFloor's lower-first, double-sided surface scan. */
    private static Integer nearestFloor(World world, EntityLiving caster, int range) {
        int x = MathHelper.floor_double(caster.posX);
        int originY = MathHelper.floor_double(caster.posY);
        int z = MathHelper.floor_double(caster.posZ);
        Integer surface = null;
        int currentBest = Integer.MAX_VALUE;
        for (int offset = -range; offset <= range && offset < currentBest; offset++) {
            int y = originY + offset;
            if (blocksMovement(world, x, y, z) && !blocksMovement(world, x, y + 1, z)) {
                surface = y + 1;
                currentBest = Math.abs(offset);
            }
        }
        return surface;
    }

    private static boolean blocksMovement(World world, int x, int y, int z) {
        Material material = world.getBlock(x, y, z)
            .getMaterial();
        return material.blocksMovement();
    }

    private static void playSound(EntityLivingBase caster) {
        caster.worldObj.playSoundAtEntity(caster, CAST_SOUND, 1, 1);
    }
}
