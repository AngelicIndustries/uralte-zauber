package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.util.Facing;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class IgniteBehavior extends RaySpellBehavior {

    private static final String CAST_SOUND = "fire.ignite";
    private static final float CAST_SOUND_VOLUME = 1;
    private static final float CAST_SOUND_PITCH = 1;
    private static final float CAST_SOUND_PITCH_VARIATION = 0.4F;
    private static final double PARTICLE_SPACING = 0.85;
    private static final double PARTICLE_JITTER = 0.1;

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return false;
        }
        if (!living.isImmuneToFire()) {
            int duration = context.getProfile()
                .scale(BuiltInSpellProperties.BURN_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            // A target at home in Eldorn burns for less, one estranged from it for longer
            double affinity = org.fentanylsolutions.uraltezauber.common.magic.MobMagic
                .affinity(living, org.fentanylsolutions.uraltezauber.common.magic.MagicElement.ELDORN);
            if (duration > 0) living.setFire(Math.max(1, (int) Math.floor(duration / affinity)));
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        int x = hit.blockX + Facing.offsetsXForSide[hit.sideHit];
        int y = hit.blockY + Facing.offsetsYForSide[hit.sideHit];
        int z = hit.blockZ + Facing.offsetsZForSide[hit.sideHit];
        if (!context.getWorld()
            .isAirBlock(x, y, z) || !Blocks.fire.canPlaceBlockAt(context.getWorld(), x, y, z)) {
            return false;
        }
        return SpellBlockPlacement.place(context.getOrigin(), x, y, z, hit.sideHit, Blocks.fire, 0);
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        if (context.getWorld() instanceof WorldServer world) {
            spawnFlameRay(world, RayCasting.visualTrace(context.getOrigin(), trace));
        }
        float pitch = CAST_SOUND_PITCH + CAST_SOUND_PITCH_VARIATION * (context.getWorld().rand.nextFloat() - 0.5F);
        SpellBehaviorEffects.playSound(context, CAST_SOUND, CAST_SOUND_VOLUME, pitch);
    }

    private static void spawnFlameRay(WorldServer world, SpellRayTrace trace) {
        Vec3 origin = trace.getOrigin();
        Vec3 direction = trace.getDirection();
        for (double distance = PARTICLE_SPACING; distance <= trace.getDistance(); distance += PARTICLE_SPACING) {
            double x = origin.xCoord + distance * direction.xCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double y = origin.yCoord + distance * direction.yCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            double z = origin.zCoord + distance * direction.zCoord
                + PARTICLE_JITTER * (world.rand.nextDouble() * 2 - 1);
            world.func_147487_a("flame", x, y, z, 1, 0, 0, 0, 0);
        }
    }
}
