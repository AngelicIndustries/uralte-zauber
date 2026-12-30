package industries.angelic.uraltezauber.common.entity;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Normal ballistic arrows, with persistent protection identity and no recoverable items. */
public final class EntityRainArrow extends EntitySkeletonMinionArrow {

    private long expiresAt;
    private boolean extra;

    public EntityRainArrow(World world) {
        super(world);
    }

    public EntityRainArrow(World world, OwnerIdentity owner, double damage) {
        this(world, owner, damage, false);
    }

    EntityRainArrow(World world, OwnerIdentity owner, double damage, boolean extra) {
        this(world);
        this.extra = extra;
        setOwner(owner);
        shootingEntity = owner.getEntity();
        setDamage(damage);
        expiresAt = world.getTotalWorldTime() + 600;
    }

    /** Keep one arrow per tick on the ground as before. Only the extra arrows fade soon after landing. */
    public boolean shouldExpireInGround(int ticksInGround) {
        return extra && ticksInGround >= 40;
    }

    @Override
    protected ResourceLocation damageSpellId() {
        return SpellIds.ARROW_RAIN;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && worldObj.getTotalWorldTime() >= expiresAt) setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setLong("expiresAt", expiresAt);
        nbt.setBoolean("extra", extra);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        expiresAt = nbt.getLong("expiresAt");
        extra = nbt.getBoolean("extra");
    }
}
