package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.world.CollisionSurface;

import io.netty.buffer.ByteBuf;

/** A floor-bound patch which infects creatures with the Decay effect. */
public final class EntityDecay extends EntityMagicConstruct {

    public static final int DEFAULT_SPREAD_LIFETIME = 600;
    public static final int DISAPPEAR_TICKS = 50;

    private static final String EFFECT_DURATION_KEY = "effectDuration";
    private static final String TEXTURE_INDEX_KEY = "textureIndex";
    private static final String AMBIENT_SOUND = "uraltezauber:entity.decay.ambient";
    private static final int SUPPORT_FADE_START_WATCHER = 20;
    private static final int TEXTURE_COUNT = 10;
    private static final float PATCH_SIZE = 2;
    private static final float PATCH_HEIGHT = 0.2F;

    private int effectDuration = 400;
    private int textureIndex;

    public EntityDecay(World world) {
        super(world);
        textureIndex = rand.nextInt(TEXTURE_COUNT);
        setSize(PATCH_SIZE, PATCH_HEIGHT);
    }

    public EntityDecay(World world, OwnerIdentity owner, double x, double y, double z, int lifetime,
        int effectDuration) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectDuration = requirePositive(effectDuration, EFFECT_DURATION_KEY);
        setPosition(x, y, z);
    }

    EntityDecay(World world, OwnerIdentity owner, int lifetime, int effectDuration, int textureIndex) {
        this(world);
        initializeConstruct(owner, lifetime);
        this.effectDuration = requirePositive(effectDuration, EFFECT_DURATION_KEY);
        this.textureIndex = requireTextureIndex(textureIndex);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SUPPORT_FADE_START_WATCHER, Integer.valueOf(-1));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) {
            return;
        }
        if (worldObj.isRemote) {
            if (!isSupportFadeActive() && rand.nextInt(15) == 0) {
                UralteZauber.proxy.spawnDecayAmbientParticle(this);
            }
            return;
        }
        if (isSupportFadeActive()) {
            if (ticksExisted - getSupportFadeStartTick() >= DISAPPEAR_TICKS) {
                setDead();
            }
            return;
        }
        if (!CollisionSurface.supportsPoint(worldObj, posX, posY, posZ)) {
            dataWatcher.updateObject(SUPPORT_FADE_START_WATCHER, Integer.valueOf(ticksExisted));
            return;
        }
        if (rand.nextInt(700) == 0 && ticksExisted + 100 < getLifetime()) {
            playSound(AMBIENT_SOUND, 0.2F + rand.nextFloat() * 0.2F, 0.6F + rand.nextFloat() * 0.15F);
        }
        affectTargets();
    }

    @SuppressWarnings("unchecked")
    private void affectTargets() {
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(
            posX - PATCH_SIZE / 2,
            posY,
            posZ - PATCH_SIZE / 2,
            posX + PATCH_SIZE / 2,
            posY + PATCH_HEIGHT,
            posZ + PATCH_SIZE / 2);
        List<EntityLivingBase> targets = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, area);
        OwnerIdentity owner = getOwnerIdentity();
        for (EntityLivingBase target : targets) {
            if (isWithinPatch(target) && affectTarget(owner, target)) {
                target.addPotionEffect(new PotionEffect(ModPotions.decay.id, effectDuration, 0));
            }
        }
    }

    boolean affectTarget(OwnerIdentity owner, EntityLivingBase target) {
        return !getSpellOwnerId().equals(target.getUniqueID()) && !target.isPotionActive(ModPotions.decay)
            && SpellDamage.canAffect(owner, target);
    }

    boolean isWithinPatch(EntityLivingBase target) {
        double deltaX = target.posX - posX;
        double deltaZ = target.posZ - posZ;
        double radius = PATCH_SIZE / 2;
        return deltaX * deltaX + deltaZ * deltaZ <= radius * radius;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound compound) {
        compound.setInteger(EFFECT_DURATION_KEY, effectDuration);
        compound.setInteger(TEXTURE_INDEX_KEY, textureIndex);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound compound) {
        effectDuration = requirePositive(compound.getInteger(EFFECT_DURATION_KEY), EFFECT_DURATION_KEY);
        textureIndex = requireTextureIndex(compound.getInteger(TEXTURE_INDEX_KEY));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        buffer.writeInt(effectDuration);
        buffer.writeByte(textureIndex);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        effectDuration = requirePositive(buffer.readInt(), EFFECT_DURATION_KEY);
        textureIndex = requireTextureIndex(buffer.readUnsignedByte());
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return true;
    }

    public int getEffectDuration() {
        return effectDuration;
    }

    public int getTextureIndex() {
        return textureIndex;
    }

    public boolean isSupportFadeActive() {
        return getSupportFadeStartTick() >= 0;
    }

    public float getSupportFadeFactor(float partialTicks) {
        int fadeStart = getSupportFadeStartTick();
        if (fadeStart < 0) {
            return 1;
        }
        float elapsed = ticksExisted + partialTicks - fadeStart;
        return Math.max(0, Math.min(1, 1 - elapsed / DISAPPEAR_TICKS));
    }

    private int getSupportFadeStartTick() {
        return dataWatcher.getWatchableObjectInt(SUPPORT_FADE_START_WATCHER);
    }

    private static int requirePositive(int value, String name) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " must be positive");
        }
        return value;
    }

    private static int requireTextureIndex(int value) {
        if (value < 0 || value >= TEXTURE_COUNT) {
            throw new IllegalArgumentException("textureIndex must be between 0 and " + (TEXTURE_COUNT - 1));
        }
        return value;
    }
}
