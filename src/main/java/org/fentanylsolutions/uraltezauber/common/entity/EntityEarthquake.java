package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.HashSet;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockBreaking;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Expanding one-block annulus. Terrain work is deduplicated and bounded; block entities are never uprooted. */
public final class EntityEarthquake extends EntityTimedArea {

    private double spreadSpeed = 0.4;

    public EntityEarthquake(World world) {
        super(world);
        resize();
    }

    @Override
    protected void resize() {
        setSize(1, 1);
    }

    public void setSpreadSpeed(double speed) {
        if (!Double.isFinite(speed) || speed <= 0 || speed > 4)
            throw new IllegalArgumentException("Invalid quake speed");
        spreadSpeed = speed;
    }

    public double waveRadius() {
        return Math.max(0, getLifetime() - remaining(0)) * spreadSpeed + 1.5;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        double outer = waveRadius();
        if (worldObj.isRemote) {
            org.fentanylsolutions.uraltezauber.UralteZauber.proxy.spawnEarthquakeParticles(this);
            return;
        }
        var owner = getOwnerIdentity();
        if (SpellBlockDamage.isAllowed(owner, worldObj)) {
            int samples = Math.min(768, Math.max(16, (int) Math.ceil(outer * Math.PI * 8)));
            int y = MathHelper.floor_double(posY - 0.5);
            HashSet<Long> seen = new HashSet<>();
            for (int i = 0; i < samples; i++) {
                double angle = i * Math.PI * 2 / samples;
                int x = MathHelper.floor_double(posX + Math.cos(angle) * outer),
                    z = MathHelper.floor_double(posZ + Math.sin(angle) * outer);
                if (!seen.add(((long) x << 32) ^ (z & 0xffffffffL)) || !worldObj.blockExists(x, y, z)) continue;
                var block = worldObj.getBlock(x, y, z);
                int meta = worldObj.getBlockMetadata(x, y, z);
                if (!block.isNormalCube() || block.hasTileEntity(meta)
                    || worldObj.getTileEntity(x, y, z) != null
                    || worldObj.getBlock(x, y + 1, z)
                        .isNormalCube()
                    || !SpellBlockBreaking.canBreak(owner, worldObj, x, y, z)
                    || worldObj.getBlock(x, y, z) != block
                    || worldObj.getBlockMetadata(x, y, z) != meta) continue;
                EntityFallingBlock falling = new EntityFallingBlock(worldObj, x + 0.5, y + 0.5, z + 0.5, block, meta);
                falling.field_145812_b = 1; // Block is detached below, never asynchronously deleted by vanilla.
                falling.motionY = 0.3;
                if (worldObj.spawnEntityInWorld(falling) && !worldObj.setBlockToAir(x, y, z)) falling.setDead();
            }
        }
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(posX - outer, posY - 1, posZ - outer, posX + outer, posY + 1, posZ + outer))) {
            EntityLivingBase target = (EntityLivingBase) value;
            double distance = getDistanceToEntity(target);
            if (!target.isEntityAlive() || target.getUniqueID()
                .equals(getSpellOwnerId())
                || distance > outer
                || distance <= outer - 1
                || Math.abs(target.boundingBox.minY - posY) >= 1) continue;
            if (SpellDamage.canAffect(owner, target)) {
                SpellDamage.attackIndirectWithoutKnockback(
                    SpellIds.EARTHQUAKE,
                    this,
                    owner,
                    target,
                    power,
                    SpellDamageType.BLAST);
                target.addPotionEffect(new PotionEffect(Potion.weakness.id, 400, 1));
            }
            if (SpellMovement.canMove(owner, target)) {
                target.motionY = 0.8;
                target.velocityChanged = true;
                if (target instanceof EntityPlayerMP player)
                    player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
            }
        }
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setDouble("spreadSpeed", spreadSpeed);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        setSpreadSpeed(nbt.getDouble("spreadSpeed"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeDouble(spreadSpeed);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        setSpreadSpeed(data.readDouble());
    }
}
