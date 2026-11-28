package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class EntityHealingAura extends EntityTimedArea {

    public EntityHealingAura(World world) {
        super(world);
        resize();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            industries.angelic.uraltezauber.UralteZauber.proxy.spawnHealingAuraParticles(this);
            return;
        }
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, boundingBox);
        for (EntityLivingBase target : targets) {
            double dx = target.posX - posX, dz = target.posZ - posZ;
            if (dx * dx + dz * dz > radius * radius || !target.isEntityAlive()) continue;
            boolean ally = getSpellOwnerId().equals(target.getUniqueID())
                || SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
            if (ally) {
                if (target.ticksExisted % 5 == 0 && target.getHealth() < target.getMaxHealth()) target.heal(healing);
            } else if (target.isEntityUndead() && ticksExisted % 10 == 1) SpellDamage.attackDirectWithoutKnockback(
                SpellIds.HEALING_AURA,
                getOwnerIdentity(),
                target,
                power,
                SpellDamageType.RADIANT);
        }
        if (ticksExisted % 25 == 1) playSound("uraltezauber:entity.healing_aura.ambient", 0.1F, 1);
    }
}
