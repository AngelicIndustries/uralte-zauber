package industries.angelic.uraltezauber.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.SustainedCasts;
import industries.angelic.uraltezauber.common.ownership.SpellOwnership;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.behavior.EvadeBehavior;
import industries.angelic.uraltezauber.common.world.OrientedBarrierBounds;
import industries.angelic.uraltezauber.config.MagicConfig;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;
import io.netty.buffer.ByteBuf;

/** The network position is the supporting surface, never the moving buried model origin. */
public final class EntityIceBarrier extends EntityTimedArea {

    /** Ticks a piece takes to sink away, and between the strikes of a monster pressed against it. */
    private static final int SINK_TICKS = 20, STRIKE_TICKS = 20;
    /** Pieces in a wall whose blows cost the Forcefield's mana for its default radius. */
    public static final int REFERENCE_PIECES = 3;

    private float scale = 1;
    private int delay;
    /** How many times a reference wall's mana a sustained piece's caster pays to stop a blow: a wide wall is thin. */
    private float thinness = 1;
    private boolean extensionSound, sinkSound;
    private OrientedBarrierBounds collisionBounds;

    public EntityIceBarrier(World world) {
        super(world);
        resize();
    }

    public void initializeBarrier(OwnerIdentity owner, double x, double y, double z, int duration, float scale,
        int delay, float yaw) {
        if (!validShape(scale, delay) || duration <= 0 || duration > 72000)
            throw new IllegalArgumentException("Invalid ice barrier");
        this.scale = scale;
        this.delay = delay;
        rotationYaw = prevRotationYaw = yaw;
        initialize(owner, x, y, z, duration + delay, 1, 0, 0);
        updateBounds();
    }

    public static boolean validShape(float scale, int delay) {
        return Float.isFinite(scale) && scale > 0 && scale <= 4 && delay >= 0 && delay <= 100;
    }

    @Override
    protected void resize() {
        setSize(1.8F * Math.max(0.1F, scale), 1.05F * Math.max(0.1F, scale));
        updateBounds();
    }

    @Override
    public void setPosition(double x, double y, double z) {
        super.setPosition(x, y, z);
        updateBounds();
    }

    @Override
    public void setRotation(float yaw, float pitch) {
        super.setRotation(yaw, pitch);
        updateBounds();
    }

    private void updateBounds() {
        double visible = Math.max(0.001, height + extensionOffset(0));
        collisionBounds = new OrientedBarrierBounds(posX, posY, posZ, width, visible, 0.4 * scale, rotationYaw);
        if ((Object) this instanceof industries.angelic.uraltezauber.mixininterfaces.IOrientedEntityBounds carrier)
            carrier.uraltezauber$setOrientedBounds(collisionBounds);
        else boundingBox.setBounds(
            collisionBounds.minX,
            collisionBounds.minY,
            collisionBounds.minZ,
            collisionBounds.maxX,
            collisionBounds.maxY,
            collisionBounds.maxZ);
    }

    public float getScale() {
        return scale;
    }

    public void setThinness(float thinness) {
        if (Float.isFinite(thinness) && thinness > 0) this.thinness = thinness;
    }

    /** Whether it no longer holds its place: sinking away, at the end of its time or let go, or being replaced. */
    public boolean isEnding() {
        return isLetGo() || isBeingReplaced() || remaining(0) < SINK_TICKS;
    }

    /** Let go, a wall sinks as it rose: each piece whole, the middle first. */
    @Override
    protected void endIn(int ticks) {
        super.endIn(Math.max(ticks, SINK_TICKS) + delay);
    }

    public float extensionOffset(float partial) {
        return extensionOffset((float) age(partial), remaining(partial), delay, scale);
    }

    public static float extensionOffset(float age, float remaining, int delay, float scale) {
        float offset = -1.5F * scale * (1 - Math.max(0, Math.min(1, (age - delay) / 3)));
        if (remaining < 20) {
            float sink = Math.max(0, 20 - remaining);
            offset -= 0.005F * sink * (sink + 1) * scale;
        }
        return offset;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead && height + extensionOffset(0) > 0.01;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return canBeCollidedWith() ? collisionBounds : null;
    }

