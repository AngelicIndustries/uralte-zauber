package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Stationary singularity. Base spell affects living targets, not blocks (the latter needs a deferred artefact). */
public final class EntityBlackHole extends EntityTimedArea {

    public EntityBlackHole(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) radius);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            if (remaining(0) > 40) for (int i = 0; i < 5; i++) worldObj.spawnParticle(
                "portal",
                posX,
                posY,
                posZ,
                (rand.nextDouble() - 0.5) * 4,
                (rand.nextDouble() - 0.5) * 4 - 1,
                (rand.nextDouble() - 0.5) * 4);
            return;
        }
        if (remaining(0) == 75) playSound("uraltezauber:entity.black_hole.vanish", 1.5F, 1);
        else if (ticksExisted % 80 == 1 && remaining(0) > 80)
            playSound("uraltezauber:entity.black_hole.ambient", 1.5F, 1);
        double r = radius * 2;
        var owner = getOwnerIdentity();
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(posX - r, posY - r, posZ - r, posX + r, posY + r, posZ + r))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (!target.isEntityAlive() || target.getDistanceSq(posX, posY, posZ) > r * r
                || !SpellDamage.canAffect(owner, target)) continue;
            if (SpellMovement.canMove(owner, target)) {
                target.motionX = pull(target.motionX, posX - target.posX);
                target.motionY = pull(target.motionY + 0.08, posY - target.posY);
                target.motionZ = pull(target.motionZ, posZ - target.posZ);
                target.fallDistance = 0;
                target.velocityChanged = true;
                if (target instanceof EntityPlayerMP player)
                    player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
            }
            if (target.getDistanceSq(posX, posY, posZ) <= 4) SpellDamage
                .attackIndirectWithoutKnockback(SpellIds.BLACK_HOLE, this, owner, target, power, SpellDamageType.MAGIC);
        }
    }

    static double pull(double velocity, double delta) {
        return delta > 0 && velocity < 1 ? velocity + 0.075 : delta < 0 && velocity > -1 ? velocity - 0.075 : velocity;
    }
}
