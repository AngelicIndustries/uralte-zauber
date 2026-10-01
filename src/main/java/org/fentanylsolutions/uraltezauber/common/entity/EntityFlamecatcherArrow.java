package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Straight, constant-speed magic arrow, never a recoverable item or a terrain fire source. */
public final class EntityFlamecatcherArrow extends EntityMagicArrow {

    private float damage = 16;
    private int burnSeconds = 15;
    private int flightTicks = 13;

    public EntityFlamecatcherArrow(World world) {
        super(world);
    }

    public EntityFlamecatcherArrow(World world, EntityLivingBase caster, float damage, int burn, int flight) {
        super(world, caster);
        configure(damage, burn, flight);
    }

    private void configure(float amount, int burn, int flight) {
        damage = Float.isFinite(amount) ? Math.max(0, amount) : 16;
        burnSeconds = Math.max(0, Math.min(3600, burn));
        flightTicks = Math.max(1, Math.min(1200, flight));
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.FLAMECATCHER;
    }

    @Override
    protected float getSpellDamage() {
        return damage;
    }

    @Override
    protected int getLifetime() {
        return flightTicks;
    }

    @Override
    protected boolean hasGravity() {
        return false;
    }

    @Override
    protected boolean hasDeceleration() {
        return false;
    }

    @Override
    protected void tickInAir() {
        if (worldObj.isRemote) UralteZauber.proxy.spawnFlamecatcherTrail(this);
    }

    @Override
    protected void onLivingHit(EntityLivingBase target) {
        if (burnSeconds > 0) target.setFire(burnSeconds);
        impact(posX, posY, posZ);
    }

    @Override
    protected void onBlockHit(MovingObjectPosition hit) {
        impact(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
    }

    private void impact(double x, double y, double z) {
        UralteZauberNetwork.sendSpellEntityEffectAt(SpellIds.FLAMECATCHER, x, y, z, worldObj.provider.dimensionId);
        playSound("uraltezauber:entity.flamecatcher_arrow.hit", 1, 1);
    }

    @Override
    protected void writeSpellData(NBTTagCompound nbt) {
        nbt.setFloat("damage", damage);
        nbt.setInteger("burn", burnSeconds);
        nbt.setInteger("flight", flightTicks);
    }

    @Override
    protected void readSpellData(NBTTagCompound nbt) {
        configure(nbt.getFloat("damage"), nbt.getInteger("burn"), nbt.getInteger("flight"));
    }

    @Override
    protected void writeSpellSpawnData(ByteBuf buf) {
        buf.writeFloat(damage);
        buf.writeInt(burnSeconds);
        buf.writeInt(flightTicks);
    }

    @Override
    protected void readSpellSpawnData(ByteBuf buf) {
        configure(buf.readFloat(), buf.readInt(), buf.readInt());
    }
}
