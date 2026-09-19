package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;

/** A witch's splash poison, with the same ownership/protection gate as other spell projectiles. */
public final class EntityPossessionPotion extends EntityMagicProjectile {

    public EntityPossessionPotion(World world) {
        super(world);
    }

    public EntityPossessionPotion(World world, OwnerIdentity owner) {
        super(world, owner, 0, 0, 0);
    }

    @Override
    protected int getLifetime() {
        return 200;
    }

    @Override
    protected float getGravityVelocity() {
        return .05F;
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        for (Object object : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(4, 2, 4))) {
            var target = (EntityLivingBase) object;
            double distance = getDistanceToEntity(target);
            if (distance >= 4 || !target.isEntityAlive() || !SpellDamage.canAffect(this, target)) continue;
            int duration = (int) Math.round((hit.entityHit == target ? 1 : 1 - distance / 4) * 140);
            if (duration > 20) target.addPotionEffect(new PotionEffect(Potion.poison.id, duration, 0));
        }
        worldObj.playAuxSFX(2002, (int) Math.floor(posX), (int) Math.floor(posY), (int) Math.floor(posZ), 16388);
        setDead();
    }
}
