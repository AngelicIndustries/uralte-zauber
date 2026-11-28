package industries.angelic.uraltezauber.common.spell.behavior;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MovingObjectPosition;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellRounding;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.entity.EntityMagicSlime;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Official Slime ray and temporary victim-mounted magical slime. */
public final class SlimeBehavior extends RaySpellBehavior {

    private static final String SHOOT_SOUND = UralteZauber.MODID + ":spell.slime.shoot";
    private static final String SQUELCH_SOUND = UralteZauber.MODID + ":spell.slime.squelch";

    @Override
    protected boolean onEntityHit(SpellCastContext context, SpellRayTrace trace, Entity target) {
        if (!(target instanceof EntityLivingBase living) || target instanceof EntityMagicSlime) {
            return true;
        }
        if (target instanceof EntitySlime) {
            if (context.getCaster() instanceof EntityPlayer player) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "message.uraltezauber.spell.resist",
                        living.getCommandSenderName(),
                        new ChatComponentTranslation("spell.uraltezauber.slime")));
            }
            return true;
        }
        if (hasOccupiedRiderSlot(living) || !SpellDamage.canAffect(context.getOwner(), living)) {
            return true;
        }

        int lifetime = context.getProfile()
            .scale(BuiltInSpellProperties.DURATION, BuiltInSpellModifiers.DURATION, SpellRounding.FLOOR);
        if (lifetime <= 0) {
            return false;
        }

        EntityMagicSlime slime = new EntityMagicSlime(context.getWorld(), context.getOwner(), living, lifetime);
        if (!context.getWorld()
            .spawnEntityInWorld(slime)) {
            slime.mountEntity(null);
        }
        return true;
    }

    @Override
    protected boolean onBlockHit(SpellCastContext context, SpellRayTrace trace, MovingObjectPosition hit) {
        return false;
    }

    @Override
    protected boolean onMiss(SpellCastContext context, SpellRayTrace trace) {
        return true;
    }

    @Override
    protected void afterSuccessfulCast(SpellCastContext context, SpellRayTrace trace) {
        UralteZauberNetwork.sendSpellRayEffect(
            SpellIds.SLIME,
            RayCasting.visualTrace(context.getOrigin(), trace),
            context.getCaster(),
            context.getWorld().provider.dimensionId);
        SpellBehaviorEffects.playSound(context, SHOOT_SOUND, 1, 1);
        SpellBehaviorEffects.playSound(context, SQUELCH_SOUND, 1, 1);
    }

    static boolean hasOccupiedRiderSlot(EntityLivingBase target) {
        return target.riddenByEntity != null;
    }
}
