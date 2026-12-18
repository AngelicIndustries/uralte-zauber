package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** Temporary owner-aware ice wraith used by Summon Ice Wraith. */
public final class EntityIceWraith extends EntityWraithMinion {

    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.ice_wraith.name";
    private static final String AMBIENT_SOUND = UralteZauber.MODID + ":entity.ice_wraith.ambient";
    private static final String ICE_SHARD_SOUND = UralteZauber.MODID + ":spell.ice_shard";
    private static final double SHARD_GRAVITY = 0.05;

    private int rangedAttackStep;

    public EntityIceWraith(World world) {
        super(world);
    }

    public EntityIceWraith(World world, OwnerIdentity owner, int lifetimeTicks, double potency,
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
            double deltaX = target.posX - posX;
            double deltaZ = target.posZ - posZ;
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
                    fireIceShard(living);
                }
            }
            rotationYaw = (float) (Math.atan2(deltaZ, deltaX) * 180 / Math.PI) - 90;
            hasAttacked = true;
        }
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SUMMON_ICE_WRAITH;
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
            AMBIENT_SOUND,
            0.3F + rand.nextFloat() / 4,
            rand.nextFloat() * 0.7F + 1.4F);
    }

    @Override
    protected void spawnAmbientParticles() {
        UralteZauber.proxy.spawnIceWraithAmbientParticles(this);
    }

    @Override
    protected void spawnTransitionEffects() {
        UralteZauber.proxy.spawnIceWraithTransition(this);
    }

    EntityIceShard createIceShard(EntityLivingBase target) {
        SpellDefinition definition = SpellDataManager.current()
            .require(SpellIds.ICE_SHARD);
        float damage = definition.getBaseProperties()
            .require(BuiltInSpellProperties.DAMAGE)
            .floatValue()
            * (float) (getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.attackDamage).getBaseValue()
                / 6);
        int duration = definition.getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_DURATION);
        int strength = definition.getBaseProperties()
            .require(BuiltInSpellProperties.EFFECT_STRENGTH);
        EntityIceShard shard = new EntityIceShard(worldObj, this, damage, duration, strength);
        double originY = posY + height / 2 + 0.5;
        Vec3 direction = Vec3.createVectorHelper(
            target.posX - posX,
            target.boundingBox.minY + target.height / 2 - originY,
            target.posZ - posZ);
        double range = definition.getBaseProperties()
            .require(BuiltInSpellProperties.RANGE);
        float speed = (float) (range / Math.sqrt(2 * Math.max(originY - boundingBox.minY, 0.1) / SHARD_GRAVITY));
        shard.launch(posX, originY, posZ, direction, speed, 1);
        return shard;
    }

    private void fireIceShard(EntityLivingBase target) {
        worldObj.playSoundEffect(posX, posY, posZ, ICE_SHARD_SOUND, 1, 1.6F + 0.4F * (rand.nextFloat() - 0.5F));
        worldObj.spawnEntityInWorld(createIceShard(target));
    }
}
