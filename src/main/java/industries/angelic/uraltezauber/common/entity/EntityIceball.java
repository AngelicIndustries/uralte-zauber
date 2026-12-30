package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** A fast, gravity-free snowball cloud, distinct from the ballistic Ice Shard. */
public final class EntityIceball extends EntityMagicProjectile {

    private float damage;
    private int duration, strength;
    private long expiresAt;

    public EntityIceball(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    public EntityIceball(World world, EntityLivingBase caster) {
        super(world, caster);
        setSize(0.5F, 0.5F);
    }

    public EntityIceball(World world, OwnerIdentity owner, double x, double y, double z) {
        super(world, owner, x, y, z);
        setSize(0.5F, 0.5F);
    }

    public float getSpellDamage() {
        return damage;
    }

    public void configure(float damage, int duration, int strength, Vec3 direction, double range) {
        this.damage = requireNonNegativeFinite(damage, "damage");
        this.duration = Math.max(0, duration);
        this.strength = Math.max(0, Math.min(255, strength));
        if (!Double.isFinite(range) || range <= 0 || range > 128)
            throw new IllegalArgumentException("Iceball range must be within (0,128]");
        expiresAt = worldObj.getTotalWorldTime() + 16;
        setThrowableHeading(direction.xCoord, direction.yCoord, direction.zCoord, (float) (range / 16), 0);
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!worldObj.isRemote && (expiresAt <= 0 || worldObj.getTotalWorldTime() >= expiresAt)) setDead();
        if (worldObj.isRemote && !isDead) UralteZauber.proxy.spawnIceballTrail(this);
    }

    @Override
    protected void onImpact(MovingObjectPosition hit) {
        if (worldObj.isRemote) return;
        if (hit.entityHit != null) {
            if (SpellDamage.canAffect(this, hit.entityHit)
                && !SpellDamage.isImmune(SpellDamageType.FROST, hit.entityHit)) {
                SpellDamage.attackIndirectProjectile(
                    SpellIds.ICEBALL,
                    this,
                    this,
                    hit.entityHit,
                    damage,
                    SpellDamageType.FROST);
                if (hit.entityHit instanceof EntityLivingBase living && ModPotions.frost != null)
                    living.addPotionEffect(new PotionEffect(ModPotions.frost.id, duration, strength));
            }
        } else if (hit.sideHit == 1) {
            int x = hit.blockX, y = hit.blockY + 1, z = hit.blockZ;
            if (worldObj.blockExists(x, y, z) && worldObj.isSideSolid(x, y - 1, z, ForgeDirection.UP)
                && worldObj.getTileEntity(x, y, z) == null
                && worldObj.getBlock(x, y, z)
                    .isReplaceable(worldObj, x, y, z))
                SpellBlockPlacement.place(
                    getThrower(),
                    OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity()),
                    worldObj,
                    x,
                    y,
                    z,
                    1,
                    Blocks.snow_layer,
                    0);
        }
        playSound("uraltezauber:entity.iceball.hit", 2, 0.8F + rand.nextFloat() * 0.3F);
        UralteZauberNetwork.sendSpellAreaEffect(
            SpellIds.ICEBALL,
            worldObj,
            hit.hitVec.xCoord,
            hit.hitVec.yCoord,
            hit.hitVec.zCoord,
            0.6);
        setDead();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setFloat("damage", damage);
        tag.setInteger("duration", duration);
        tag.setInteger("strength", strength);
        tag.setLong("expiresAt", expiresAt);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        damage = requireNonNegativeFinite(tag.getFloat("damage"), "damage");
        duration = Math.max(0, tag.getInteger("duration"));
        strength = Math.max(0, Math.min(255, tag.getInteger("strength")));
        expiresAt = tag.getLong("expiresAt");
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeLong(expiresAt);
        buffer.writeFloat(damage);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        expiresAt = buffer.readLong();
        if (buffer.isReadable()) damage = requireNonNegativeFinite(buffer.readFloat(), "damage");
    }
}
