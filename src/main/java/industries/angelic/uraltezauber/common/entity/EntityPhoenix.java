package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.event.SpellCastEvent;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.behavior.FlameRayBehavior;

/** Fireproof hovering summon: seven seconds of Flame Ray, followed by three seconds of rest. */
public final class EntityPhoenix extends EntityArcaneMinion {

    private static final FlameRayBehavior FLAME_RAY = new FlameRayBehavior();
    private int attackCycle;

    public EntityPhoenix(World world) {
        super(world);
        setSize(1, 2);
        ignoreFrustumCheck = true; // Wings extend beyond the collision body.
        isImmuneToFire = true;
        tasks.addTask(7, new EntityAILookIdle(this));
        addOwnerTargetTasks();
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
    }

    @Override
    public float getEyeHeight() {
        return 2.1F;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            if (ticksExisted % 22 == 0) playSound("uraltezauber:entity.phoenix.flap", 0.15F, 1.6F);
            for (int i = 0; i < 2; i++) worldObj.spawnParticle(
                "flame",
                posX + (rand.nextDouble() - 0.5) * width,
                posY + rand.nextDouble() * height,
                posZ + (rand.nextDouble() - 0.5) * width,
                0,
                0,
                0);
            return;
        }
        int x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        int floor = MathHelper.floor_double(boundingBox.minY);
        int gap = 0;
        while (gap < 4 && floor - gap > 0 && !World.doesBlockHaveSolidTopSurface(worldObj, x, floor - gap - 1, z))
            gap++;
        motionY = gap < 2 ? 0.1 : gap > 3 ? -0.1 : 0;
        EntityLivingBase target = getAttackTarget();
        if (target == null || !isValidMinionTarget(target)) {
            setAttackTarget(null);
            attackCycle = 0;
            return;
        }
        aimAtTarget(target);
        double dx = target.posX - posX, dz = target.posZ - posZ, d = Math.sqrt(dx * dx + dz * dz);
        if (d > 7) {
            motionX += dx / d * 0.025;
            motionZ += dz / d * 0.025;
        }
        if (getDistanceSqToEntity(target) > 225 || !canEntityBeSeen(target)) return;
        attackCycle = attackCycle % 200 + 1;
        if (attackCycle <= 140) {
            var definition = SpellDataManager.current()
                .require(SpellIds.FLAME_RAY);
            if (!SpellCastSource.NPC.isEnabledFor(definition)) return;
            SpellCastOrigin origin = SpellCastOrigin.entity(this, getOwnerIdentity());
            SpellCastEvent.Tick event = new SpellCastEvent.Tick(
                SpellCastSource.NPC,
                definition,
                origin,
                SpellModifiers.builder()
                    .multiply(
                        BuiltInSpellModifiers.POTENCY,
                        getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() / 6)
                    .build(),
                attackCycle);
            if (!MinecraftForge.EVENT_BUS.post(event)) {
                FLAME_RAY.castTick(
                    new ContinuousSpellCastContext(origin, event.getProfile(), SpellCastSource.NPC, attackCycle));
                if (attackCycle % 20 == 1) playSound("uraltezauber:spell.flame_ray.loop", 0.7F, 1);
            }
        }
    }

    void aimAtTarget(EntityLivingBase target) {
        // EntityLookHelper resets pitch to zero during every AI tick. A 20°
        // pitch increment therefore never converges on a target below us.
        // Resolve the full vertical aim; retain the gradual horizontal turn.
        faceEntity(target, 20, 90);
        rotationYawHead = rotationYaw;
        renderYawOffset = rotationYaw;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        moveFlying(strafe, forward, 0.02F);
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.91;
        motionY *= 0.91;
        motionZ *= 0.91;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected String getLivingSound() {
        return "fire.fire";
    }

    @Override
    protected String getHurtSound() {
        return "mob.blaze.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.blaze.death";
    }

    @Override
    protected void transitionEffect() {
        for (int i = 0; i < 15; i++) worldObj.spawnParticle(
            "flame",
            posX + (rand.nextDouble() - 0.5) * width,
            posY + rand.nextDouble() * height,
            posZ + (rand.nextDouble() - 0.5) * width,
            0,
            0,
            0);
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_PHOENIX;
    }

    @Override
    protected String entityName() {
        return "phoenix";
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("AttackCycle", attackCycle);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        attackCycle = Math.max(0, nbt.getInteger("AttackCycle")) % 200;
        isImmuneToFire = true;
    }
}
