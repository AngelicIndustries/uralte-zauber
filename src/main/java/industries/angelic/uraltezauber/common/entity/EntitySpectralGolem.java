package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.SpellIds;

public final class EntitySpectralGolem extends EntityArcaneMinion {

    private int attackAnimation;

    public EntitySpectralGolem(World world) {
        super(world);
        setSize(1.4F, 2.9F);
        stepHeight = 1;
        tasks.addTask(1, new EntityAIAttackOnCollide(this, 1, true));
        tasks.addTask(2, new EntityAIWander(this, 0.6));
        tasks.addTask(7, new EntityAILookIdle(this));
        addOwnerTargetTasks();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(100);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(7);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (attackAnimation > 0) attackAnimation--;
        if (worldObj.isRemote && ticksExisted % 3 == 0)
            industries.angelic.uraltezauber.UralteZauber.proxy.spawnSpectralGolemParticles(this, false);
    }

    /** It comes and goes in a burst of gold, not the violet of the other arcane creatures. */
    @Override
    protected void transitionEffect() {
        industries.angelic.uraltezauber.UralteZauber.proxy.spawnSpectralGolemParticles(this, true);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) return false;
        attackAnimation = 10;
        worldObj.setEntityState(this, (byte) 4);
        boolean hit = SpellDamage.attackIndirect(
            getSummoningSpellId(),
            this,
            this,
            target,
            (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
                * (7 + rand.nextInt(15))
                / 7,
            SpellDamageType.MAGIC);
        if (hit && SpellMovement.canMove(getOwnerIdentity(), living)) {
            living.addVelocity(0, 0.4, 0);
            living.velocityChanged = true;
        }
        playSound("mob.irongolem.throw", 1, 1);
        return hit;
    }

    @Override
    public void handleHealthUpdate(byte state) {
        if (state == 4) attackAnimation = 10;
        else super.handleHealthUpdate(state);
    }

    public int getAttackAnimation() {
        return attackAnimation;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected String getHurtSound() {
        return "mob.irongolem.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.irongolem.death";
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_IRON_GOLEM;
    }

    @Override
    protected String entityName() {
        return "spectral_golem";
    }
}
