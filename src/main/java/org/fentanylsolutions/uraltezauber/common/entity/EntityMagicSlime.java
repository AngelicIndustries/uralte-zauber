package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.Team;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.minion.ISummonedCreature;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.minion.SummonedCreatureData;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellOwnership;
import org.fentanylsolutions.uraltezauber.common.ownership.SpellRelations;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import io.netty.buffer.ByteBuf;

/** Size-two magical slime which rides, slows, and damages one spell target. */
public final class EntityMagicSlime extends EntitySlime implements ISummonedCreature, IEntityAdditionalSpawnData {

    static final int ATTACK_INTERVAL_TICKS = 16;
    static final int SLOWNESS_DURATION_TICKS = 20;
    static final int SLOWNESS_AMPLIFIER = 2;

    private static final byte BURST_STATUS = 61;
    private static final int BURST_PARTICLE_COUNT = 30;
    private static final String ENTITY_NAME_KEY = "entity.uraltezauber.magic_slime.name";
    private static final String NAMEPLATE_KEY = "entity.uraltezauber.summoned_creature.nameplate";
    private static final String NAMEPLATE_FALLBACK_KEY = "entity.uraltezauber.summoned_creature.nameplate_fallback";
    private static final String ATTACK_SOUND = UralteZauber.MODID + ":entity.magic_slime.attack";
    private static final String SPLAT_SOUND = UralteZauber.MODID + ":entity.magic_slime.splat";
    private static final String EXPLODE_SOUND = UralteZauber.MODID + ":entity.magic_slime.explode";

    private final SummonedCreatureData summonedData = new SummonedCreatureData(this);
    private boolean removalEffectTriggered;

    public EntityMagicSlime(World world) {
        super(world);
        setSlimeSize(2);
        experienceValue = 0;
        setCanPickUpLoot(false);
    }

    public EntityMagicSlime(World world, OwnerIdentity owner, EntityLivingBase victim, int lifetimeTicks) {
        this(world);
        summonedData.setOwner(owner);
        summonedData.setRemainingLifetimeTicks(lifetimeTicks);
        setPosition(victim.posX, victim.posY, victim.posZ);
        mountEntity(victim);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();

        if (!worldObj.isRemote && isDead && worldObj.difficultySetting == EnumDifficulty.PEACEFUL && getHealth() > 0) {
            isDead = false;
        }
        if (!worldObj.isRemote && getHealth() <= 0) {
            setDead();
            return;
        }
        if (!worldObj.isRemote && !summonedData.hasOwner()) {
            setDead();
            return;
        }

        boolean expired = summonedData.tickLifetime();
        EntityLivingBase victim = ridingEntity instanceof EntityLivingBase living ? living : null;
        if (!worldObj.isRemote && (expired || victim == null || !victim.isEntityAlive())) {
            setDead();
            return;
        }
        if (victim != null && isAttackTick(ticksExisted)) {
            squishAmount = 0.5F;
            if (!worldObj.isRemote) {
                attackVictim(victim);
                playSound(ATTACK_SOUND, 1, 1);
            }
        }
    }

