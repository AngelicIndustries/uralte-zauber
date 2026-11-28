package industries.angelic.uraltezauber.common.entity;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Bounded, unrecoverable native skeleton arrow, retaining the controlling player's protection identity. */
public final class EntityPossessionArrow extends EntitySkeletonMinionArrow {

    public EntityPossessionArrow(World world) {
        super(world);
    }

    public EntityPossessionArrow(World world, OwnerIdentity owner) {
        this(world);
        setOwner(owner);
        shootingEntity = owner.getEntity();
        setDamage(2);
    }

    @Override
    protected ResourceLocation damageSpellId() {
        return SpellIds.POSSESSION;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && ticksExisted > 600) setDead();
    }
}
