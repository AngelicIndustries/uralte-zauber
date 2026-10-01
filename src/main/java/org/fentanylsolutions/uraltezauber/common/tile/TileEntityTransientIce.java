package org.fentanylsolutions.uraltezauber.common.tile;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Common absolute expiry for wet walking ice and dry damaging ice. Original water is restored only by wet ice. */
public final class TileEntityTransientIce extends TileEntityExpiringSpellBlock {

    private UUID owner;
    private float damage = 3;
    private int effectDuration = 100, effectStrength;

    public void configure(OwnerIdentity owner, int lifetime, float damage, int duration, int strength) {
        if (owner == null || !Float.isFinite(damage) || damage < 0 || duration < 0 || strength < 0)
            throw new IllegalArgumentException("Invalid temporary ice payload");
        this.owner = owner.getId();
        this.damage = damage;
        effectDuration = Math.min(72000, duration);
        effectStrength = Math.min(255, strength);
        initialize(lifetime);
    }

    public void affect(EntityLivingBase target) {
        if (worldObj == null || worldObj.isRemote || owner == null || target.ticksExisted % 30 != 0) return;
        var identity = OwnerIdentity.of(owner, null);
        if (!SpellDamage.canAffect(identity, target) || SpellDamage.isImmune(SpellDamageType.FROST, target)) return;
        SpellDamage.attackDirectWithoutKnockback(SpellIds.PERMAFROST, identity, target, damage, SpellDamageType.FROST);
        if (ModPotions.frost != null && effectDuration > 0)
            target.addPotionEffect(new PotionEffect(ModPotions.frost.id, effectDuration, effectStrength));
    }

    @Override
    protected void removeExpiredBlock() {
        if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.FROSTED_PATH)
            worldObj.setBlock(xCoord, yCoord, zCoord, worldObj.provider.isHellWorld ? Blocks.air : Blocks.water, 0, 3);
        else if (worldObj.getBlock(xCoord, yCoord, zCoord) == ModBlocks.PERMAFROST)
            worldObj.setBlockToAir(xCoord, yCoord, zCoord);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) {
            tag.setLong("ownerMost", owner.getMostSignificantBits());
            tag.setLong("ownerLeast", owner.getLeastSignificantBits());
        }
        tag.setFloat("damage", damage);
        tag.setInteger("effectDuration", effectDuration);
        tag.setInteger("effectStrength", effectStrength);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = tag.hasKey("ownerMost") ? new UUID(tag.getLong("ownerMost"), tag.getLong("ownerLeast")) : null;
        damage = tag.getFloat("damage");
        if (!Float.isFinite(damage) || damage < 0) damage = 0;
        effectDuration = Math.max(0, Math.min(72000, tag.getInteger("effectDuration")));
        effectStrength = Math.max(0, Math.min(255, tag.getInteger("effectStrength")));
    }
}
