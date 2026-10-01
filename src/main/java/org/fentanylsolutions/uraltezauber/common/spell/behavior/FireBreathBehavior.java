package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellRounding;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class FireBreathBehavior extends ContinuousRaySpellBehavior {

    private static final int DAMAGE_INTERVAL = 10;

    @Override
    protected boolean onEntityHit(ContinuousSpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        if (SpellDamage.isImmune(SpellDamageType.FIRE, living)) {
            if (context.getCastingTick() == 1 && context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.fire_breath")));
            }
        } else if (context.getCastingTick() % DAMAGE_INTERVAL == 0) {
            int burnDuration = context.getProfile()
                .scale(BuiltInSpellProperties.BURN_DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
            living.setFire(burnDuration);
            float damage = (float) context.getProfile()
                .scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY);
            SpellDamage.attackDirectWithoutKnockback(
                SpellIds.FIRE_BREATH,
                context.getOwner(),
                living,
                damage,
                SpellDamageType.FIRE);
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(ContinuousSpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        int x = hit.blockX + net.minecraft.util.Facing.offsetsXForSide[hit.sideHit];
        int y = hit.blockY + net.minecraft.util.Facing.offsetsYForSide[hit.sideHit];
        int z = hit.blockZ + net.minecraft.util.Facing.offsetsZForSide[hit.sideHit];
        return context.getWorld()
            .isAirBlock(x, y, z) && net.minecraft.init.Blocks.fire.canPlaceBlockAt(context.getWorld(), x, y, z)
            && org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement
                .place(context.getOrigin(), x, y, z, hit.sideHit, net.minecraft.init.Blocks.fire, 0);
    }

    @Override
    protected boolean onMiss(ContinuousSpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulTick(ContinuousSpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.FIRE_BREATH,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
    }
}
