package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import io.netty.buffer.ByteBuf;

/** Falling magical rock; no falling-block placement or item drop on impact. */
public final class EntityMeteor extends EntityMagicConstruct {

    private static final float SIZE = .98F;
    private static final double GRAVITY = .1, DRAG = .98;
    private static final int LIFETIME = 300;

    private float blastStrength = 2;

    public EntityMeteor(World world) {
        super(world);
        noClip = false;
        setSize(SIZE, SIZE);
        ignoreFrustumCheck = true;
    }

    public EntityMeteor(World world, OwnerIdentity owner, double x, double y, double z, float blastStrength) {
        this(world);
        initializeConstruct(owner, LIFETIME);
        if (!Float.isFinite(blastStrength) || blastStrength < 0 || blastStrength > 32)
            throw new IllegalArgumentException("Invalid meteor blast strength");
        this.blastStrength = blastStrength;
        setPosition(x, y, z);
        motionY = -1;
    }

    /** The rock and its wake grow together. Collision and trajectory keep the original one-block body. */
    public float visualSize() {
        return Math.max(1, Math.min(3, blastStrength / 2));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        motionY -= GRAVITY;
        moveEntity(motionX, motionY, motionZ);
        motionX *= DRAG;
        motionY *= DRAG;
        motionZ *= DRAG;
        if (worldObj.isRemote) {
            float size = visualSize();
            int flames = Math.round(8 * size);
            for (int i = 0; i < flames; i++) {
                // Spread the wake over the whole step, even when the meteor falls several blocks per tick.
                double t = (i + rand.nextDouble()) / flames;
                worldObj.spawnParticle(
                    "flame",
                    posX + (prevPosX - posX) * t + (rand.nextDouble() - .5) * size,
                    posY + (prevPosY - posY) * t + rand.nextDouble() * size,
                    posZ + (prevPosZ - posZ) * t + (rand.nextDouble() - .5) * size,
                    0,
                    .1,
                    0);
            }
            if (ticksExisted % 16 == 1) playSound("uraltezauber:entity.meteor.falling", 3, 1);
        } else if (onGround || isCollided) {
            boolean terrain = SpellBlockDamage.isAllowed(getOwnerIdentity(), worldObj);
            worldObj.newExplosion(this, posX, posY, posZ, blastStrength, terrain, terrain);
            setDead();
        }
        if (posY < -64 || ticksExisted > LIFETIME) setDead();
    }

    /** Follow the ring's meteor to first contact, clipping its full body in vanilla moveEntity order. */
    @SuppressWarnings("unchecked")
    public static List<Vec3> trajectory(EntityPlayer caster, Vec3 from, Vec3 motion) {
        World world = caster.worldObj;
        List<Vec3> points = new ArrayList<>();
        points.add(from);
        double x = from.xCoord, y = from.yCoord, z = from.zCoord, half = SIZE / 2;
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - half, y, z - half, x + half, y + SIZE, z + half);
        double vx = motion.xCoord, vy = motion.yCoord, vz = motion.zCoord;
        for (int tick = 0; tick < LIFETIME && y >= 0; tick++) {
            if (!world.blockExists(MathHelper.floor_double(x), 0, MathHelper.floor_double(z))) break;
            vy -= GRAVITY;
            List<AxisAlignedBB> obstacles = world.getCollidingBoundingBoxes(caster, box.addCoord(vx, vy, vz));
            double dx = vx, dy = vy, dz = vz;
            for (AxisAlignedBB obstacle : obstacles) dy = obstacle.calculateYOffset(box, dy);
            box.offset(0, dy, 0);
            for (AxisAlignedBB obstacle : obstacles) dx = obstacle.calculateXOffset(box, dx);
            box.offset(dx, 0, 0);
            for (AxisAlignedBB obstacle : obstacles) dz = obstacle.calculateZOffset(box, dz);
            box.offset(0, 0, dz);
            x += dx;
            y += dy;
            z += dz;
            points.add(Vec3.createVectorHelper(x, y, z));
            if (dx != vx || dy != vy || dz != vz) return points;
            vx *= DRAG;
            vy *= DRAG;
            vz *= DRAG;
        }
        return java.util.Collections.emptyList();
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean canRenderOnFire() {
        return false;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        nbt.setFloat("blastStrength", blastStrength);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        setBlast(nbt.getFloat("blastStrength"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeFloat(blastStrength);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        setBlast(buffer.readFloat());
    }

    private void setBlast(float strength) {
        if (!Float.isFinite(strength) || strength < 0 || strength > 32) setDead();
        else blastStrength = strength;
    }
}
