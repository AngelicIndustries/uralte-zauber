package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Exact no-gravity Lightning Arrow specialization of the shared directed projectile. */
public final class EntityLightningArrow extends EntityMagicArrow {

    private static final String DAMAGE_KEY = "damage";
    private static final String HIT_SOUND = UralteZauber.MODID + ":entity.lightning_arrow.hit";
    private static final int LIFETIME = ProjectileFlight.STRAIGHT_ARROW_TICKS;

    private float damage;

    public EntityLightningArrow(World world) {
        super(world);
    }

    public EntityLightningArrow(World world, EntityLivingBase caster, float damage) {
        super(world, caster);
        this.damage = requireDamage(damage);
    }

    public EntityLightningArrow(World world, OwnerIdentity owner, float damage) {
        super(world, owner);
        this.damage = requireDamage(damage);
    }

    @Override
    protected ResourceLocation getSpellId() {
        return SpellIds.LIGHTNING_ARROW;
    }

    @Override
    protected float getSpellDamage() {
        return damage;
    }

    @Override
    protected SpellDamageType getSpellDamageType() {
        return SpellDamageType.SHOCK;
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
    protected void tickInAir() {
        if (worldObj.isRemote) {
            UralteZauber.proxy.spawnLightningArrowTrail(this);
        }
    }

    @Override
    protected void onLivingHit(EntityLivingBase target) {
        playSound(HIT_SOUND, 1, 1);
        UralteZauberNetwork.sendSpellEntityEffect(SpellIds.LIGHTNING_ARROW, this, posX, posY + height / 2, posZ);
    }

    @Override
    protected void writeSpellData(NBTTagCompound compound) {
        compound.setFloat(DAMAGE_KEY, damage);
    }

    @Override
    protected void readSpellData(NBTTagCompound compound) {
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

    private static float requireDamage(float value) {
        if (value < 0 || !Float.isFinite(value)) {
            throw new IllegalArgumentException(DAMAGE_KEY + " must be a non-negative finite number");
        }
        return value;
    }
}
