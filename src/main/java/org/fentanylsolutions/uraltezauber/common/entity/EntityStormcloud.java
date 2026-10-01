package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** A stationary thunderhead. Target age staggers strikes naturally rather than hitting every creature at once. */
public final class EntityStormcloud extends EntityTimedArea {

    public EntityStormcloud(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), 2);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            UralteZauber.proxy.updateStormcloud(this);
            return;
        }
        var owner = getOwnerIdentity();
        for (Object value : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.addCoord(0, -10, 0))) {
            var target = (EntityLivingBase) value;
            if (!target.isEntityAlive() || !strikeDue(target.ticksExisted) || !SpellDamage.canAffect(owner, target))
                continue;
            SpellDamage
                .attackIndirectWithoutKnockback(SpellIds.STORMCLOUD, this, owner, target, power, SpellDamageType.SHOCK);
            Vec3 start = Vec3.createVectorHelper(target.posX, posY + height / 2, target.posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height / 2, target.posZ);
            Vec3 delta = start.subtract(end);
            double distance = delta.lengthVector();
            if (distance > 1e-4) UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.STORMCLOUD,
                new SpellRayTrace(start, delta.normalize(), new MovingObjectPosition(target), distance),
                worldObj.provider.dimensionId);
            target.playSound("uraltezauber:entity.stormcloud.thunder", 1, 1.6F);
            target.playSound("uraltezauber:entity.stormcloud.attack", 1, 1);
        }
    }

    public static boolean strikeDue(int targetAge) {
        return targetAge % 150 == 0;
    }
}
