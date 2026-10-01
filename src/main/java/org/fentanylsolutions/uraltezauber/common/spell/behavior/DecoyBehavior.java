package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityDecoy;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

public final class DecoyBehavior implements SpellBehavior {

    @Override
    public boolean supportsOrigin(SpellCastOrigin origin) {
        return origin.hasCaster();
    }

    @Override
    @SuppressWarnings("unchecked")
    public boolean cast(SpellCastContext context) {
        if (!context.hasCaster()) return false;
        EntityLivingBase caster = context.requireCaster();
        EntityDecoy decoy = new EntityDecoy(context.getWorld());
        int lifetime = context.getProfile()
            .getDefinition()
            .getBaseProperties()
            .require(BuiltInSpellProperties.DECOY_LIFETIME);
        double chance = Math.min(
            1,
            context.getProfile()
                .scale(BuiltInSpellProperties.MOB_TRICK_CHANCE, BuiltInSpellModifiers.POTENCY));
        if (lifetime <= 0) return false;
        decoy.initialize(context.getOwner(), lifetime, 1, 1);
        decoy.setPosition(caster.posX, caster.boundingBox.minY, caster.posZ);
        SummonMasterCreatureBehavior.align(decoy, caster.rotationYaw);
        if (!context.getWorld()
            .spawnEntityInWorld(decoy)) return false;
        double angle = Math.toRadians(caster.rotationYaw), sign = (caster.getEntityId() & 1) == 0 ? 1 : -1;
        decoy.motionX = Math.cos(angle) * 0.3 * sign;
        decoy.motionZ = Math.sin(angle) * 0.3 * sign;
        caster.addVelocity(-decoy.motionX, 0, -decoy.motionZ);
        caster.velocityChanged = true;
        if (caster instanceof EntityPlayerMP player)
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        List<EntityLiving> mobs = context.getWorld()
            .getEntitiesWithinAABB(EntityLiving.class, caster.boundingBox.expand(16, 16, 16));
        for (EntityLiving mob : mobs) {
            if (mob == decoy || mob.getDistanceSqToEntity(caster) > 256
                || !SpellDamage.canAffect(context.getOwner(), mob)
                || context.getWorld().rand.nextDouble() >= chance) continue;
            if (mob.getAttackTarget() == caster) mob.setAttackTarget(decoy);
            if (mob instanceof net.minecraft.entity.EntityCreature creature && creature.getEntityToAttack() == caster)
                creature.setTarget(decoy);
        }
        SpellBehaviorEffects.playSound(context, "uraltezauber:spell.decoy", 1, 1);
        return true;
    }
}
