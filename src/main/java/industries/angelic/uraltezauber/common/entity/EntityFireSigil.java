package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.FireSigilStats;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Permanent floor trap matching Wizardry 1.12's Fire Sigil mechanics. */
public final class EntityFireSigil extends EntitySigil {

    private static final String BURN_DURATION_KEY = "burnDuration";
    private static final String TRIGGER_SOUND = "uraltezauber:entity.fire_sigil.trigger";

    private int burnDuration = 10;

    public EntityFireSigil(World world) {
        super(world);
    }

    public EntityFireSigil(World world, OwnerIdentity owner, double x, double y, double z, FireSigilStats stats) {
        this(world);
        initializeSigil(owner, stats.getEffectRadius(), (float) stats.getDamage());
        burnDuration = requireNonNegativeInteger(stats.getBurnDuration(), BURN_DURATION_KEY);
        setPosition(x, y, z);
    }

    EntityFireSigil(World world, OwnerIdentity owner, double effectRadius, float damage, int burnDuration) {
        this(world);
        initializeSigil(owner, effectRadius, damage);
        this.burnDuration = requireNonNegativeInteger(burnDuration, BURN_DURATION_KEY);
    }

    @Override
    protected boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        SpellDamage.attackIndirectWithoutKnockback(
            SpellIds.FIRE_SIGIL,
            this,
            owner,
            target,
            getDamage(),
            SpellDamageType.FIRE);
        if (burnDuration > 0 && target.isEntityAlive() && !SpellDamage.isImmune(SpellDamageType.FIRE, target)) {
            target.setFire(burnDuration);
        }
        UralteZauberNetwork.sendSigilStrike(SpellIds.FIRE_SIGIL, this, target);
        return true;
    }

    @Override
    protected void spawnAmbientParticle() {
        if (rand.nextInt(15) != 0) {
            return;
        }
        double radius = ambientParticleRadius();
        double angle = ambientParticleAngle();
        worldObj.spawnParticle(
            "flame",
            posX + radius * Math.cos(angle),
            posY + 0.1,
            posZ + radius * Math.sin(angle),
            0,
            0,
            0);
    }

    @Override
    protected String getTriggerSound() {
        return TRIGGER_SOUND;
    }

    @Override
    protected void writeSigilToNBT(NBTTagCompound compound) {
        compound.setInteger(BURN_DURATION_KEY, burnDuration);
    }

    @Override
    protected void readSigilFromNBT(NBTTagCompound compound) {
        burnDuration = requireNonNegativeInteger(compound.getInteger(BURN_DURATION_KEY), BURN_DURATION_KEY);
    }

    @Override
    protected void writeSigilSpawnData(ByteBuf buffer) {
        buffer.writeInt(burnDuration);
    }

    @Override
    protected void readSigilSpawnData(ByteBuf buffer) {
        burnDuration = requireNonNegativeInteger(buffer.readInt(), BURN_DURATION_KEY);
    }

    public int getBurnDuration() {
        return burnDuration;
    }

}
