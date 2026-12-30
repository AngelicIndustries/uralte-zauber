package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Target age staggers strikes; Lokenzen's Ring adds pursuit and extends the cloud on each strike. */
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
            setPosition(posX + motionX, posY, posZ + motionZ);
            UralteZauber.proxy.updateStormcloud(this);
            return;
        }
        var owner = getOwnerIdentity();
        boolean pursuing = getSpellOwnerEntity() instanceof net.minecraft.entity.player.EntityPlayer player
            && industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.RING_STORMCLOUD);
        if (ticksExisted % 5 == 0) {
            motionX = motionZ = 0;
            if (pursuing) {
                EntityLivingBase nearest = null;
                double best = width * width * 9;
                for (Object value : worldObj.getEntitiesWithinAABB(
                    EntityLivingBase.class,
                    boundingBox.expand(width * 3, width * 3, width * 3))) {
                    EntityLivingBase target = (EntityLivingBase) value;
                    double distance = getDistanceSqToEntity(target);
                    if (target.isEntityAlive() && distance < best && SpellDamage.canAffect(owner, target)) {
                        nearest = target;
                        best = distance;
                    }
                }
                if (nearest != null) {
                    double dx = nearest.posX - posX, dz = nearest.posZ - posZ;
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance > .2) {
                        motionX = dx / distance * .2;
                        motionZ = dz / distance * .2;
                    }
                }
            }
            velocityChanged = true;
        }
        setPosition(posX + motionX, posY, posZ + motionZ);
        for (Object value : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.addCoord(0, -10, 0))) {
            var target = (EntityLivingBase) value;
            double dx = target.posX - posX, dz = target.posZ - posZ;
            if (dx * dx + dz * dz > radius * radius) continue;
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
            if (pursuing) {
                prolongLifetime(40);
                worldObj.setEntityState(this, (byte) 22);
            }
        }
    }

    public static boolean strikeDue(int targetAge) {
        return targetAge % 150 == 0;
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == 22) prolongLifetime(40);
        else super.handleHealthUpdate(status);
    }
}
