package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

public final class EntityIceGiant extends EntityArcaneMinion {

    private int attackAnimation;

    public EntityIceGiant(World world) {
        super(world);
        setSize(1.4F, 2.9F);
        stepHeight = 1;
        tasks.addTask(1, new EntityAIAttackOnCollide(this, 1, true));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 6));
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
        if (worldObj.isRemote) UralteZauber.proxy.spawnIceGiantParticles(this, false);
    }

    @Override
    protected void transitionEffect() {
        UralteZauber.proxy.spawnIceGiantParticles(this, true);
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) return false;
        attackAnimation = 10;
        worldObj.setEntityState(this, (byte) 4);
        // Vanilla golem damage is 7..21, multiplied by the summon potency.
        float damage = (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue()
            * (7 + rand.nextInt(15))
            / 7;
        boolean hit = SpellDamage
            .attackIndirect(SpellIds.SUMMON_ICE_GIANT, this, this, target, damage, SpellDamageType.FROST);
        if (hit) {
            living.addPotionEffect(new PotionEffect(ModPotions.frost.id, 300, 0));
            if (org.fentanylsolutions.uraltezauber.common.protection.SpellMovement
                .canMove(getOwnerIdentity(), living)) {
                living.addVelocity(getLookVec().xCoord * 0.2, 0.2, getLookVec().zCoord * 0.2);
                living.velocityChanged = true;
            }
            playSound("uraltezauber:entity.ice_giant.attack", 1, 1);
        }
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
    public boolean isValidMinionTarget(EntityLivingBase target) {
        return !(target instanceof EntityFlying) && super.isValidMinionTarget(target);
    }

    @Override
    protected void fall(float distance) {}

    @Override
    protected String getHurtSound() {
        return "mob.irongolem.hit";
    }

    @Override
    protected String getDeathSound() {
        return "uraltezauber:entity.ice_giant.death";
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_ICE_GIANT;
    }

    @Override
    protected String entityName() {
        return "ice_giant";
    }
}
