package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;

/** Particle-bodied master summons. Like the original they walk, with a slow fall, rather than fly. */
public abstract class EntityGreaterWraith extends EntityArcaneMinion implements IRangedAttackMob {

    protected EntityGreaterWraith(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        tasks.addTask(0, new EntityAIArrowAttack(this, 1, 30, 15));
        tasks.addTask(1, new EntityAIAttackOnCollide(this, 1, false));
        tasks.addTask(2, new EntityAIWander(this, 1));
        tasks.addTask(3, new EntityAILookIdle(this));
        addOwnerTargetTasks();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(1);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    protected abstract ResourceLocation attackSpell();

    public abstract boolean isStorm();

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float power) {
        if (worldObj.isRemote || !isValidMinionTarget(target) || !canEntityBeSeen(target)) return;
        // Vanilla's look helper resets pitch each tick: resolve the full aim for low/high targets.
        faceEntity(target, 360, 90);
        rotationYawHead = renderYawOffset = rotationYaw;
        SpellCasting.castFromOrigin(
            SpellCastOrigin.entity(this, getOwnerIdentity()),
            attackSpell(),
            SpellCastSource.NPC,
            SpellModifiers.builder()
                .multiply(
                    BuiltInSpellModifiers.POTENCY,
                    getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() / 6)
                .build());
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target instanceof EntityLivingBase living && isValidMinionTarget(living)
            && SpellDamage.attackIndirect(
                getSummoningSpellId(),
                this,
                this,
                target,
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue(),
                SpellDamageType.MAGIC);
    }

    @Override
    public void onLivingUpdate() {
        if (!onGround && motionY < 0) motionY *= 0.6;
        super.onLivingUpdate();
        if (!isDead && worldObj.isRemote) UralteZauber.proxy.spawnGreaterWraithParticles(this, false);
    }

    @Override
    protected void transitionEffect() {
        UralteZauber.proxy.spawnGreaterWraithParticles(this, true);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected String getLivingSound() {
        return "mob.blaze.breathe";
    }

    @Override
    protected String getHurtSound() {
        return "mob.blaze.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.blaze.death";
    }
}
