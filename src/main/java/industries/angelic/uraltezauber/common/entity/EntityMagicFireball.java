package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import io.netty.buffer.ByteBuf;

/** Official 1.12 Wizardry fireball flight, impact, and redirection behavior. */
public class EntityMagicFireball extends EntityMagicProjectile {

    public static final int SPELL_LIFETIME = 16;
    public static final int REDIRECTED_LIFETIME = 160;

    private static final String DAMAGE_KEY = "damage";
    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String LIFETIME_KEY = "lifetime";
    private static final byte FLUID_REACTION_STATUS = 40;

    private float damage = 5;
    private int burnDuration = 5;
    private int lifetime = SPELL_LIFETIME;
    private String intersectingConfiguredFluid;
    private DispenserLaunch dispenserLaunch;

    public EntityMagicFireball(World world) {
        super(world);
        setSize(0.5F, 0.5F);
    }

    public EntityMagicFireball(World world, EntityLivingBase caster, float damage, int burnDuration) {
        super(world, caster);
        setSize(0.5F, 0.5F);
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
    }

    public EntityMagicFireball(World world, OwnerIdentity owner, double x, double y, double z, float damage,
        int burnDuration) {
        super(world, owner, x, y, z);
        setSize(0.5F, 0.5F);
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
    }

    void rememberDispenserLaunch() {
        dispenserLaunch = new DispenserLaunch(this);
    }

    @Override
    public void onUpdate() {
        if (dispenserLaunch != null && ticksExisted > 1) {
            if (ticksExisted == 2) dispenserLaunch.correctOvershoot(this);
            dispenserLaunch = null;
        }
        super.onUpdate();
        if (dispenserLaunch != null) dispenserLaunch.correctOvershoot(this);
        if (!isDead && !worldObj.isRemote) {
            updateConfiguredFluidReaction();
        }
        if (!isDead && worldObj.isRemote) {
            UralteZauber.proxy.spawnMagicFireballTrail(this);
        }
    }

    /**
     * Some packs advance a dispensed fireball many blocks along its launch path during or just after
     * its first tick. Restore the first step before the next collision check, only if the shot still
     * has the velocity expected from one tick of air drag.
     */
    private static final class DispenserLaunch {

        private static final float AIR_DRAG = 0.99F;
        private static final double EPSILON = 1e-6;
        private final double x, y, z, dx, dy, dz;
        private final int dimension;

        DispenserLaunch(EntityMagicFireball shot) {
            x = shot.posX;
            y = shot.posY;
            z = shot.posZ;
            dx = shot.motionX;
            dy = shot.motionY;
            dz = shot.motionZ;
            dimension = shot.dimension;
        }

        void correctOvershoot(EntityMagicFireball shot) {
            if (shot.isDead || shot.dimension != dimension
                || Math.abs(shot.motionX - dx * AIR_DRAG) > EPSILON
                || Math.abs(shot.motionY - dy * AIR_DRAG) > EPSILON
                || Math.abs(shot.motionZ - dz * AIR_DRAG) > EPSILON) return;

            double speedSq = dx * dx + dy * dy + dz * dz;
            if (speedSq < 1e-8) return;
            double steps = ((shot.posX - x) * dx + (shot.posY - y) * dy + (shot.posZ - z) * dz) / speedSq;
            if (steps > 2 && shot.getDistanceSq(x + steps * dx, y + steps * dy, z + steps * dz) < EPSILON * EPSILON) {
                shot.setPosition(x + dx, y + dy, z + dz);
            }
        }
    }

    private void updateConfiguredFluidReaction() {
        String fluid = ConfiguredFluidMatcher
            .findIntersecting(worldObj, boundingBox, GameplayConfig.fireballReactionFluids);
        if (fluid != null && !fluid.equals(intersectingConfiguredFluid)) {
            worldObj
                .playSoundEffect(posX, posY + height / 2, posZ, "random.fizz", 0.8F, 1.6F + rand.nextFloat() * 0.4F);
            worldObj.setEntityState(this, FLUID_REACTION_STATUS);
        }
        intersectingConfiguredFluid = fluid;
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == FLUID_REACTION_STATUS) {
            UralteZauber.proxy.spawnMagicFireballFluidReaction(this);
            return;
        }
        super.handleHealthUpdate(status);
    }

    @Override
    protected float getGravityVelocity() {
        return 0;
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (worldObj.isRemote) {
            return;
        }
        if (impact.entityHit != null) {
            if (SpellDamage.canAffect(this, impact.entityHit)) {
                SpellDamage.attackIndirectProjectile(
                    getImpactSpellId(),
                    this,
                    this,
                    impact.entityHit,
                    damage,
                    getDamageType(impact.entityHit));
                if (burnDuration > 0 && impact.entityHit.isEntityAlive()
                    && !SpellDamage.isImmune(SpellDamageType.FIRE, impact.entityHit)) {
                    impact.entityHit.setFire(burnDuration);
                }
            }
        } else {
            ForgeDirection side = ForgeDirection.getOrientation(impact.sideHit);
            int x = impact.blockX + side.offsetX;
            int y = impact.blockY + side.offsetY;
            int z = impact.blockZ + side.offsetZ;
            if (worldObj.isAirBlock(x, y, z)) {
                SpellBlockPlacement.place(
                    getThrower(),
                    OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity()),
                    worldObj,
                    x,
                    y,
                    z,
                    impact.sideHit,
                    Blocks.fire,
                    0);
            }
        }
        setDead();
    }

    protected SpellDamageType getDamageType(Entity target) {
        return SpellDamageType.FIRE;
    }

    protected ResourceLocation getImpactSpellId() {
        return SpellIds.FIREBALL;
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public float getCollisionBorderSize() {
        return 1;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isEntityInvulnerable()) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (attacker == null) {
            return false;
        }
        Vec3 look = attacker.getLookVec();
        if (look != null) {
            double speed = MathHelper.sqrt_double(motionX * motionX + motionY * motionY + motionZ * motionZ);
            motionX = look.xCoord * speed;
            motionY = look.yCoord * speed;
            motionZ = look.zCoord * speed;
            lifetime = REDIRECTED_LIFETIME;
            velocityChanged = true;
            setBeenAttacked();
        }
        if (attacker instanceof EntityLivingBase) {
            setThrower(attacker);
        }
        return true;
    }

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    public void setLifetime(int lifetime) {
        this.lifetime = requireNonNegative(lifetime, LIFETIME_KEY);
    }

    @Override
    public int getLifetime() {
        return lifetime;
    }

    public float getSpellDamage() {
        return damage;
    }

    public void setSpellDamage(float damage) {
        this.damage = requireNonNegativeFinite(damage, DAMAGE_KEY);
    }

    public int getBurnDuration() {
        return burnDuration;
    }

    public void setBurnDuration(int burnDuration) {
        this.burnDuration = requireNonNegative(burnDuration, BURN_DURATION_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
        compound.setInteger(LIFETIME_KEY, lifetime);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        damage = requireNonNegativeFinite(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        burnDuration = requireNonNegative(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
        lifetime = requireNonNegative(compound.getInteger(LIFETIME_KEY), LIFETIME_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeFloat(damage);
        buffer.writeInt(burnDuration);
        buffer.writeInt(lifetime);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        damage = requireNonNegativeFinite(buffer.readFloat(), DAMAGE_KEY);
        burnDuration = requireNonNegative(buffer.readInt(), BURN_DURATION_KEY);
        lifetime = requireNonNegative(buffer.readInt(), LIFETIME_KEY);
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
