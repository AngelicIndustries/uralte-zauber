package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.SpellDefinition;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.casting.RayCasting;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/** Official owner-aware lightning wraith, including its three-shot Arc burst. */
public final class EntityLightningWraith extends EntityWraithMinion {

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.lightning_wraith.name";
    private static final String ARC_SOUND = UralteZauber.MODID + ":spell.arc";

    private int rangedAttackStep;

    public EntityLightningWraith(World world) {
        super(world);
    }

    public EntityLightningWraith(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
        double healthMultiplier) {
        super(world, owner, lifetimeTicks, potency, healthMultiplier);
    }

    @Override
    protected void attackEntity(Entity target, float distance) {
        if (!(target instanceof EntityLivingBase living) || !isValidMinionTarget(living)) {
            setTarget(null);
            return;
        }
        if (attackTime <= 0 && distance < 2
            && target.boundingBox.maxY > boundingBox.minY
            && target.boundingBox.minY < boundingBox.maxY) {
            attackTime = 20;
            attackEntityAsMob(target);
        } else if (distance < TARGET_RANGE) {
            faceTarget(living);
            if (attackTime == 0) {
                rangedAttackStep++;
                if (rangedAttackStep == 1) {
                    attackTime = 60;
                } else if (rangedAttackStep <= 4) {
                    attackTime = 6;
                } else {
                    attackTime = 100;
                    rangedAttackStep = 0;
                }
                if (rangedAttackStep > 1) {
                    fireArc(living);
                }
            }
            hasAttacked = true;
        }
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_LIGHTNING_WRAITH;
    }

    @Override
    protected String getWraithEntityNameKey() {
        return ENTITY_NAME_KEY;
    }

    @Override
    protected void playWraithAmbientSound() {
        worldObj.playSoundEffect(
            posX + 0.5,
            posY + 0.5,
            posZ + 0.5,
            "fire.fire",
            1 + rand.nextFloat(),
            rand.nextFloat() * 0.7F + 0.3F);
    }

    @Override
    protected void spawnAmbientParticles() {
        UralteZauber.proxy.spawnLightningWraithAmbientParticles(this);
    }

    @Override
    protected void spawnTransitionEffects() {
        UralteZauber.proxy.spawnLightningWraithTransition(this);
    }

    @Override
    protected String getLivingSound() {
        return "mob.blaze.breathe";
    }

    private void faceTarget(EntityLivingBase target) {
        double deltaX = target.posX - posX;
        double deltaY = target.boundingBox.minY + target.height / 2 - (posY + getEyeHeight());
        double deltaZ = target.posZ - posZ;
        rotationYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
        rotationPitch = (float) (-Math.atan2(deltaY, Math.sqrt(deltaX * deltaX + deltaZ * deltaZ)) * 180 / Math.PI);
    }

    private void fireArc(EntityLivingBase target) {
        SpellRayTrace trace = createArcTrace(target);
        if (trace == null) {
            return;
        }
        SpellDefinition definition = SpellDataManager.current()
            .require(SpellIds.ARC);
        float damage = definition.getBaseProperties()
            .require(BuiltInSpellProperties.DAMAGE)
            .floatValue();
        SpellDamage.attackIndirect(SpellIds.ARC, this, this, target, damage, SpellDamageType.SHOCK);
        UralteZauberNetwork.sendSpellRayEffect(SpellIds.ARC, trace, this, worldObj.provider.dimensionId);
        worldObj.playSoundEffect(posX, posY, posZ, ARC_SOUND, 1, 1.7F + 0.4F * (rand.nextFloat() - 0.5F));
    }

    SpellRayTrace createArcTrace(EntityLivingBase target) {
        Vec3 origin = RayCasting.visualOrigin(this);
        Vec3 end = Vec3.createVectorHelper(target.posX, target.posY + target.height / 2, target.posZ);
        // Minecraft 1.7's Vec3#subtract returns argument minus receiver.
        Vec3 offset = origin.subtract(end);
        double distance = offset.lengthVector();
        return distance <= 1.0E-6 ? null
            : new SpellRayTrace(origin, offset.normalize(), new MovingObjectPosition(target), distance);
    }
}
