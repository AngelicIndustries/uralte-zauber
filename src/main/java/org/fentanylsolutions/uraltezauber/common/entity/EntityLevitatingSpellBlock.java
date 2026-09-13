package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** A detached real block, with protected reattachment and item recovery when placement fails. */
public final class EntityLevitatingSpellBlock extends EntityTimedArea {

    private Block block = Blocks.air;
    private int metadata;
    private long suspendedUntil;
    private boolean carriesBlock;
    private double clientTargetX, clientTargetY, clientTargetZ;
    private int clientMoveTicks;

    /** Called only after the source block has actually been removed. Rollback must never create an item. */
    public void markDetached() {
        carriesBlock = true;
    }

    @Override
    public void setDead() {
        if (!isDead && carriesBlock && worldObj != null && !worldObj.isRemote && block != Blocks.air) {
            carriesBlock = false;
            entityDropItem(new ItemStack(block, 1, block.damageDropped(metadata)), 0);
        }
        super.setDead();
    }

    public EntityLevitatingSpellBlock(World world) {
        super(world);
        noClip = false;
        resize();
    }

    @Override
    protected void resize() {
        setSize(.98F, .98F);
    }

    public Block getBlock() {
        return block;
    }

    public int getMetadata() {
        return metadata;
    }

    public void configure(Block block, int metadata) {
        if (block == null || block == Blocks.air || block.hasTileEntity(metadata))
            throw new IllegalArgumentException("Levitating blocks require a non-tile block");
        this.block = block;
        this.metadata = metadata & 15;
        suspendedUntil = worldObj.getTotalWorldTime() + 5;
    }

    public void suspend(OwnerIdentity owner) {
        // Keep both the absolute expiry and the base entity-age limit alive while actively held.
        initialize(owner, posX, posY, posZ, 600, radius, power, healing);
        initializeConstruct(owner, ticksExisted + 600);
        suspendedUntil = worldObj.getTotalWorldTime() + 5;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        if (!worldObj.isRemote) {
            super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
            return;
        }
        clientTargetX = x;
        clientTargetY = y;
        clientTargetZ = z;
        clientMoveTicks = Math.max(1, increments);
        setRotation(yaw, pitch);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead || block == Blocks.air) return;
        if (worldObj.isRemote) {
            // Only the server knows the holding force. Client-side gravity would accumulate between
            // position packets while the authoritative block is stationary, then snap back on movement.
            if (clientMoveTicks > 0) {
                setPosition(
                    posX + (clientTargetX - posX) / clientMoveTicks,
                    posY + (clientTargetY - posY) / clientMoveTicks,
                    posZ + (clientTargetZ - posZ) / clientMoveTicks);
                clientMoveTicks--;
            }
            return;
        }
        motionY -= .04;
        double vx = motionX, vy = motionY, vz = motionZ, oldX = posX, oldY = posY, oldZ = posZ;
        moveEntity(vx, vy, vz);
        motionX *= .98;
        motionY *= .98;
        motionZ *= .98;
        float damage = collisionDamage(power, vx * vx + vy * vy + vz * vz);
        if (damage > 0) for (Object object : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            boundingBox.addCoord(oldX - posX, oldY - posY, oldZ - posZ))) {
                var target = (EntityLivingBase) object;
                if (target.isEntityAlive() && SpellDamage.attackIndirectWithoutKnockback(
                    SpellIds.GREATER_TELEKINESIS,
                    this,
                    getOwnerIdentity(),
                    target,
                    damage,
                    SpellDamageType.FORCE) && SpellMovement.canMove(getOwnerIdentity(), target)) {
                    double horizontal = Math.sqrt(vx * vx + vz * vz);
                    if (horizontal > .001) {
                        target.addVelocity(vx / horizontal * .4, .1, vz / horizontal * .4);
                        target.velocityChanged = true;
                        if (target instanceof net.minecraft.entity.player.EntityPlayerMP player)
                            player.playerNetServerHandler
                                .sendPacket(new net.minecraft.network.play.server.S12PacketEntityVelocity(player));
                    }
                }
            }
        if (onGround && worldObj.getTotalWorldTime() >= suspendedUntil) settle();
    }

    private void settle() {
        int x = MathHelper.floor_double(posX), y = MathHelper.floor_double(boundingBox.minY + .01),
            z = MathHelper.floor_double(posZ);
        var owner = getOwnerIdentity();
        boolean placed = worldObj.blockExists(x, y, z) && worldObj.getTileEntity(x, y, z) == null
            && worldObj.getBlock(x, y, z)
                .isReplaceable(worldObj, x, y, z)
            && worldObj.isSideSolid(x, y - 1, z, ForgeDirection.UP)
            && SpellBlockPlacement.place(
                owner.getEntity() instanceof EntityLivingBase living ? living : null,
                owner,
                worldObj,
                x,
                y,
                z,
                1,
                block,
                metadata);
        if (placed) carriesBlock = false;
        setDead();
    }

    public static float collisionDamage(float damage, double speedSquared) {
        return speedSquared < .2 ? 0 : (float) (damage * Math.min(1, speedSquared / .4));
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setString("block", Block.blockRegistry.getNameForObject(block));
        nbt.setInteger("metadata", metadata);
        nbt.setLong("suspendedUntil", suspendedUntil);
        nbt.setBoolean("carriesBlock", carriesBlock);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        configure(Block.getBlockFromName(nbt.getString("block")), nbt.getInteger("metadata"));
        suspendedUntil = nbt.getLong("suspendedUntil");
        // Existing saved carriers predate the explicit detachment flag and already own their removed block.
        carriesBlock = !nbt.hasKey("carriesBlock") || nbt.getBoolean("carriesBlock");
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeInt(Block.getIdFromBlock(block));
        data.writeByte(metadata);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        configure(Block.getBlockById(data.readInt()), data.readUnsignedByte());
    }
}
