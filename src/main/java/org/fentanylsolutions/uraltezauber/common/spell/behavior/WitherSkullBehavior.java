package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellWitherSkull;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

/** Official 1.12 Wither Skull launch behavior using the vanilla projectile. */
public final class WitherSkullBehavior implements SpellBehavior {

    private static final String CAST_SOUND = UralteZauber.MODID + ":spell.wither_skull";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1.1F;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.2F;
    private static final double PLAYER_FORWARD_OFFSET = 1;
    private static final double PLAYER_Y_OFFSET = 1.3;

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
        double baseAcceleration = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.ACCELERATION);
        double acceleration = context.getSource() == SpellCastSource.NPC ? baseAcceleration
            : context.getProfile()
                .scale(BuiltInSpellProperties.ACCELERATION, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(acceleration) || acceleration <= 0) {
            return false;
        }

        Vec3 direction = context.getDirection();
        Vec3 launch = launchPosition(context.getOrigin(), direction);
        EntityLivingBase shooter = context.getCaster();
        EntitySpellWitherSkull skull = new EntitySpellWitherSkull(
            context.getWorld(),
            context.getOwner(),
            shooter,
            launch.xCoord,
            launch.yCoord,
            launch.zCoord,
            direction.xCoord,
            direction.yCoord,
            direction.zCoord,
            acceleration);
        boolean spawned = context.getWorld()
            .spawnEntityInWorld(skull);
        if (spawned) {
            float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
            SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
        }
        return spawned;
    }

    static Vec3 launchPosition(SpellCastOrigin origin, Vec3 direction) {
        if (origin.getCaster() instanceof EntityPlayer player) {
            return playerLaunchPosition(player.posX, player.posY, player.posZ, direction);
        }
        return Vec3.createVectorHelper(origin.getX(), origin.getY(), origin.getZ());
    }

    static Vec3 playerLaunchPosition(double x, double y, double z, Vec3 direction) {
        return Vec3.createVectorHelper(
            x + direction.xCoord * PLAYER_FORWARD_OFFSET,
            y + PLAYER_Y_OFFSET + direction.yCoord * PLAYER_FORWARD_OFFSET,
            z + direction.zCoord * PLAYER_FORWARD_OFFSET);
    }
}
