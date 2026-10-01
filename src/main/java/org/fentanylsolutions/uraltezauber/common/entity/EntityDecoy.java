package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Harmless, invulnerable distraction. Its owner supplies the live skin and equipment. */
public final class EntityDecoy extends EntityArcaneMinion {

    // Owned by this client entity, not a global renderer map that could retain an unloaded world.
    private EntityLivingBase clientAppearance;

    public EntityLivingBase getClientAppearance() {
        return clientAppearance;
    }

    public void setClientAppearance(EntityLivingBase appearance) {
        clientAppearance = appearance;
    }

    public EntityDecoy(World world) {
        super(world);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIWander(this, 0.8));
        tasks.addTask(2, new EntityAIWatchClosest(this, EntityLivingBase.class, 6));
        tasks.addTask(3, new EntityAILookIdle(this));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        EntityLivingBase owner = getSummoner();
        if (owner != null) {
            if (width != owner.width || height != owner.height) setSize(owner.width, owner.height);
            if (!worldObj.isRemote && !owner.isEntityAlive()) setDead();
        } else if (!worldObj.isRemote) setDead();
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return false;
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        return false;
    }

    @Override
    public boolean isEntityInvulnerable() {
        return true;
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.DECOY;
    }

    @Override
    protected String entityName() {
        return "decoy";
    }

    @Override
    public String getCustomNameTag() {
        return summonedData.getOwnerName();
    }

    @Override
    public boolean getAlwaysRenderNameTag() {
        return true;
    }
}