    public Vec3 intercept(Vec3 start, Vec3 end) {
        if (!canBeCollidedWith()) return null;
        if (collisionBounds.isVecInside(start)) return start;
        var hit = collisionBounds.calculateIntercept(start, end);
        return hit == null ? null : hit.hitVec;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        updateBounds();
        if (isDead || worldObj.isRemote) return;
        if (!extensionSound && age(0) > delay) {
            extensionSound = true;
            playSound("uraltezauber:entity.ice_barrier.extend", 1, 1.5F);
        }
        // Sinking, it sounds as it did rising
        if (!sinkSound && remaining(0) < SINK_TICKS) {
            sinkSound = true;
            playSound("uraltezauber:entity.ice_barrier.extend", 1, 1.5F);
        }
        if (!canBeCollidedWith()) return;
        // Only an entity caught in the rising panel needs an ejection impulse.
        for (Object object : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox)) {
            if (!(object instanceof EntityLivingBase entity) || !collisionBounds.intersectsWith(entity.boundingBox)
                || !SpellMovement.canMove(getOwnerIdentity(), entity)) continue;
            double yaw = Math.toRadians(rotationYaw), nx = -Math.sin(yaw), nz = Math.cos(yaw);
            double side = Math.signum((entity.posX - posX) * nx + (entity.posZ - posZ) * nz);
            if (side == 0) side = 1;
            entity.addVelocity(nx * side * 0.25, 0, nz * side * 0.25);
            EvadeBehavior.syncVelocity(entity);
        }
        // A monster after someone, pressed against a sustained wall in its way, strikes it as it would them
        if (!isSustainedCast() || ticksExisted % STRIKE_TICKS != 0) return;
        for (Object object : worldObj.getEntitiesWithinAABBExcludingEntity(this, boundingBox.expand(0.6, 0.2, 0.6))) {
            if (!(object instanceof EntityMob mob) || mob instanceof EntityCreeper
                || !mob.isEntityAlive()
                || mob.getAttackTarget() == null
                || !collisionBounds.intersectsWith(mob.boundingBox.expand(0.4, 0, 0.4))
                || SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(mob))) continue;
            mob.swingItem();
            IAttributeInstance strength = mob.getEntityAttribute(SharedMonsterAttributes.attackDamage);
            attackEntityFrom(
                DamageSource.causeMobDamage(mob),
                strength == null ? 1 : (float) Math.max(1, strength.getAttributeValue()));
            if (isDead) return;
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        if (worldObj.isRemote || isDead) return false;
        // A projectile breaks on the wall, striking once, rather than bouncing about in it and striking each tick
        Entity direct = source.getSourceOfDamage();
        boolean projectile = direct != null && direct != source.getEntity()
            && !source.isExplosion()
            && !(direct instanceof EntityLivingBase);
        if (projectile && direct.isDead) return false;
        if (projectile) direct.setDead();
        playSound(
            Blocks.ice.stepSound.getBreakSound(),
            (Blocks.ice.stepSound.getVolume() + 1.0F) / 2.0F,
            Blocks.ice.stepSound.getPitch() * 0.8F);
        // A sustained wall stops a blow with its caster's magic, as a Forcefield does, and shatters when they can't
        // pay;
        // its caster's own blows, and their allies', cost nothing
        Entity attacker = source.getEntity();
        boolean blow = attacker != null || source.getSourceOfDamage() != null || source.isExplosion();
        boolean friendly = attacker != null && (attacker.getUniqueID()
            .equals(getSpellOwnerId())
            || SpellRelations.isAllied(getOwnerIdentity(), SpellOwnership.resolve(attacker)));
        if (isSustainedCast() && blow && !friendly && amount > 0) {
            Entity owner = getSpellOwnerEntity();
            double mana = Math.max(1, amount) * MagicConfig.forcefield.manaPerDamage
                * thinness
                * MagicKnobsConfig.spellCost;
            if (!(owner instanceof EntityPlayer caster) || !caster.isEntityAlive()
                || MagicChanneling.absorb(caster, element(), mana, "frost barrier hit") < 1) shatterWall(owner);
        }
        return false;
    }

    /** Shatters every piece of this sustained wall at once. */
    private void shatterWall(Entity owner) {
        var around = AxisAlignedBB.getBoundingBox(posX - 24, posY - 8, posZ - 24, posX + 24, posY + 8, posZ + 24);
        for (Object other : worldObj.getEntitiesWithinAABB(EntityIceBarrier.class, around))
            if (other instanceof EntityIceBarrier piece && piece.isSustainedCast()
                && piece.getSpellOwnerId()
                    .equals(getSpellOwnerId()))
                piece.shatter();
        if (owner instanceof EntityPlayer caster) SustainedCasts.release(caster, SpellIds.FROST_BARRIER, null);
    }

    private void shatter() {
        if (isDead) return;
        // The sound and the shards of breaking ice
        worldObj.playAuxSFX(
            2001,
            MathHelper.floor_double(posX),
            MathHelper.floor_double(posY + height / 2),
            MathHelper.floor_double(posZ),
            Block.getIdFromBlock(Blocks.ice));
        setDead();
    }

    private static SpellElement element() {
        var definition = SpellDataManager.current()
            .get(SpellIds.FROST_BARRIER);
        return definition == null ? SpellElement.ICE : definition.getElement();
    }

    @Override
    public boolean isBurning() {
        return false;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound tag) {
        super.writeConstructToNBT(tag);
        tag.setFloat("scale", scale);
        tag.setInteger("delay", delay);
        tag.setBoolean("extended", extensionSound);
        tag.setFloat("thinness", thinness);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound tag) {
        super.readConstructFromNBT(tag);
        readShape(tag.getFloat("scale"), tag.getInteger("delay"));
        extensionSound = tag.getBoolean("extended");
        if (tag.hasKey("thinness")) setThinness(tag.getFloat("thinness"));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeFloat(scale);
        buffer.writeInt(delay);
        buffer.writeFloat(rotationYaw);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        readShape(buffer.readFloat(), buffer.readInt());
        rotationYaw = prevRotationYaw = buffer.readFloat();
        updateBounds();
    }

    private void readShape(float scale, int delay) {
        if (!validShape(scale, delay)) {
            setDead();
            return;
        }
        this.scale = scale;
        this.delay = delay;
        resize();
    }
}
