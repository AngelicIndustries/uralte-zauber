package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import io.netty.buffer.ByteBuf;

/** Official short-lived, no-gravity projectile used by Force Arrow. */
public final class EntityForceArrow extends EntityMagicArrow {

    private static final String DAMAGE_KEY = "damage";
    private static final String FALLBACK_HIT_SOUND = UralteZauber.MODID + ":entity.force_arrow.hit";
    private static final int LIFETIME = 20;
    private static final double BLOCK_EFFECT_OFFSET = 0.15;

    private float damage;
    private int refundableMana;

    public void setRefundableMana(int mana) {
        refundableMana = Math.max(0, mana);
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote && ticksExisted >= LIFETIME) refundMiss();
        super.onUpdate();
    }

    private void refundMiss() {
        if (worldObj.isRemote || refundableMana <= 0) return;
        int amount = refundableMana;
        refundableMana = 0; // At most once, including a later expiry or save/reload.
        if (getSpellOwnerEntity() instanceof net.minecraft.entity.player.EntityPlayer player
            && !player.capabilities.isCreativeMode
            && org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, org.fentanylsolutions.uraltezauber.common.item.ModItems.RING_MANA_RETURN))
            org.fentanylsolutions.uraltezauber.common.item.RingEffects
                .rechargeFirst(player, amount, SpellIds.FORCE_ARROW);
    }

    public EntityForceArrow(World world) {
        super(world);
    }

    public EntityForceArrow(World world, EntityLivingBase caster, float damage) {
        super(world, caster);
        this.damage = requireDamage(damage);
    }

    public EntityForceArrow(World world, OwnerIdentity owner, float damage) {
        super(world, owner);
        this.damage = requireDamage(damage);
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.FORCE_ARROW;
    }

    @Override
    protected float getSpellDamage() {
        return damage;
    }

    @Override
    protected SpellDamageType getSpellDamageType() {
        return SpellDamageType.FORCE;
    }

    @Override
    protected int getLifetime() {
        return LIFETIME;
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
    protected void onLivingHit(EntityLivingBase target) {
        refundableMana = 0;
        playImpactSound();
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.FORCE_ARROW, this, posX, posY, posZ);
    }

    @Override
    protected void onBlockHit(MovingObjectPosition hit) {
        refundMiss();
        playImpactSound();
        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        UralteZauberNetwork.sendSpellEntityEffectAt(
            SpellIds.FORCE_ARROW,
            hit.hitVec.xCoord + side.offsetX * BLOCK_EFFECT_OFFSET,
            hit.hitVec.yCoord + side.offsetY * BLOCK_EFFECT_OFFSET,
            hit.hitVec.zCoord + side.offsetZ * BLOCK_EFFECT_OFFSET,
            worldObj.provider.dimensionId);
    }

    @Override
    protected void writeSpellData(NBTTagCompound compound) {
        compound.setInteger("refundableMana", refundableMana);
        compound.setFloat(DAMAGE_KEY, damage);
    }

    @Override
    protected void readSpellData(NBTTagCompound compound) {
        refundableMana = Math.max(0, compound.getInteger("refundableMana"));
        damage = requireDamage(compound.getFloat(DAMAGE_KEY));
    }

    @Override
    protected void writeSpellSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
    }

    @Override
    protected void readSpellSpawnData(ByteBuf buffer) {
        damage = requireDamage(buffer.readFloat());
    }

    float getResolvedDamage() {
        return damage;
    }

    private void playImpactSound() {
        playSound(EtFuturumAssets.soundOrFallback(EtFuturumAssets.FIREWORK_ROCKET_BLAST, FALLBACK_HIT_SOUND), 1, 1);
    }

    private static float requireDamage(float value) {
        if (value < 0 || !Float.isFinite(value)) {
            throw new IllegalArgumentException(DAMAGE_KEY + " must be a non-negative finite number");
        }
        return value;
    }
}
