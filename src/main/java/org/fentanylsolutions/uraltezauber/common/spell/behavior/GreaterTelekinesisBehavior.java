package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLevitatingSpellBlock;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockBreaking;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class GreaterTelekinesisBehavior implements ContinuousSpellBehavior {

    // Server-only sessions; weak values avoid keeping the caster alive through a held owned entity.
    private final Map<EntityLivingBase, WeakReference<Entity>> held = Collections.synchronizedMap(new WeakHashMap<>());

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.getCaster() instanceof EntityPlayer;
    }

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return supportsOrigin(origin);
    }

    @Override
    public boolean castTick(ContinuousSpellCastContext context) {
        if (!supportsOrigin(context.getOrigin()) || context.getWorld().isRemote) return false;
        EntityLivingBase caster = context.requireCaster();
        if (context.getCastingTick() == 0) held.remove(caster);
        WeakReference<Entity> reference = held.get(caster);
        if (reference != null) {
            Entity target = reference.get();
            if (target == null || target.isDead
                || target.worldObj != context.getWorld()
                || caster.getDistanceSqToEntity(target) > 64 * 64
                || !moveTarget(context, target)) return false;
        } else {
            double range = context.getProfile()
                .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
            if (!Double.isFinite(range) || range <= 0) return false;
            SpellRayTrace trace = RayCasting.trace(context.getOrigin(), range, false, true, .4F, false);
            MovingObjectPosition hit = trace.getHit();
            if (hit == null) return false;
            if (hit.entityHit != null) {
                if (!moveTarget(context, hit.entityHit)) return false;
                held.put(caster, new WeakReference<>(hit.entityHit));
            } else if (hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK || !liftBlock(context, hit)) {
                return false;
            }
        }
        Entity target = held.get(caster)
            .get();
        Vec3 start = Vec3.createVectorHelper(context.getX(), context.getY(), context.getZ());
        Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height / 2, target.posZ);
        Vec3 delta = start.subtract(end);
        double distance = delta.lengthVector();
        afterSuccessfulTick(
            context,
            new SpellRayTrace(
                start,
                distance > 1e-6 ? delta.normalize() : context.getDirection(),
                new MovingObjectPosition(target),
                distance));
        return true;
    }

    @Override
    public void finishCasting(ContinuousSpellCastContext context) {
        held.remove(context.requireCaster());
    }

    private boolean moveTarget(ContinuousSpellCastContext context, Entity target) {
        if (!(target instanceof EntityLivingBase || target instanceof EntityLevitatingSpellBlock
            || target instanceof EntityTNTPrimed)) return false;
        if (target instanceof EntityLivingBase living ? !SpellMovement.canMove(context.getOwner(), living)
            : !SpellProtections.canMove(context.getOwner(), target)) return false;
        var p = context.getProfile()
            .getDefinition()
            .getBaseProperties();
        double hold = p.require(BuiltInSpellProperties.HOLD_RANGE), throwSpeed = context.getProfile()
            .scale(BuiltInSpellProperties.THROW_VELOCITY, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(hold) || hold <= 0
            || hold > 32
            || !Double.isFinite(throwSpeed)
            || throwSpeed < 0
            || throwSpeed > 3.9) return false;
        if (target instanceof EntityLevitatingSpellBlock block) block.suspend(context.getOwner());
        Vec3 look = context.getDirection();
        if (context.requireCaster()
            .isSneaking()) {
            target.motionX = bounded(target.motionX + look.xCoord * throwSpeed);
            target.motionY = bounded(target.motionY + look.yCoord * throwSpeed);
            target.motionZ = bounded(target.motionZ + look.zCoord * throwSpeed);
            context.requireCaster()
                .swingItem();
        } else {
            double gravity = target instanceof EntityLivingBase ? .08 : .04;
            target.motionX = heldVelocity(target.motionX, context.getX() + look.xCoord * hold - target.posX);
            target.motionY = heldVelocity(
                target.motionY + gravity,
                context.getY() + look.yCoord * hold - target.boundingBox.minY - target.height / 2);
            target.motionZ = heldVelocity(target.motionZ, context.getZ() + look.zCoord * hold - target.posZ);
        }
        target.fallDistance = 0;
        target.velocityChanged = true;
        if (target instanceof EntityPlayerMP player)
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        return true;
    }

    public static double heldVelocity(double current, double error) {
        return bounded(current * .2 + error * .8);
    }

    private static double bounded(double speed) {
        return Double.isFinite(speed) ? Math.max(-3.9, Math.min(3.9, speed)) : 0;
    }

    private boolean liftBlock(ContinuousSpellCastContext context, MovingObjectPosition hit) {
        var world = context.getWorld();
        int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
        var block = world.getBlock(x, y, z);
        int metadata = world.getBlockMetadata(x, y, z);
        // Never detach an inventory/machine: vanilla break callbacks can drop contents before the carrier exists.
        if (!block.getMaterial()
            .isSolid() || block.hasTileEntity(metadata)
            || Item.getItemFromBlock(block) == null
            || world.getTileEntity(x, y, z) != null
            || !SpellBlockBreaking.canBreak(context.getOwner(), world, x, y, z)) return false;
        if (world.getBlock(x, y, z) != block || world.getBlockMetadata(x, y, z) != metadata
            || world.getTileEntity(x, y, z) != null) return false;
        float damage = (float) context.getProfile()
            .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
        if (!Float.isFinite(damage)) return false;
        var carrier = new EntityLevitatingSpellBlock(world);
        carrier.initialize(context.getOwner(), x + .5, y, z + .5, 600, .49, damage, 0);
        carrier.configure(block, metadata);
        if (!world.spawnEntityInWorld(carrier)) return false;
        // Revalidate after entity-join hooks too. Removal happens only after successful spawn, without drops.
        if (world.getBlock(x, y, z) != block || world.getBlockMetadata(x, y, z) != metadata
            || world.getTileEntity(x, y, z) != null
            || !world.setBlockToAir(x, y, z)) {
            carrier.setDead();
            return false;
        }
        carrier.markDetached();
        held.put(context.requireCaster(), new WeakReference<>(carrier));
        if (!moveTarget(context, carrier)) {
            held.remove(context.requireCaster());
            carrier.setDead();
            return false;
        }
        return true;
    }

    private void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.GREATER_TELEKINESIS,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }
}
