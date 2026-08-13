package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockDamage;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.GreaterFireballStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Wizardry-style replacement for vanilla Ghast fireballs. */
public final class EntityLargeMagicFireball extends EntityMagicFireball {

    private static final String EXPLOSION_POWER_KEY = "explosionPower";
    private static final String BLAST_MULTIPLIER_KEY = "blastMultiplier";
    private static final String GREATER_FIREBALL_KEY = "greaterFireball";

    private float explosionPower = 1;
    private float blastMultiplier = 1;
    private boolean greaterFireball;

    public EntityLargeMagicFireball(World world) {
        super(world);
        setSize(1, 1);
    }

    public EntityLargeMagicFireball(World world, OwnerIdentity owner, double x, double y, double z,
        GreaterFireballStats stats) {
        super(world, owner, x, y, z, stats.getDamage(), stats.getBurnDuration());
        setSize(1, 1);
        explosionPower = stats.getExplosionPower();
        blastMultiplier = stats.getBlastMultiplier();
        greaterFireball = true;
    }

    @Override
    protected ResourceLocation getImpactSpellId() {
        return greaterFireball ? SpellIds.GREATER_FIREBALL : super.getImpactSpellId();
    }

    @Override
    protected SpellDamageType getDamageType(Entity target) {
        return target instanceof EntityGhast ? SpellDamageType.MAGIC : super.getDamageType(target);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            OwnerIdentity owner = OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity());
            boolean terrainDamage = SpellBlockDamage.isAllowed(owner, worldObj);
            worldObj
                .newExplosion(this, posX, posY, posZ, explosionPower * blastMultiplier, terrainDamage, terrainDamage);
        }
        super.onImpact(impact);
    }

    @Override
    public boolean func_145774_a(Explosion explosion, World world, int x, int y, int z, Block block,
        float remainingPower) {
        OwnerIdentity owner = OwnerIdentity.of(getSpellOwnerId(), getSpellOwnerEntity());
        return SpellProtections.canEditBlock(owner, world, x, y, z)
            && super.func_145774_a(explosion, world, x, y, z, block, remainingPower);
    }

    public void setExplosionPower(float explosionPower) {
        this.explosionPower = requireNonNegativeFinite(explosionPower, EXPLOSION_POWER_KEY);
    }

    public float getExplosionPower() {
        return explosionPower;
    }

    public void setBlastMultiplier(float blastMultiplier) {
        this.blastMultiplier = requireNonNegativeFinite(blastMultiplier, BLAST_MULTIPLIER_KEY);
    }

    public float getBlastMultiplier() {
        return blastMultiplier;
    }

    public boolean isGreaterFireball() {
        return greaterFireball;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(EXPLOSION_POWER_KEY, explosionPower);
        compound.setFloat(BLAST_MULTIPLIER_KEY, blastMultiplier);
        compound.setBoolean(GREATER_FIREBALL_KEY, greaterFireball);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        explosionPower = requireNonNegativeFinite(compound.getFloat(EXPLOSION_POWER_KEY), EXPLOSION_POWER_KEY);
        blastMultiplier = requireNonNegativeFinite(compound.getFloat(BLAST_MULTIPLIER_KEY), BLAST_MULTIPLIER_KEY);
        greaterFireball = compound.getBoolean(GREATER_FIREBALL_KEY);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        super.writeSpawnData(buffer);
        buffer.writeFloat(explosionPower);
        buffer.writeFloat(blastMultiplier);
        buffer.writeBoolean(greaterFireball);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        super.readSpawnData(buffer);
        explosionPower = requireNonNegativeFinite(buffer.readFloat(), EXPLOSION_POWER_KEY);
        blastMultiplier = requireNonNegativeFinite(buffer.readFloat(), BLAST_MULTIPLIER_KEY);
        greaterFireball = buffer.readBoolean();
    }
}
