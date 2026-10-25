package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;

/** Shared gentle homing with a server-selected target, mirrored by clients without client-side ally guesses. */
final class SeekingRingGuidance {

    private static final int TARGET_WATCHER = 29;
    private final Entity projectile;
    private boolean enabled;

    SeekingRingGuidance(Entity projectile) {
        this.projectile = projectile;
        projectile.getDataWatcher()
            .addObject(TARGET_WATCHER, Integer.valueOf(-1));
    }

    void tick(Entity owner) {
        // These already have stronger native guidance. Do not fight it or double their steering.
        if (projectile.isDead || projectile instanceof EntityHomingSpark || projectile instanceof EntityLightningDisc)
            return;
        EntityLivingBase target = null;
        if (!projectile.worldObj.isRemote) {
            if (projectile.ticksExisted <= 1 || projectile.ticksExisted % 5 == 0)
                enabled = owner instanceof EntityPlayer player
                    && ArtefactAccess.isActive(player, ModItems.RING_SEEKING);
            if (enabled && owner != null) target = acquire(owner);
            int id = target == null ? -1 : target.getEntityId();
            if (id != projectile.getDataWatcher()
                .getWatchableObjectInt(TARGET_WATCHER))
                projectile.getDataWatcher()
                    .updateObject(TARGET_WATCHER, Integer.valueOf(id));
        } else {
            Entity watched = projectile.worldObj.getEntityByID(
                projectile.getDataWatcher()
                    .getWatchableObjectInt(TARGET_WATCHER));
            if (watched instanceof EntityLivingBase living) target = living;
        }
        if (target == null || !target.isEntityAlive()) return;
        Vec3 velocity = Vec3.createVectorHelper(projectile.motionX, projectile.motionY, projectile.motionZ);
        Vec3 offset = Vec3.createVectorHelper(
            target.posX - projectile.posX,
            target.boundingBox.minY + target.height * .5 - projectile.posY,
            target.posZ - projectile.posZ);
        Vec3 guided = EntityHomingSpark.guidedVelocity(velocity, offset);
        projectile.motionX = guided.xCoord;
        projectile.motionY = guided.yCoord;
        projectile.motionZ = guided.zCoord;
    }

    private EntityLivingBase acquire(Entity owner) {
        Vec3 start = Vec3.createVectorHelper(projectile.posX, projectile.posY, projectile.posZ);
        Vec3 end = start.addVector(projectile.motionX * 5, projectile.motionY * 5, projectile.motionZ * 5);
        // 1.7's DDA ray trace mutates its start vector; keep the guidance segment intact.
        var block = projectile.worldObj.func_147447_a(
            Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord),
            Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord),
            false,
            true,
            false);
        if (block != null) end = block.hitVec;
        var candidates = new ArrayList<EntityLivingBase>();
        for (Object value : projectile.worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            projectile.boundingBox.addCoord(projectile.motionX * 5, projectile.motionY * 5, projectile.motionZ * 5)
                .expand(2, 2, 2))) {
            EntityLivingBase living = (EntityLivingBase) value;
            if (living != owner && !SpellRelations.isAllied(owner, living) && SpellDamage.canAffect(owner, living))
                candidates.add(living);
        }
        return EntityHomingSpark.nearestTarget(start, end, candidates, 2);
    }
}
