package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Self-contained axis-steering bullet; does not require Et Futurum entities or potions. */
public final class EntitySpellShulkerBullet extends EntityTimedArea {

    private EntityLivingBase target;
    private UUID targetId;
    private ForgeDirection direction = ForgeDirection.UP;
    private int steps, effectDuration = 200, effectStrength;
    private double desiredX, desiredY, desiredZ;

    public EntitySpellShulkerBullet(World world) {
        super(world);
    }

    @Override
    protected void resize() {
        setSize(0.3125F, 0.3125F);
    }

    public void aim(EntityLivingBase target, ForgeDirection initial, int duration, int strength) {
        this.target = target;
        targetId = target.getUniqueID();
        direction = initial;
        effectDuration = Math.max(0, Math.min(72000, duration));
        effectStrength = Math.max(0, Math.min(255, strength));
        selectCourse();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public float getCollisionBorderSize() {
        return 0.15F;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (isDead || amount <= 0) return false;
        if (!worldObj.isRemote) burst();
        return true;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            setPosition(posX + motionX, posY + motionY, posZ + motionZ);
            UralteZauber.proxy.shulkerTrail(this);
            return;
        }
        if (target == null && targetId != null && ticksExisted % 20 == 1) {
            // Only on reload and at most once per second, never a per-frame world scan.
            for (Object object : worldObj.loadedEntityList)
                if (object instanceof EntityLivingBase living && targetId.equals(living.getUniqueID())) {
                    target = living;
                    break;
                }
        }
        if (target != null && target.isEntityAlive() && SpellDamage.canAffect(this, target)) {
            if (--steps <= 0 || !open(direction) || reachedAxis()) selectCourse();
            desiredX = accelerated(desiredX);
            desiredY = accelerated(desiredY);
            desiredZ = accelerated(desiredZ);
            motionX += (desiredX - motionX) * 0.2;
            motionY += (desiredY - motionY) * 0.2;
            motionZ += (desiredZ - motionZ) * 0.2;
        } else motionY -= 0.04;
        Vec3 from = Vec3.createVectorHelper(posX, posY, posZ);
        Vec3 to = from.addVector(motionX, motionY, motionZ);
        MovingObjectPosition hit = worldObj.rayTraceBlocks(from, to);
        double nearest = hit == null ? Double.MAX_VALUE : from.squareDistanceTo(hit.hitVec);
        for (Object object : worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            boundingBox.addCoord(motionX, motionY, motionZ)
                .expand(0.3, 0.3, 0.3))) {
            if (!(object instanceof EntityLivingBase living) || !living.isEntityAlive()
                || !SpellDamage.canAffect(this, living)) continue;
            MovingObjectPosition intercept = living.boundingBox.expand(0.2, 0.2, 0.2)
                .calculateIntercept(from, to);
            double distance = living.boundingBox.isVecInside(from) ? 0
                : intercept == null ? Double.MAX_VALUE : from.squareDistanceTo(intercept.hitVec);
            if (distance < nearest) {
                nearest = distance;
                hit = new MovingObjectPosition(living);
            }
        }
        if (hit != null) {
            if (hit.entityHit instanceof EntityLivingBase living) {
                boolean damaged = SpellDamage.attackIndirectProjectile(
                    SpellIds.SHULKER_BULLET,
                    this,
                    this,
                    living,
                    power,
                    SpellDamageType.MAGIC);
                if (damaged && living.isEntityAlive() && ModPotions.bulletLevitation != null && effectDuration > 0)
                    living.addPotionEffect(
                        new PotionEffect(ModPotions.bulletLevitation.id, effectDuration, effectStrength));
            }
            burst();
        } else setPosition(to.xCoord, to.yCoord, to.zCoord);
    }

    public static double accelerated(double value) {
        return Math.max(-1, Math.min(1, value * 1.025));
    }

    private boolean reachedAxis() {
        return direction.offsetX != 0 && MathHelper.floor_double(posX) == MathHelper.floor_double(target.posX)
            || direction.offsetY != 0
                && MathHelper.floor_double(posY) == MathHelper.floor_double(target.boundingBox.minY + target.height / 2)
            || direction.offsetZ != 0 && MathHelper.floor_double(posZ) == MathHelper.floor_double(target.posZ);
    }

    private boolean open(ForgeDirection face) {
        int x = MathHelper.floor_double(posX) + face.offsetX, y = MathHelper.floor_double(posY) + face.offsetY,
            z = MathHelper.floor_double(posZ) + face.offsetZ;
        return worldObj.blockExists(x, y, z) && worldObj.isAirBlock(x, y, z);
    }

    private void selectCourse() {
        double dx = target.posX - posX, dy = target.boundingBox.minY + target.height / 2 - posY,
            dz = target.posZ - posZ;
        if (dx * dx + dy * dy + dz * dz >= 4) {
            List<ForgeDirection> candidates = new ArrayList<>(3);
            for (ForgeDirection face : ForgeDirection.VALID_DIRECTIONS) {
                if (face.offsetX != 0 && direction.offsetX != 0 || face.offsetY != 0 && direction.offsetY != 0
                    || face.offsetZ != 0 && direction.offsetZ != 0) continue;
                if (dx * face.offsetX + dy * face.offsetY + dz * face.offsetZ > 0 && open(face)) candidates.add(face);
            }
            if (!candidates.isEmpty()) direction = candidates.get(rand.nextInt(candidates.size()));
            else for (int i = 0; i < 6; i++) {
                direction = ForgeDirection.VALID_DIRECTIONS[rand.nextInt(6)];
                if (open(direction)) break;
            }
            dx = direction.offsetX;
            dy = direction.offsetY;
            dz = direction.offsetZ;
        }
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        desiredX = length < 1e-6 ? 0 : dx / length * 0.15;
        desiredY = length < 1e-6 ? 0 : dy / length * 0.15;
        desiredZ = length < 1e-6 ? 0 : dz / length * 0.15;
        steps = 10 + 10 * rand.nextInt(5);
    }

    private void burst() {
        playSound("uraltezauber:entity.shulker_bullet.hit", 1, 1);
        worldObj.setEntityState(this, (byte) 17);
        setDead();
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 17) for (int i = 0; i < 12; i++) worldObj.spawnParticle(
            "crit",
            posX,
            posY,
            posZ,
            rand.nextGaussian() * .12,
            rand.nextGaussian() * .12,
            rand.nextGaussian() * .12);
        else super.handleHealthUpdate(state);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        if (targetId != null) nbt.setString("target", targetId.toString());
        nbt.setInteger("course", direction.ordinal());
        nbt.setInteger("steps", steps);
        nbt.setDouble("desiredX", desiredX);
        nbt.setDouble("desiredY", desiredY);
        nbt.setDouble("desiredZ", desiredZ);
        nbt.setInteger("levitationTicks", effectDuration);
        nbt.setInteger("levitationStrength", effectStrength);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        try {
            targetId = UUID.fromString(nbt.getString("target"));
        } catch (IllegalArgumentException ignored) {
            targetId = null;
        }
        direction = ForgeDirection.getOrientation(nbt.getInteger("course"));
        steps = Math.max(0, Math.min(50, nbt.getInteger("steps")));
        desiredX = finite(nbt.getDouble("desiredX"));
        desiredY = finite(nbt.getDouble("desiredY"));
        desiredZ = finite(nbt.getDouble("desiredZ"));
        effectDuration = Math.max(0, Math.min(72000, nbt.getInteger("levitationTicks")));
        effectStrength = Math.max(0, Math.min(255, nbt.getInteger("levitationStrength")));
    }

    private static double finite(double value) {
        return Double.isFinite(value) ? Math.max(-1, Math.min(1, value)) : 0;
    }
}