    private void attackVictim(EntityLivingBase victim) {
        OwnerIdentity owner = getOwnerIdentity();
        if (!SpellDamage.canAffect(owner, victim)) {
            return;
        }
        SpellDamage.attackIndirectWithoutKnockback(SpellIds.SLIME, this, owner, victim, 1, SpellDamageType.MAGIC);
        if (ridingEntity == victim && victim.isEntityAlive()) {
            victim
                .addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, SLOWNESS_DURATION_TICKS, SLOWNESS_AMPLIFIER));
        }
    }

    @Override
    protected void updateEntityActionState() {
        // The official magical slime is carried entirely by its victim.
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) {
        // Damage is dealt by the fixed pulse above, never by vanilla slime contact.
    }

    @Override
    protected boolean canDamagePlayer() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (source == DamageSource.inWall) {
            return false;
        }
        Entity attacker = source.getEntity();
        if (!GameplayConfig.allowFriendlyFire && attacker != null && isAlliedWithOwner(attacker)) {
            return false;
        }
        return super.attackEntityFrom(source, amount);
    }

    @Override
    public void setRevengeTarget(EntityLivingBase target) {
        if (target == null || isValidMinionTarget(target)) {
            super.setRevengeTarget(target);
        }
    }

    @Override
    public void setDead() {
        if (isDead && removalEffectTriggered) {
            return;
        }
        if (worldObj != null && !worldObj.isRemote && !removalEffectTriggered) {
            removalEffectTriggered = true;
            worldObj.setEntityState(this, BURST_STATUS);
            playSound(SPLAT_SOUND, 2.5F, 0.6F);
            playSound(EXPLODE_SOUND, 1, 0.5F);
        } else if (worldObj == null || worldObj.isRemote) {
            removalEffectTriggered = true;
        }
        detachFromVictim();
        isDead = true;
        setHealth(0);
    }

    @Override
    public void handleHealthUpdate(byte status) {
        if (status == BURST_STATUS) {
            if (!removalEffectTriggered) {
                removalEffectTriggered = true;
                spawnBurstParticles();
            }
            return;
        }
        super.handleHealthUpdate(status);
    }

    private void spawnBurstParticles() {
        for (int index = 0; index < BURST_PARTICLE_COUNT; index++) {
            double x = posX - 0.5 + rand.nextDouble();
            double y = posY - 0.5 + rand.nextDouble();
            double z = posZ - 0.5 + rand.nextDouble();
            worldObj.spawnParticle("slime", x, y, z, (x - posX) * 2, (y - posY) * 2, (z - posZ) * 2);
        }
    }

    private void detachFromVictim() {
        Entity victim = ridingEntity;
        if (victim != null && victim.riddenByEntity == this) {
            victim.riddenByEntity = null;
        }
        ridingEntity = null;
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        IEntityLivingData result = super.onSpawnWithEgg(data);
        setSlimeSize(2);
        experienceValue = 0;
        return result;
    }

    @Override
    public boolean isValidMinionTarget(EntityLivingBase target) {
        return target != this && target.isEntityAlive() && SpellDamage.canAffect(getOwnerIdentity(), target);
    }

    @Override
    public UUID getSpellOwnerId() {
        return summonedData.getOwnerId();
    }

    @Override
    public Entity getSpellOwnerEntity() {
        return getSummoner();
    }

    @Override
    public EntityLivingBase getSummoner() {
        return summonedData.getOwnerEntity();
    }

    @Override
    public int getRemainingLifetimeTicks() {
        return summonedData.getRemainingLifetimeTicks();
    }

    @Override
    public ResourceLocation getSummoningSpellId() {
        return SpellIds.SLIME;
    }

    @Override
    public Team getTeam() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? super.getTeam() : owner.getTeam();
    }

    @Override
    public String getCommandSenderName() {
        return getSummonedDisplayName();
    }

    @Override
    public String getCustomNameTag() {
        return getSummonedDisplayName();
    }

    @Override
    public IChatComponent func_145748_c_() {
        return new ChatComponentText(getSummonedDisplayName());
    }

    public String getSummonedDisplayName() {
        String entityName = StatCollector.translateToLocal(ENTITY_NAME_KEY);
        String ownerName = summonedData.getOwnerName();
        return ownerName.isEmpty() ? StatCollector.translateToLocalFormatted(NAMEPLATE_FALLBACK_KEY, entityName)
            : StatCollector.translateToLocalFormatted(NAMEPLATE_KEY, ownerName, entityName);
    }

    @Override
    public boolean hasCustomNameTag() {
        return summonedData.hasOwner();
    }

    @Override
    public boolean canPickUpLoot() {
        return false;
    }

    @Override
    protected Item getDropItem() {
        return null;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {}

    @Override
    protected void dropEquipment(boolean recentlyHit, int looting) {}

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 0;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean getCanSpawnHere() {
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        summonedData.writeToNbt(compound);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        float savedHealth = compound.hasKey("HealF", 99) ? compound.getFloat("HealF")
            : compound.hasKey("Health", 99) ? compound.getFloat("Health") : Float.NaN;
        super.readEntityFromNBT(compound);
        // EntitySlime's 1.7 NBT loader resets health while restoring its size.
        // This construct has a fixed official size and must retain damage.
        setSlimeSize(2);
        if (!Float.isNaN(savedHealth)) {
            setHealth(MathHelper.clamp_float(savedHealth, 0, getMaxHealth()));
        }
        experienceValue = 0;
        summonedData.readFromNbt(compound);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        summonedData.writeSpawnData(buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        summonedData.readSpawnData(buffer);
    }

    static boolean isAttackTick(int ticksExisted) {
        return ticksExisted % ATTACK_INTERVAL_TICKS == 1;
    }

    private OwnerIdentity getOwnerIdentity() {
        EntityLivingBase owner = getSummoner();
        return owner == null ? OwnerIdentity.of(getSpellOwnerId()) : OwnerIdentity.of(getSpellOwnerId(), owner);
    }

    private boolean isAlliedWithOwner(Entity target) {
        return SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
    }
}
