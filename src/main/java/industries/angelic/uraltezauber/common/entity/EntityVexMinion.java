package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.minion.EntityAIMinionOwnerTarget;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Small, fireproof, wall-phasing minion with an inertial charge, not ground navigation. */
public final class EntityVexMinion extends EntityArcaneMinion {

    private double goalX, goalY, goalZ;
    private boolean moving;
    // A rendered weapon only. Native 1.7 swords add a different attribute bonus from 1.12;
    // keep the complete 1.12 sword hit (4 + 5) in our potency-scaled attack attribute.
    private final ItemStack sword = Items.iron_sword == null ? null : new ItemStack(Items.iron_sword);

    public EntityVexMinion(World world) {
        super(world);
        setSize(.4F, .8F);
        isImmuneToFire = true;
        targetTasks.addTask(1, new EntityAIMinionOwnerTarget(this, false));
        targetTasks.addTask(2, new EntityAIMinionOwnerTarget(this, true));
        targetTasks.addTask(
            3,
            new EntityAINearestAttackableTarget(
                this,
                net.minecraft.entity.EntityLivingBase.class,
                0,
                false,
                false,
                e -> e instanceof net.minecraft.entity.EntityLivingBase living && isValidMinionTarget(living)));
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(14);
        getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(9);
    }

    public boolean isCharging() {
        return dataWatcher.getWatchableObjectByte(20) != 0;
    }

    private void charge(boolean value) {
        dataWatcher.updateObject(20, (byte) (value ? 1 : 0));
    }

    @Override
    public ItemStack getHeldItem() {
        return sword;
    }

    @Override
    public void onUpdate() {
        noClip = true;
        try {
            super.onUpdate();
        } finally {
            noClip = false;
        }
        fallDistance = 0;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote || isDead) return;
        var target = getAttackTarget();
        if (target != null && !isValidMinionTarget(target)) {
            setAttackTarget(null);
            target = null;
        }
        if (isCharging() && target == null) {
            charge(false);
            moving = false;
        }
        if (isCharging()) {
            if (boundingBox.intersectsWith(target.boundingBox)) {
                attackEntityAsMob(target);
                charge(false);
            } else if (getDistanceSqToEntity(target) < 9) {
                goalX = target.posX;
                goalY = target.boundingBox.minY + target.getEyeHeight();
                goalZ = target.posZ;
            }
        }
        if (!moving && rand.nextInt(7) == 0) {
            if (target != null && getDistanceSqToEntity(target) > 4) {
                goalX = target.posX;
                goalY = target.boundingBox.minY + target.getEyeHeight();
                goalZ = target.posZ;
                moving = true;
                charge(true);
                playSound(EtFuturumAssets.soundOrFallback("entity.vex.charge", "mob.ghast.scream"), .6F, 1.4F);
            } else {
                var owner = getSummoner();
                double x = owner == null ? posX : owner.posX;
                double y = owner == null ? posY : owner.boundingBox.minY + 2;
                double z = owner == null ? posZ : owner.posZ;
                for (int i = 0; i < 3; i++) {
                    double nx = x + rand.nextInt(15) - 7,
                        ny = Math.max(1, Math.min(worldObj.getHeight() - 2, y + rand.nextInt(11) - 5)),
                        nz = z + rand.nextInt(15) - 7;
                    if (worldObj.blockExists((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))
                        && worldObj.isAirBlock((int) Math.floor(nx), (int) Math.floor(ny), (int) Math.floor(nz))) {
                        goalX = nx;
                        goalY = ny;
                        goalZ = nz;
                        moving = true;
                        break;
                    }
                }
            }
        }
        if (moving) {
            double dx = goalX - posX, dy = goalY - posY, dz = goalZ - posZ,
                distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance < .54) {
                moving = false;
                charge(false);
                motionX *= .5;
                motionY *= .5;
                motionZ *= .5;
            } else {
                double acceleration = isCharging() ? .05 : .0125;
                motionX += dx / distance * acceleration;
                motionY += dy / distance * acceleration;
                motionZ += dz / distance * acceleration;
                double facingX = target == null ? motionX : target.posX - posX;
                double facingZ = target == null ? motionZ : target.posZ - posZ;
                rotationYaw = renderYawOffset = rotationYawHead = (float) Math.toDegrees(Math.atan2(-facingX, facingZ));
            }
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity target) {
        return target instanceof net.minecraft.entity.EntityLivingBase living && isValidMinionTarget(living)
            && target.attackEntityFrom(
                DamageSource.causeMobDamage(this),
                (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        moveEntity(motionX, motionY, motionZ);
        motionX *= .91;
        motionY *= .91;
        motionZ *= .91;
        // The legs swing with its flight as vanilla's do; left alone, the swing a hurt gives them never settles
        prevLimbSwingAmount = limbSwingAmount;
        double dx = posX - prevPosX, dz = posZ - prevPosZ;
        float swing = Math.min(1, (float) Math.sqrt(dx * dx + dz * dz) * 4);
        limbSwingAmount += (swing - limbSwingAmount) * .4F;
        limbSwing += limbSwingAmount;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public int getBrightnessForRender(float partial) {
        return 15728880;
    }

    @Override
    public float getBrightness(float partial) {
        return 1;
    }

    @Override
    protected String getLivingSound() {
        return EtFuturumAssets.soundOrFallback("entity.vex.ambient", "mob.ghast.moan");
    }

    @Override
    protected String getHurtSound() {
        return EtFuturumAssets.soundOrFallback("entity.vex.hurt", "mob.ghast.scream");
    }

    @Override
    protected String getDeathSound() {
        return EtFuturumAssets.soundOrFallback("entity.vex.death", "mob.ghast.death");
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.VEX_SWARM;
    }

    @Override
    protected String entityName() {
        return "vex_minion";
    }
}
