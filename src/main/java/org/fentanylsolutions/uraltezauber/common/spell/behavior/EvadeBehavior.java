package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class EvadeBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player) || !player.onGround) return false;
        double speed = context.getProfile()
            .scale(BuiltInSpellProperties.EVADE_VELOCITY, BuiltInSpellModifiers.POTENCY);
        if (!Double.isFinite(speed) || speed <= 0 || speed > 3.9) return false;
        float strafe = player.moveStrafing;
        if (Math.abs(strafe) < 0.01) {
            // Server-side movement is a useful fallback for scrolls and commands.
            double yaw = Math.toRadians(player.rotationYaw);
            strafe = (float) (player.motionX * Math.cos(yaw) + player.motionZ * Math.sin(yaw));
        }
        int sign = Math.abs(strafe) < 0.01 ? (player.getRNG()
            .nextBoolean() ? 1 : -1) : strafe > 0 ? 1 : -1;
        Vec3 impulse = sideways(player.rotationYaw, sign, speed);
        player.addVelocity(impulse.xCoord, 0.25, impulse.zCoord);
        syncVelocity(player);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.EVADE, player);
        return true;
    }

    static Vec3 sideways(float yaw, int sign, double speed) {
        double angle = Math.toRadians(yaw);
        return Vec3.createVectorHelper(Math.cos(angle) * sign * speed, 0, Math.sin(angle) * sign * speed);
    }

    public static void syncVelocity(EntityLivingBase entity) {
        entity.velocityChanged = true;
        if (entity instanceof EntityPlayerMP player)
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(entity));
    }
}
