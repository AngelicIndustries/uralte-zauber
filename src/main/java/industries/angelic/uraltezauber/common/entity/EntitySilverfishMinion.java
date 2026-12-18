package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.minion.MinionSpawnFinder;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import io.netty.buffer.ByteBuf;

/** No burrowing or waking natural silverfish. Kills propagate the swarm for at most five generations. */
public final class EntitySilverfishMinion extends EntityArcaneMinion {

    private int generation = 1;

    public EntitySilverfishMinion(World world) {
        super(world);
        setSize(0.4F, 0.3F);
        tasks.addTask(1, new EntityAISwimming(this));
        tasks.addTask(4, new EntityAIAttackOnCollide(this, 1, false));
        addOwnerTargetTasks();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) return false;
        boolean hit = SpellDamage.attackIndirect(
            SpellIds.SILVERFISH_SWARM,
            this,
            this,
            target,
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(),
            SpellDamageType.MAGIC);
        // Damage attribution belongs to the owner, so vanilla onKillEntity is deliberately not used.
        if (hit && !living.isEntityAlive()) propagate(living);
        return hit;
    }

    private void propagate(EntityLivingBase victim) {
        if (worldObj.isRemote || generation >= 5 || getRemainingLifetimeTicks() <= 1) return;
        int owned = 0;
        for (Object entry : worldObj.loadedEntityList)
            if (entry instanceof EntitySilverfishMinion other && !other.isDead
                && getSpellOwnerId().equals(other.getSpellOwnerId())) owned++;
        int count = Math.min(1 + rand.nextInt(4), GameplayConfig.silverfishSwarmPopulationLimit - owned);
        if (count <= 0) return;
        for (var pos : MinionSpawnFinder.find(worldObj, victim.posX, victim.boundingBox.minY, victim.posZ, 2, count)) {
            EntitySilverfishMinion child = new EntitySilverfishMinion(worldObj);
            child.initialize(
                getOwnerIdentity(),
                getRemainingLifetimeTicks(),
                getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(),
                getMaxHealth() / 8);
            child.generation = generation + 1;
            child.setPosition(pos.x() + 0.5, pos.y(), pos.z() + 0.5);
            child.rotationYaw = child.prevRotationYaw = child.rotationYawHead = child.prevRotationYawHead = child.renderYawOffset = child.prevRenderYawOffset = rotationYaw;
            if (worldObj.getCollidingBoundingBoxes(child, child.boundingBox)
                .isEmpty() && !worldObj.isAnyLiquid(child.boundingBox)
                && worldObj.spawnEntityInWorld(child)) {
                child.summonedData.joinSwarm(this);
            }
        }
    }

    public int getGeneration() {
        return generation;
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        return !(target instanceof EntityFlying) && super.isValidMinionTarget(target);
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SILVERFISH_SWARM;
    }

    @Override
    protected String entityName() {
        return "silverfish_minion";
    }

    @Override
    protected String getLivingSound() {
        return "mob.silverfish.say";
    }

    @Override
    protected String getHurtSound() {
        return "mob.silverfish.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.silverfish.kill";
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("Generation", generation);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        generation = Math.max(1, Math.min(5, nbt.getInteger("Generation")));
    }

    @Override
    public void writeSpawnData(ByteBuf data) {
        super.writeSpawnData(data);
        data.writeByte(generation);
    }

    @Override
    public void readSpawnData(ByteBuf data) {
        super.readSpawnData(data);
        generation = Math.max(1, Math.min(5, data.readUnsignedByte()));
    }
}
