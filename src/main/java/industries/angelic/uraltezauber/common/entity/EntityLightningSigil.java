package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.LightningSigilStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Permanent shock trap with the official short-range secondary chain. */
public final class EntityLightningSigil extends EntitySigil {

    private static final String SECONDARY_RANGE_KEY = "secondaryRange";
    private static final String SECONDARY_MAX_TARGETS_KEY = "secondaryMaxTargets";
    private static final String SPLASH_DAMAGE_KEY = "splashDamage";
    private static final String TRIGGER_SOUND = "uraltezauber:entity.lightning_sigil.trigger";

    private double secondaryRange;
    private int secondaryMaxTargets;
    private float splashDamage;

    public EntityLightningSigil(World world) {
        super(world);
    }

    public EntityLightningSigil(World world, OwnerIdentity owner, double x, double y, double z,
        LightningSigilStats stats) {
        this(world);
        initializeSigil(owner, stats.getEffectRadius(), (float) stats.getDirectDamage());
        secondaryRange = requireNonNegativeDouble(stats.getSecondaryRange(), SECONDARY_RANGE_KEY);
        secondaryMaxTargets = requireNonNegativeInteger(stats.getSecondaryMaxTargets(), SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireNonNegativeFloat(stats.getSplashDamage(), SPLASH_DAMAGE_KEY);
        setPosition(x, y, z);
    }

    EntityLightningSigil(World world, OwnerIdentity owner, double effectRadius, float directDamage,
        double secondaryRange, int secondaryMaxTargets, float splashDamage) {
        this(world);
        initializeSigil(owner, effectRadius, directDamage);
        this.secondaryRange = requireNonNegativeDouble(secondaryRange, SECONDARY_RANGE_KEY);
        this.secondaryMaxTargets = requireNonNegativeInteger(secondaryMaxTargets, SECONDARY_MAX_TARGETS_KEY);
        this.splashDamage = requireNonNegativeFloat(splashDamage, SPLASH_DAMAGE_KEY);
    }

    @Override
    protected boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        if (!SpellDamage.attackIndirectWithoutKnockback(
            SpellIds.LIGHTNING_SIGIL,
            this,
            owner,
            target,
            getDamage(),
            SpellDamageType.SHOCK)) {
            return false;
        }
        UralteZauberNetwork.sendSigilStrike(SpellIds.LIGHTNING_SIGIL, this, target);
        List<Integer> secondaryTargetIds = chainToNearbyTargets(owner, target);
        UralteZauberNetwork.sendBombEffectAt(
            SpellIds.LIGHTNING_SIGIL,
            this,
            target.posX,
            target.posY + target.height / 2,
            target.posZ,
            1,
            secondaryTargetIds);
        return true;
    }

    @SuppressWarnings("unchecked")
    private List<Integer> chainToNearbyTargets(OwnerIdentity owner, EntityLivingBase primaryTarget) {
        List<Integer> targetIds = new ArrayList<>();
        if (secondaryRange <= 0 || secondaryMaxTargets <= 0) {
            return targetIds;
        }
        double x = primaryTarget.posX;
        double y = primaryTarget.posY + primaryTarget.height / 2;
        double z = primaryTarget.posZ;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            x - secondaryRange,
            y - secondaryRange,
            z - secondaryRange,
            x + secondaryRange,
            y + secondaryRange,
            z + secondaryRange);
        List<EntityLivingBase> candidates = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        UralteZauber.debug(
            "Lightning Sigil {} found {} secondary-chain candidates around primary target {}",
            getEntityId(),
            candidates.size(),
            primaryTarget.getEntityId());
        for (EntityLivingBase target : candidates) {
            if (targetIds.size() >= secondaryMaxTargets) {
                break;
            }
            if (target == primaryTarget || getSpellOwnerId().equals(target.getUniqueID())
                || target instanceof EntityPlayer player && player.capabilities.isCreativeMode
                || !SpellDamage.canAffect(owner, target)) {
                continue;
            }
            target.playSound(TRIGGER_SOUND, 1, rand.nextFloat() * 0.4F + 1.5F);
            SpellDamage
                .attackIndirect(SpellIds.LIGHTNING_SIGIL, this, owner, target, splashDamage, SpellDamageType.SHOCK);
            targetIds.add(target.getEntityId());
        }
        UralteZauber.debug("Lightning Sigil {} chained to {} target(s)", getEntityId(), targetIds.size());
        return targetIds;
    }

    @Override
    protected void spawnAmbientParticle() {
        if (rand.nextInt(15) == 0) {
            UralteZauber.proxy.spawnLightningSigilAmbientParticle(this);
        }
    }

    @Override
    protected String getTriggerSound() {
        return TRIGGER_SOUND;
    }

    @Override
    protected void writeSigilToNBT(NBTTagCompound compound) {
        compound.setDouble(SECONDARY_RANGE_KEY, secondaryRange);
        compound.setInteger(SECONDARY_MAX_TARGETS_KEY, secondaryMaxTargets);
        compound.setFloat(SPLASH_DAMAGE_KEY, splashDamage);
    }

    @Override
    protected void readSigilFromNBT(NBTTagCompound compound) {
        secondaryRange = requireNonNegativeDouble(compound.getDouble(SECONDARY_RANGE_KEY), SECONDARY_RANGE_KEY);
        secondaryMaxTargets = requireNonNegativeInteger(
            compound.getInteger(SECONDARY_MAX_TARGETS_KEY),
            SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireNonNegativeFloat(compound.getFloat(SPLASH_DAMAGE_KEY), SPLASH_DAMAGE_KEY);
    }

    @Override
    protected void writeSigilSpawnData(ByteBuf buffer) {
        buffer.writeDouble(secondaryRange);
        buffer.writeInt(secondaryMaxTargets);
        buffer.writeFloat(splashDamage);
    }

    @Override
    protected void readSigilSpawnData(ByteBuf buffer) {
        secondaryRange = requireNonNegativeDouble(buffer.readDouble(), SECONDARY_RANGE_KEY);
        secondaryMaxTargets = requireNonNegativeInteger(buffer.readInt(), SECONDARY_MAX_TARGETS_KEY);
        splashDamage = requireNonNegativeFloat(buffer.readFloat(), SPLASH_DAMAGE_KEY);
    }

    public double getSecondaryRange() {
        return secondaryRange;
    }

    public int getSecondaryMaxTargets() {
        return secondaryMaxTargets;
    }

    public float getSplashDamage() {
        return splashDamage;
    }

    private static double requireNonNegativeDouble(double value, String name) {
        if (value < 0 || !Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be a non-negative finite number");
        }
        return value;
    }
}
