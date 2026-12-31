package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.effect.PotionEffectNetworkSync;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Shared hovering totem lifecycle; effect radius is deliberately independent of its small body. */
public final class EntitySpellTotem extends EntityTimedArea {

    private boolean radiant, finished;
    /**
     * A Font of Mana on the totem: the share of its harm its ring's allies take in, and whether its caster pays for it.
     */
    private double fontShare;
    private boolean fontSustained;
    /** Counts each Font laid on, so that the one a recast replaces doesn't lift the new one when it goes. */
    private int fontGeneration;
    private int maxTargets = 1, effectDuration = 120, effectStrength;
    private float maxBurst = 10;

    public EntitySpellTotem(World world) {
        super(world);
        resize();
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, Float.valueOf(0));
        // The ring of a Font of Mana on it, for watchers to draw; 0 for none
        dataWatcher.addObject(21, Float.valueOf(0));
    }

    @Override
    protected void resize() {
        setSize(1, 1);
    }

    public boolean isRadiant() {
        return radiant;
    }

    public int getMaxTargets() {
        return maxTargets;
    }

    public float getDrained() {
        return dataWatcher.getWatchableObjectFloat(20);
    }

    /** The radius of the ring of a Font of Mana on the totem, or 0 for none. */
    public float getFontRadius() {
        return dataWatcher.getWatchableObjectFloat(21);
    }

    public boolean hasFont() {
        return getFontRadius() > 0;
    }

    /**
     * Lays a Font of Mana on the totem: allies within {@code radius} take in {@code share} of the harm it deals as
     * mana. Returns its generation, which {@link #liftFont(int)} takes to lift it and no later one.
     */
    public int layFont(double radius, double share, boolean sustained) {
        dataWatcher.updateObject(21, Float.valueOf((float) Math.max(0.5, Math.min(32, radius))));
        fontShare = Math.max(0, Math.min(1, share));
        fontSustained = sustained;
        return ++fontGeneration;
    }

    /** Whether the Font of Mana of this generation is still the one on the totem. */
    public boolean holdsFont(int generation) {
        return hasFont() && generation == fontGeneration;
    }

    /** Lifts the Font of Mana of this generation, if it is still the one on the totem. */
    public void liftFont(int generation) {
        if (generation != fontGeneration || !hasFont()) return;
        dataWatcher.updateObject(21, Float.valueOf(0));
        fontShare = 0;
        fontSustained = false;
    }

    /** The totem harmed something by {@code damage}: allies in its Font's ring take their share in as mana. */
    public void leechFrom(float damage) {
        if (!hasFont() || damage <= 0 || fontShare <= 0) return;
        float radius = getFontRadius();
        for (Object object : worldObj.playerEntities) {
            if (!(object instanceof net.minecraft.entity.player.EntityPlayer player) || !player.isEntityAlive()
                || player.getDistanceSq(posX, player.posY, posZ) > radius * radius
                || Math.abs(player.posY - posY) > radius
                || !ally(player)) continue;
            industries.angelic.uraltezauber.common.magic.MagicStats.getOrCreate(player)
                .leech(damage * fontShare);
        }
    }

    public void configure(boolean radiant, int targets, float maxBurst, int duration, int strength) {
        if (targets < 0 || targets > 64 || !Float.isFinite(maxBurst) || maxBurst < 0)
            throw new IllegalArgumentException("Invalid totem targets/burst");
        this.radiant = radiant;
        maxTargets = targets;
        this.maxBurst = maxBurst;
        effectDuration = Math.max(0, Math.min(72000, duration));
        effectStrength = Math.max(0, Math.min(255, strength));
    }

    @Override
    public void onUpdate() {
        if (!worldObj.isRemote && remaining(0) <= 0 && !isDead) {
            despawn();
            return;
        }
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            UralteZauber.proxy.updateTotem(this);
            return;
        }
        // A Font of Mana its caster no longer pays for, as after a restart, is lifted
        if (fontSustained && ticksExisted % industries.angelic.uraltezauber.common.magic.SustainedCasts.INTERVAL == 0
            && !industries.angelic.uraltezauber.common.magic.SustainedCasts.holds(getSpellOwnerId(), this))
            liftFont(fontGeneration);
        List<EntityLivingBase> targets = selectTargets(nearby());
        for (EntityLivingBase target : targets) {
            boolean friendly = radiant && ally(target);
            if (friendly) {
                if (target.ticksExisted % 8 == 0) target.heal(healing);
            } else if (target.ticksExisted % Math.max(1, target.maxHurtResistantTime) == 1) {
                if (SpellDamage.attackIndirectWithoutKnockback(
                    spellId(),
                    this,
                    getOwnerIdentity(),
                    target,
                    power,
                    radiant ? SpellDamageType.RADIANT : SpellDamageType.WITHER)) {
                    leechFrom(power);
                    if (!radiant) dataWatcher.updateObject(20, Float.valueOf(Math.min(100000, getDrained() + power)));
                }
            }
            if (ticksExisted % 3 == 0) beam(target);
        }
    }

    private ResourceLocation spellId() {
        return radiant ? SpellIds.RADIANT_TOTEM : SpellIds.WITHERING_TOTEM;
    }

    private List<EntityLivingBase> nearby() {
        List<EntityLivingBase> nearby = new ArrayList<>();
        for (Object object : worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, boundingBox.expand(radius, radius, radius))) {
            EntityLivingBase target = (EntityLivingBase) object;
            if (target.isEntityAlive() && target.getDistanceSq(posX, posY, posZ) <= radius * radius) nearby.add(target);
        }
        nearby.sort(Comparator.comparingDouble(e -> e.getDistanceSqToEntity(this)));
        return nearby;
    }

    /** Input is distance-sorted. Injured allies consume the same target budget as enemies. */
    List<EntityLivingBase> selectTargets(List<EntityLivingBase> nearby) {
        List<EntityLivingBase> selected = new ArrayList<>(Math.min(maxTargets, nearby.size()));
        if (radiant) for (EntityLivingBase target : nearby) if (selected.size() < maxTargets && target.isEntityAlive()
            && ally(target)
            && target.getHealth() < target.getMaxHealth()) selected.add(target);
        for (EntityLivingBase target : nearby) if (selected.size() < maxTargets && target.isEntityAlive()
            && !ally(target)
            && SpellDamage.canAffect(getOwnerIdentity(), target)) selected.add(target);
        return selected;
    }

    private boolean ally(EntityLivingBase target) {
        return getSpellOwnerId().equals(target.getUniqueID())
            || SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(target));
    }

    private void beam(EntityLivingBase target) {
        Vec3 start = Vec3.createVectorHelper(posX, posY + .5, posZ);
        Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height / 2, target.posZ);
        Vec3 offset = start.subtract(end);
        if (offset.lengthVector() > .001) UralteZauberNetwork.sendSpellRayEffect(
            spellId(),
            new SpellRayTrace(start, offset.normalize(), new MovingObjectPosition(target), offset.lengthVector()),
            worldObj.provider.dimensionId);
    }

    @Override
    public void despawn() {
        if (finished) return;
        finished = true;
        if (!worldObj.isRemote) {
            if (!radiant) {
                float damage = burstDamage(getDrained(), maxBurst);
                if (damage > 0) for (EntityLivingBase target : nearby()) if (SpellDamage.attackIndirectWithoutKnockback(
                    spellId(),
                    this,
                    getOwnerIdentity(),
                    target,
                    damage,
                    SpellDamageType.MAGIC) && leechedFrom(damage) && target.isEntityAlive() && effectDuration > 0) {
                        target.addPotionEffect(new PotionEffect(Potion.wither.id, effectDuration, effectStrength));
                        PotionEffectNetworkSync.broadcastApplied(Potion.wither, target);
                    }
                UralteZauberNetwork.sendSpellAreaEffect(spellId(), worldObj, posX, posY + .5, posZ, radius);
            }
            playSound("uraltezauber:entity." + (radiant ? "radiant_totem.vanish" : "withering_totem.explode"), 1, 1);
        }
        super.despawn();
    }

    private boolean leechedFrom(float damage) {
        leechFrom(damage);
        return true;
    }

    public static float burstDamage(float drained, float cap) {
        return Math.max(0, Math.min(drained * .2F, cap));
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setBoolean("radiant", radiant);
        nbt.setInteger("maxTargets", maxTargets);
        nbt.setFloat("maxBurst", maxBurst);
        nbt.setFloat("drained", getDrained());
        nbt.setInteger("effectDuration", effectDuration);
        nbt.setInteger("effectStrength", effectStrength);
        if (hasFont()) {
            nbt.setFloat("fontRadius", getFontRadius());
            nbt.setDouble("fontShare", fontShare);
            nbt.setBoolean("fontSustained", fontSustained);
        }
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        configure(
            nbt.getBoolean("radiant"),
            nbt.getInteger("maxTargets"),
            nbt.getFloat("maxBurst"),
            nbt.getInteger("effectDuration"),
            nbt.getInteger("effectStrength"));
        float drained = nbt.getFloat("drained");
        dataWatcher
            .updateObject(20, Float.valueOf(Float.isFinite(drained) ? Math.max(0, Math.min(100000, drained)) : 0));
        if (nbt.hasKey("fontRadius"))
            layFont(nbt.getFloat("fontRadius"), nbt.getDouble("fontShare"), nbt.getBoolean("fontSustained"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeBoolean(radiant);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        radiant = data.readBoolean();
    }
}
