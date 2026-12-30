package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Fixed two-block trap footprint; blast upgrades increase its explosion, not its trigger radius. */
public final class EntityCombustionRune extends EntitySigil {

    private float blast = 2;

    public EntityCombustionRune(World world) {
        super(world);
    }

    public EntityCombustionRune(World world, OwnerIdentity owner, double x, double y, double z, float blast) {
        this(world);
        initializeSigil(owner, 1, 0);
        readBlast(blast);
        setPosition(x, y, z);
    }

    @Override
    protected boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        boolean terrain = SpellBlockDamage.isAllowed(owner, worldObj);
        worldObj.newExplosion(this, posX, posY, posZ, blast, terrain, terrain);
        UralteZauberNetwork.sendSpellAreaEffect(SpellIds.COMBUSTION_RUNE, worldObj, posX, posY, posZ, blast);
        return true;
    }

    @Override
    protected void spawnAmbientParticle() {
        if (rand.nextInt(15) == 0) {
            double angle = ambientParticleAngle(), r = ambientParticleRadius();
            worldObj.spawnParticle("flame", posX + r * Math.cos(angle), posY + .1, posZ + r * Math.sin(angle), 0, 0, 0);
        }
    }

    @Override
    protected String getTriggerSound() {
        return "uraltezauber:entity.combustion_rune.trigger";
    }

    @Override
    protected void writeSigilToNBT(NBTTagCompound tag) {
        tag.setFloat("blast", blast);
    }

    @Override
    protected void readSigilFromNBT(NBTTagCompound tag) {
        readBlast(tag.getFloat("blast"));
    }

    @Override
    protected void writeSigilSpawnData(ByteBuf buffer) {
        buffer.writeFloat(blast);
    }

    @Override
    protected void readSigilSpawnData(ByteBuf buffer) {
        readBlast(buffer.readFloat());
    }

    private void readBlast(float value) {
        if (!Float.isFinite(value) || value < 0 || value > 32) setDead();
        else blast = value;
    }

    public float getBlastStrength() {
        return blast;
    }
}
