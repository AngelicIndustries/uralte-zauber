package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

public final class EntitySmokeBomb extends EntityBomb {

    private static final String BLAST_RADIUS_KEY = "blastRadius";
    private static final String EFFECT_DURATION_KEY = "effectDuration";
    private static final String SMASH_SOUND = "uraltezauber:entity.smoke_bomb.smash";
    private static final String SMOKE_SOUND = "uraltezauber:entity.smoke_bomb.smoke";

    private double blastRadius;
    private int effectDuration;

    public EntitySmokeBomb(World world) {
        super(world);
    }

    public EntitySmokeBomb(World world, EntityLivingBase caster, double range, double blastRadius,
        float blastMultiplier, int effectDuration) {
        super(world, caster, range, blastMultiplier);
        this.blastRadius = requireNonNegativeFinite(blastRadius, BLAST_RADIUS_KEY);
        this.effectDuration = requireNonNegative(effectDuration, EFFECT_DURATION_KEY);
    }

    public EntitySmokeBomb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction, double range,
        double blastRadius, float blastMultiplier, int effectDuration) {
        super(world, owner, x, y, z, direction, range, blastMultiplier);
        this.blastRadius = requireNonNegativeFinite(blastRadius, BLAST_RADIUS_KEY);
        this.effectDuration = requireNonNegative(effectDuration, EFFECT_DURATION_KEY);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            UralteZauberNetwork.sendBombEffect(
                SpellIds.SMOKE_BOMB,
                this,
                visualScale(
                    SpellIds.SMOKE_BOMB,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.BLAST_RADIUS,
                    blastRadius));
            playSound(SMASH_SOUND, 1.5F, rand.nextFloat() * 0.4F + 0.6F);
            playSound(SMOKE_SOUND, 1.2F, 1);
            applyBlindness();
        }
        setDead();
    }

    @SuppressWarnings("unchecked")
    private void applyBlindness() {
        if (blastRadius <= 0 || effectDuration <= 0) {
            return;
        }
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - blastRadius,
            posY - blastRadius,
            posZ - blastRadius,
            posX + blastRadius,
            posY + blastRadius,
            posZ + blastRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = blastRadius * blastRadius;
        for (EntityLivingBase target : targets) {
            if (!getSpellOwnerId().equals(target.getUniqueID())
                && target.getDistanceSq(posX, posY, posZ) <= radiusSquared
                && SpellDamage.canAffect(this, target)) {
                target.addPotionEffect(new PotionEffect(Potion.blindness.id, effectDuration, 0));
            }
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setDouble(BLAST_RADIUS_KEY, blastRadius);
        compound.setInteger(EFFECT_DURATION_KEY, effectDuration);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        blastRadius = requireNonNegativeFinite(compound.getDouble(BLAST_RADIUS_KEY), BLAST_RADIUS_KEY);
        effectDuration = requireNonNegative(compound.getInteger(EFFECT_DURATION_KEY), EFFECT_DURATION_KEY);
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeDouble(blastRadius);
        buffer.writeInt(effectDuration);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        blastRadius = requireNonNegativeFinite(buffer.readDouble(), BLAST_RADIUS_KEY);
        effectDuration = requireNonNegative(buffer.readInt(), EFFECT_DURATION_KEY);
    }

    double getBlastRadius() {
        return blastRadius;
    }

    int getEffectDuration() {
        return effectDuration;
    }

    private static double requireNonNegativeFinite(double value, String name) {
        if (value < 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }

    private static int requireNonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must be non-negative");
        }
        return value;
    }
}
