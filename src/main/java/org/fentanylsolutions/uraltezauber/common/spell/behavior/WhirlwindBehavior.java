package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official Whirlwind ray and directional launch. */
public final class WhirlwindBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.whirlwind";
    private static final float CAST_SOUND_VOLUME = 0.8F;
    private static final float CAST_SOUND_PITCH = 0.7F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living)) {
            return false;
        }
        if (!SpellMovement.canMove(context, living)) {
            if (context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.whirlwind")));
            }
            return false;
        }

        Vec3 origin = visualOrigin(context, trace);
        Vec3 targetEyes = targetEyes(living);
        double velocity = context.getProfile()
            .scale(BuiltInSpellProperties.REPULSION_VELOCITY, BuiltInSpellModifiers.POTENCY);
        Vec3 launchVelocity = calculateLaunchVelocity(origin, targetEyes, velocity);
        if (launchVelocity == null) {
            return false;
        }

        living.motionX = launchVelocity.xCoord;
        living.motionY = launchVelocity.yCoord;
        living.motionZ = launchVelocity.zCoord;
        living.velocityChanged = true;
        if (living instanceof EntityPlayerMP player) {
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return false;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        Entity target = trace.getHit() == null ? null : trace.getHit().entityHit;
        if (!(target instanceof EntityLivingBase living)) {
            return;
        }

        Vec3 origin = visualOrigin(context, trace);
        Vec3 direction = calculateDirection(origin, targetEyes(living));
        if (direction != null) {
            double distance = living.getDistance(origin.xCoord, origin.yCoord, origin.zCoord);
            UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.WHIRLWIND,
                new SpellRayTrace(origin, direction, trace.getHit(), distance),
                context.getCaster(),
                context.getWorld().provider.dimensionId);
        }
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }

    static Vec3 calculateLaunchVelocity(Vec3 origin, Vec3 targetEyes, double repulsionVelocity) {
        if (!Double.isFinite(repulsionVelocity) || repulsionVelocity < 0) {
            throw new IllegalArgumentException("Repulsion velocity must be a non-negative finite number");
        }
        Vec3 direction = calculateDirection(origin, targetEyes);
        return direction == null ? null
            : Vec3.createVectorHelper(
                direction.xCoord * repulsionVelocity,
                direction.yCoord * repulsionVelocity + 1,
                direction.zCoord * repulsionVelocity);
    }

    private static Vec3 calculateDirection(Vec3 origin, Vec3 targetEyes) {
        double x = targetEyes.xCoord - origin.xCoord;
        double y = targetEyes.yCoord - origin.yCoord;
        double z = targetEyes.zCoord - origin.zCoord;
        double lengthSquared = x * x + y * y + z * z;
        if (!Double.isFinite(lengthSquared) || lengthSquared < 1.0E-12) {
            return null;
        }
        double inverseLength = 1 / Math.sqrt(lengthSquared);
        return Vec3.createVectorHelper(x * inverseLength, y * inverseLength, z * inverseLength);
    }

    private static Vec3 visualOrigin(SpellCastContext context, SpellRayTrace trace) {
        return RayCasting.visualTrace(context.getOrigin(), trace)
            .getOrigin();
    }

    private static Vec3 targetEyes(EntityLivingBase target) {
        return Vec3.createVectorHelper(target.posX, target.posY + target.getEyeHeight(), target.posZ);
    }
}
