package industries.angelic.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.ForceOrbStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Official 1.12 Force Orb blast damage and expanding repulsion. */
public final class EntityForceOrb extends EntityBomb {

    private static final String DAMAGE_KEY = "damage";
    private static final String BLAST_RADIUS_KEY = "blastRadius";
    private static final String DIRECT_HIT_SOUND = "uraltezauber:entity.force_orb.hit";
    private static final String IMPACT_SOUND = "uraltezauber:entity.force_orb.hit_block";
    private static final double BASE_HORIZONTAL_REPULSION = 0.5;
    private static final double DISTANCE_REPULSION_FACTOR = 0.125;
    private static final double UPWARD_REPULSION = 0.4;

    private float damage;
    private double blastRadius;

    public EntityForceOrb(World world) {
        super(world);
    }

    public EntityForceOrb(World world, EntityLivingBase caster, ForceOrbStats stats) {
        super(world, caster, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    EntityForceOrb(World world, EntityLivingBase caster, double range, float damage, double blastRadius,
        float blastMultiplier) {
        super(world, caster, range, blastMultiplier);
        this.damage = requireFloat(damage, DAMAGE_KEY);
        this.blastRadius = requireDouble(blastRadius, BLAST_RADIUS_KEY);
    }

    public EntityForceOrb(World world, OwnerIdentity owner, double x, double y, double z, Vec3 direction,
        ForceOrbStats stats) {
        super(world, owner, x, y, z, direction, stats.getRange(), (float) stats.getBlastMultiplier());
        setStats(stats);
    }

    @Override
    protected void onImpact(MovingObjectPosition impact) {
        if (!worldObj.isRemote) {
            if (impact.entityHit != null) {
                playSound(DIRECT_HIT_SOUND, 1, 1.2F / (rand.nextFloat() * 0.2F + 0.9F));
            }
            applyBlast();
            UralteZauberNetwork.sendBombEffect(
                SpellIds.FORCE_ORB,
                this,
                visualScale(
                    SpellIds.FORCE_ORB,
                    industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties.BLAST_RADIUS,
                    blastRadius));
            float pitch = rand.nextFloat() * 0.2F + 0.3F;
            playSound(IMPACT_SOUND, 1.5F, pitch);
            playSound(IMPACT_SOUND, 1.5F, pitch - 0.01F);
        }
        setDead();
    }

    @SuppressWarnings("unchecked")
    private void applyBlast() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - blastRadius,
            posY - blastRadius,
            posZ - blastRadius,
            posX + blastRadius,
            posY + blastRadius,
            posZ + blastRadius);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        double radiusSquared = blastRadius * blastRadius;
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            if (isWithinRadius(target, posX, posY, posZ, radiusSquared)) {
                affectTarget(owner, target);
            }
        }
    }

    boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        if (!target.isEntityAlive() || getSpellOwnerId().equals(target.getUniqueID())) {
            return false;
        }

        boolean damaged = SpellDamage
            .attackIndirectWithoutKnockback(SpellIds.FORCE_ORB, this, owner, target, damage, SpellDamageType.BLAST);
        if (!SpellMovement.canMove(owner, target)) {
            return damaged;
        }

        Vec3 repulsion = calculateRepulsion(posX, posZ, target.posX, target.posZ, target.motionY);
        target.motionX = repulsion.xCoord;
        target.motionY = repulsion.yCoord;
        target.motionZ = repulsion.zCoord;
        target.velocityChanged = true;
        if (target instanceof EntityPlayerMP player) {
            player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
        }
        return true;
    }

    static boolean isWithinRadius(EntityLivingBase target, double x, double y, double z, double radiusSquared) {
        return target.getDistanceSq(x, y, z) <= radiusSquared;
    }

    static Vec3 calculateRepulsion(double orbX, double orbZ, double targetX, double targetZ,
        double currentVerticalVelocity) {
        double deltaX = orbX - targetX;
        double deltaZ = orbZ - targetZ;
        double velocityX = deltaX > 0 ? -BASE_HORIZONTAL_REPULSION - deltaX * DISTANCE_REPULSION_FACTOR
            : BASE_HORIZONTAL_REPULSION - deltaX * DISTANCE_REPULSION_FACTOR;
        double velocityZ = deltaZ > 0 ? -BASE_HORIZONTAL_REPULSION - deltaZ * DISTANCE_REPULSION_FACTOR
            : BASE_HORIZONTAL_REPULSION - deltaZ * DISTANCE_REPULSION_FACTOR;
        return Vec3.createVectorHelper(velocityX, currentVerticalVelocity + UPWARD_REPULSION, velocityZ);
    }

    private void setStats(ForceOrbStats stats) {
        damage = requireFloat(stats.getDamage(), DAMAGE_KEY);
        blastRadius = requireDouble(stats.getBlastRadius(), BLAST_RADIUS_KEY);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setFloat(DAMAGE_KEY, damage);
        compound.setDouble(BLAST_RADIUS_KEY, blastRadius);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        damage = requireFloat(compound.getFloat(DAMAGE_KEY), DAMAGE_KEY);
        blastRadius = requireDouble(compound.getDouble(BLAST_RADIUS_KEY), BLAST_RADIUS_KEY);
    }

    @Override
    protected void writeBombSpawnData(ByteBuf buffer) {
        buffer.writeFloat(damage);
        buffer.writeDouble(blastRadius);
    }

    @Override
    protected void readBombSpawnData(ByteBuf buffer) {
        damage = requireFloat(buffer.readFloat(), DAMAGE_KEY);
        blastRadius = requireDouble(buffer.readDouble(), BLAST_RADIUS_KEY);
    }

    public float getDamage() {
        return damage;
    }

    public double getBlastRadius() {
        return blastRadius;
    }

    private static float requireFloat(double value, String name) {
        if (value < 0 || value > Float.MAX_VALUE || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite float");
        }
        return (float) value;
    }

    private static double requireDouble(double value, String name) {
        if (value < 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
