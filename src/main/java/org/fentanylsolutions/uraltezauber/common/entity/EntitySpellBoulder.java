package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockBreaking;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Solid rolling construct. Weak terrain is smashed in bounded, prevalidated batches; block entities never are. */
public final class EntitySpellBoulder extends EntityTimedArea {

    private double forwardX, forwardZ;
    private int hits = 5;
    private float knockback = 1;

    public EntitySpellBoulder(World world) {
        super(world);
        noClip = false;
        stepHeight = 1;
        radius = 1.1875;
        resize();
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) (radius * 2));
    }

    public void configure(double x, double z, float knockback) {
        if (!Double.isFinite(x) || !Double.isFinite(z) || !Float.isFinite(knockback))
            throw new IllegalArgumentException("Invalid boulder motion");
        forwardX = Math.max(-2, Math.min(2, x));
        forwardZ = Math.max(-2, Math.min(2, z));
        this.knockback = Math.max(0, Math.min(10, knockback));
    }

    public int hitsRemaining() {
        return hits;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return isDead ? null : boundingBox;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        double oldX = posX, oldY = posY, oldZ = posZ;
        motionY = Math.max(-3.9, motionY - .04);
        moveEntity(forwardX, motionY, forwardZ);
        double travelled = Math
            .sqrt((posX - oldX) * (posX - oldX) + (posY - oldY) * (posY - oldY) + (posZ - oldZ) * (posZ - oldZ));
        rotationPitch += (float) Math.toDegrees(travelled / radius);
        if (worldObj.isRemote) {
            UralteZauber.proxy.boulderParticles(this, onGround ? 8 : 0);
            return;
        }
        for (Object object : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            boundingBox.addCoord(oldX - posX, oldY - posY, oldZ - posZ))) {
            EntityLivingBase target = (EntityLivingBase) object;
            if (!target.isEntityAlive() || !SpellDamage.canAffect(getOwnerIdentity(), target)) continue;
            boolean crush = crushes(boundingBox, target.boundingBox);
            if (SpellDamage.attackIndirectWithoutKnockback(
                SpellIds.BOULDER,
                this,
                getOwnerIdentity(),
                target,
                crush ? power * 1.5F : power,
                SpellDamageType.MAGIC)) {
                if (!crush && SpellMovement.canMove(getOwnerIdentity(), target)) {
                    double dx = target.posX - posX, dz = target.posZ - posZ, distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance < .001) {
                        dx = forwardX;
                        dz = forwardZ;
                        distance = Math.max(.001, Math.sqrt(dx * dx + dz * dz));
                    }
                    target.addVelocity(dx / distance * knockback + forwardX, .1, dz / distance * knockback + forwardZ);
                    target.velocityChanged = true;
                    if (target instanceof EntityPlayerMP player)
                        player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
                }
                target.playSound("uraltezauber:entity.boulder.hit", 1, 1);
            }
        }
        if (isCollidedHorizontally && SpellBlockDamage.isAllowed(getOwnerIdentity(), worldObj)) smash(
            boundingBox.copy()
                .offset(forwardX, 0, forwardZ),
            true);
    }

    public static boolean crushes(AxisAlignedBB rock, AxisAlignedBB target) {
        return target.minY < rock.minY && target.minX > rock.minX
            && target.maxX < rock.maxX
            && target.minZ > rock.minZ
            && target.maxZ < rock.maxZ;
    }

    boolean smash(AxisAlignedBB box, boolean breakIfHard) {
        List<Cell> candidates = new ArrayList<>();
        boolean tooHard = false;
        int minX = MathHelper.floor_double(box.minX + .001), maxX = MathHelper.floor_double(box.maxX - .001);
        int minY = MathHelper.floor_double(box.minY + .001), maxY = MathHelper.floor_double(box.maxY - .001);
        int minZ = MathHelper.floor_double(box.minZ + .001), maxZ = MathHelper.floor_double(box.maxZ - .001);
        if ((long) (maxX - minX + 1) * (maxY - minY + 1) * (maxZ - minZ + 1) > 2048) return false;
        for (int x = minX; x <= maxX; x++) for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) {
            if (!worldObj.blockExists(x, y, z)) {
                tooHard = true;
                continue;
            }
            Block block = worldObj.getBlock(x, y, z);
            if (block.isAir(worldObj, x, y, z)) continue;
            int meta = worldObj.getBlockMetadata(x, y, z);
            if (block.getExplosionResistance(this) > 3 || block.hasTileEntity(meta)
                || worldObj.getTileEntity(x, y, z) != null
                || !SpellBlockBreaking.canBreak(getOwnerIdentity(), worldObj, x, y, z)) {
                tooHard = true;
                continue;
            }
            candidates.add(new Cell(x, y, z, block, meta));
        }
        if (tooHard) {
            if (breakIfHard) despawn();
            return breakIfHard;
        }
        if (candidates.isEmpty()) return false;
        // Hooks above may replace blocks: validate the entire batch before the first mutation.
        for (Cell cell : candidates) if (worldObj.getBlock(cell.x, cell.y, cell.z) != cell.block
            || worldObj.getBlockMetadata(cell.x, cell.y, cell.z) != cell.meta
            || worldObj.getTileEntity(cell.x, cell.y, cell.z) != null) return false;
        boolean broken = false;
        for (Cell cell : candidates) if (worldObj.getBlock(cell.x, cell.y, cell.z) == cell.block
            && worldObj.getBlockMetadata(cell.x, cell.y, cell.z) == cell.meta
            && worldObj.getTileEntity(cell.x, cell.y, cell.z) == null)
            broken |= worldObj.func_147480_a(cell.x, cell.y, cell.z, false);
        if (broken) {
            playSound("uraltezauber:entity.boulder.break_block", 1, 1);
            if (--hits <= 0) despawn();
        }
        return broken;
    }

    @Override
    protected void fall(float distance) {
        if (worldObj == null || worldObj.isRemote) return;
        if (distance > 1.2F) playSound("uraltezauber:entity.boulder.land", Math.min(2, distance / 4), 1);
        if (distance > 3 && SpellBlockDamage.isAllowed(getOwnerIdentity(), worldObj)) {
            boolean smashed = smash(
                boundingBox.copy()
                    .offset(forwardX, -.1, forwardZ),
                distance > 8);
            if (!smashed && --hits <= 0) despawn();
        }
    }

    @Override
    public void setDead() {
        if (!isDead && worldObj != null && !worldObj.isRemote) worldObj.setEntityState(this, (byte) 18);
        super.setDead();
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 18) UralteZauber.proxy.boulderParticles(this, 80);
        else super.handleHealthUpdate(state);
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound tag) {
        super.writeConstructToNBT(tag);
        tag.setDouble("forwardX", forwardX);
        tag.setDouble("forwardZ", forwardZ);
        tag.setInteger("hits", hits);
        tag.setFloat("knockback", knockback);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound tag) {
        super.readConstructFromNBT(tag);
        configure(tag.getDouble("forwardX"), tag.getDouble("forwardZ"), tag.getFloat("knockback"));
        hits = Math.max(0, Math.min(5, tag.getInteger("hits")));
        if (hits == 0) setDead();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buf) {
        super.writeConstructSpawnData(buf);
        buf.writeDouble(forwardX);
        buf.writeDouble(forwardZ);
        buf.writeFloat(knockback);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buf) {
        super.readConstructSpawnData(buf);
        configure(buf.readDouble(), buf.readDouble(), buf.readFloat());
    }

    @com.github.bsideup.jabel.Desugar
    private record Cell(int x, int y, int z, Block block, int meta) {}
}
