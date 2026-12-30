package industries.angelic.uraltezauber.common.entity;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S2BPacketChangeGameState;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.common.registry.IThrowableEntity;
import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.ownership.ISpellOwned;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import io.netty.buffer.ByteBuf;

/**
 * Shared directed-projectile implementation matching Wizardry 1.12's
 * arrow-derived spell projectiles.
 */
public abstract class EntityMagicArrow extends Entity
    implements IProjectile, ISpellOwned, IEntityAdditionalSpawnData, IThrowableEntity {

    public static final double LAUNCH_Y_OFFSET = ProjectileFlight.LAUNCH_Y_OFFSET;

    private static final String BLOCK_X_KEY = "xTile";
    private static final String BLOCK_Y_KEY = "yTile";
    private static final String BLOCK_Z_KEY = "zTile";
    private static final String BLOCK_ID_KEY = "inTile";
    private static final String BLOCK_DATA_KEY = "inData";
    private static final String IN_GROUND_KEY = "inGround";
    private static final String GROUND_TIME_KEY = "groundTime";
    private static final String SHAKE_KEY = "shake";
    private static final String OWNER_MOST_KEY = "ownerMost";
    private static final String OWNER_LEAST_KEY = "ownerLeast";
    private static final int EMBEDDED_WATCHER = 16;
    private static final int EMBEDDED_X_WATCHER = 17;
    private static final int EMBEDDED_Y_WATCHER = 18;
    private static final int EMBEDDED_Z_WATCHER = 19;
    private static final double NETWORK_POSITION_SCALE = 32;

    private int blockX = -1;
    private int blockY = -1;
    private int blockZ = -1;
    private Block stuckInBlock;
    private int stuckMetadata;
    private boolean inGround;
    private int ticksInGround;
    private int ticksInAir;
    private UUID ownerId;
    private Entity ownerEntity;

    public int arrowShake;

    protected EntityMagicArrow(World world) {
        super(world);
        renderDistanceWeight = 10;
        setSize(0.5F, 0.5F);
        ownerId = getUniqueID();
    }

    protected EntityMagicArrow(World world, EntityLivingBase caster) {
        this(world);
        setThrower(caster);
    }

    protected EntityMagicArrow(World world, OwnerIdentity owner) {
        this(world);
        ownerId = Objects.requireNonNull(owner, "owner")
            .getId();
        ownerEntity = owner.getEntity();
    }

    @Override
    protected void entityInit() {
        dataWatcher.addObject(EMBEDDED_WATCHER, Byte.valueOf((byte) 0));
        dataWatcher.addObject(EMBEDDED_X_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(EMBEDDED_Y_WATCHER, Integer.valueOf(0));
        dataWatcher.addObject(EMBEDDED_Z_WATCHER, Integer.valueOf(0));
    }

    public final void aim(EntityLivingBase caster, float speed) {
        setThrower(Objects.requireNonNull(caster, "caster"));
        setLocationAndAngles(
            caster.posX,
            caster.posY + caster.getEyeHeight() - LAUNCH_Y_OFFSET,
            caster.posZ,
            caster.rotationYaw,
            caster.rotationPitch);
        posX -= MathHelper.cos(rotationYaw / 180 * (float) Math.PI) * ProjectileFlight.THROW_SIDE_OFFSET;
        posY -= ProjectileFlight.ARROW_DROP;
        posZ -= MathHelper.sin(rotationYaw / 180 * (float) Math.PI) * ProjectileFlight.THROW_SIDE_OFFSET;
        setPosition(posX, posY, posZ);
        motionX = -MathHelper.sin(rotationYaw / 180 * (float) Math.PI)
            * MathHelper.cos(rotationPitch / 180 * (float) Math.PI);
        motionY = -MathHelper.sin(rotationPitch / 180 * (float) Math.PI);
        motionZ = MathHelper.cos(rotationYaw / 180 * (float) Math.PI)
            * MathHelper.cos(rotationPitch / 180 * (float) Math.PI);
        setThrowableHeading(motionX, motionY, motionZ, speed * ProjectileFlight.ARROW_AIM_BOOST, 1);
    }

    public final void launch(double x, double y, double z, Vec3 direction, float speed, float inaccuracy) {
        setPosition(x, y, z);
        setThrowableHeading(direction.xCoord, direction.yCoord, direction.zCoord, speed, inaccuracy);
    }

    protected abstract ResourceLocation getSpellId();

    protected abstract float getSpellDamage();

    protected SpellDamageType getSpellDamageType() {
        return SpellDamageType.MAGIC;
    }

    protected int getLifetime() {
        return -1;
    }

    protected boolean hasGravity() {
        return true;
    }

    protected boolean hasDeceleration() {
        return true;
    }

    protected boolean hasOverpenetration() {
        return false;
    }

    private final SeekingRingGuidance ringGuidance = new SeekingRingGuidance(this);

    protected void tickInAir() {}

    protected void tickInGround() {
        setDead();
    }

    protected final int getTicksInGround() {
        return ticksInGround;
    }

    protected void onLivingHit(EntityLivingBase target) {}

    protected void onBlockHit(MovingObjectPosition hit) {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (getLifetime() >= 0 && ticksExisted > getLifetime()) {
            setDead();
            return;
        }
        resolveOwnerEntity();
        initializeRotation();
        applySyncedEmbedding();

        if (!inGround) {
            Block currentBlock = worldObj.getBlock(blockX, blockY, blockZ);
            if (currentBlock.getMaterial() != Material.air) {
                currentBlock.setBlockBoundsBasedOnState(worldObj, blockX, blockY, blockZ);
                AxisAlignedBB bounds = currentBlock.getCollisionBoundingBoxFromPool(worldObj, blockX, blockY, blockZ);
                if (bounds != null && bounds.isVecInside(Vec3.createVectorHelper(posX, posY, posZ))) {
                    inGround = true;
                }
            }
        }
        if (arrowShake > 0) {
            arrowShake--;
        }
        if (inGround) {
            ticksInGround++;
            tickInGround();
            return;
        }

        ticksInAir++;
        ringGuidance.tick(getSpellOwnerEntity());
        tickInAir();
        Vec3 origin = Vec3.createVectorHelper(posX, posY, posZ);
        Vec3 end = Vec3.createVectorHelper(posX + motionX, posY + motionY, posZ + motionZ);
        MovingObjectPosition hit = worldObj.func_147447_a(copy(origin), copy(end), false, true, false);
        if (hit != null) {
            end = hit.hitVec;
        }
        Entity entityHit = nearestEntityHit(origin, end);
        if (entityHit != null) {
            hit = new MovingObjectPosition(entityHit);
        }
        if (hit != null) {
            if (hit.entityHit != null) {
                if (!worldObj.isRemote) {
                    impactEntity(hit.entityHit);
                }
            } else if (!worldObj.isRemote) {
                embedInBlock(hit);
            }
        }
        if (isDead || inGround) {
            return;
        }

        posX += motionX;
        posY += motionY;
        posZ += motionZ;
        updateRotation();
        double drag = ProjectileFlight.ARROW.drag(isInWater());
        if (isInWater()) {
            for (int index = 0; index < 4; index++) {
                worldObj.spawnParticle(
                    "bubble",
                    posX - motionX * 0.25,
                    posY - motionY * 0.25,
                    posZ - motionZ * 0.25,
                    motionX,
                    motionY,
                    motionZ);
            }
        }
        if (isWet()) {
            extinguish();
        }
        if (hasDeceleration()) {
            motionX *= drag;
            motionY *= drag;
            motionZ *= drag;
        }
        if (hasGravity()) {
            motionY -= ProjectileFlight.ARROW.gravity;
        }
        setPosition(posX, posY, posZ);
        func_145775_I();
    }

    @Override
    public void setThrowableHeading(double x, double y, double z, float speed, float randomness) {
        float length = MathHelper.sqrt_double(x * x + y * y + z * z);
        if (length == 0) {
            return;
        }
        x /= length;
        y /= length;
        z /= length;
        x += rand.nextGaussian() * (rand.nextBoolean() ? -1 : 1) * 0.0075 * randomness;
        y += rand.nextGaussian() * (rand.nextBoolean() ? -1 : 1) * 0.0075 * randomness;
        z += rand.nextGaussian() * (rand.nextBoolean() ? -1 : 1) * 0.0075 * randomness;
        motionX = x * speed;
        motionY = y * speed;
        motionZ = z * speed;
        float horizontal = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
        prevRotationYaw = rotationYaw = (float) (Math.atan2(motionX, motionZ) * 180 / Math.PI);
        prevRotationPitch = rotationPitch = (float) (Math.atan2(motionY, horizontal) * 180 / Math.PI);
        ticksInGround = 0;
    }

    @Override
    public void setVelocity(double x, double y, double z) {
        if (worldObj != null && worldObj.isRemote && isSyncedEmbedded()) {
            motionX = 0;
            motionY = 0;
            motionZ = 0;
            return;
        }
        super.setVelocity(x, y, z);
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        if (worldObj != null && worldObj.isRemote && isSyncedEmbedded()) {
            double embeddedX = decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_X_WATCHER));
            double embeddedY = decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_Y_WATCHER));
            double embeddedZ = decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_Z_WATCHER));
            super.setPositionAndRotation2(embeddedX, embeddedY, embeddedZ, yaw, pitch, increments);
            pinEmbeddedPosition(embeddedX, embeddedY, embeddedZ);
            return;
        }
        super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
    }

    @Override
    public UUID getSpellOwnerId() {
        return Objects.requireNonNull(ownerId, "ownerId");
    }

    @Override
    public Entity getSpellOwnerEntity() {
        return resolveOwnerEntity();
    }

    @Override
    public EntityLivingBase getThrower() {
        Entity owner = resolveOwnerEntity();
        return owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null;
    }

    @Override
    public void setThrower(Entity entity) {
        if (entity != null) {
            ownerId = entity.getUniqueID();
            ownerEntity = entity;
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {
        compound.setInteger(BLOCK_X_KEY, blockX);
        compound.setInteger(BLOCK_Y_KEY, blockY);
        compound.setInteger(BLOCK_Z_KEY, blockZ);
        compound.setInteger(BLOCK_ID_KEY, stuckInBlock == null ? 0 : Block.getIdFromBlock(stuckInBlock));
        compound.setInteger(BLOCK_DATA_KEY, stuckMetadata);
        compound.setBoolean(IN_GROUND_KEY, inGround);
        compound.setInteger(GROUND_TIME_KEY, ticksInGround);
        compound.setInteger(SHAKE_KEY, arrowShake);
        compound.setLong(OWNER_MOST_KEY, ownerId.getMostSignificantBits());
        compound.setLong(OWNER_LEAST_KEY, ownerId.getLeastSignificantBits());
        writeSpellData(compound);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {
        blockX = compound.getInteger(BLOCK_X_KEY);
        blockY = compound.getInteger(BLOCK_Y_KEY);
        blockZ = compound.getInteger(BLOCK_Z_KEY);
        stuckInBlock = Block.getBlockById(compound.getInteger(BLOCK_ID_KEY));
        stuckMetadata = compound.getInteger(BLOCK_DATA_KEY);
        inGround = compound.getBoolean(IN_GROUND_KEY);
        ticksInGround = Math.max(0, compound.getInteger(GROUND_TIME_KEY));
        arrowShake = Math.max(0, compound.getInteger(SHAKE_KEY));
        UUID loadedOwner = new UUID(compound.getLong(OWNER_MOST_KEY), compound.getLong(OWNER_LEAST_KEY));
        if (loadedOwner.getMostSignificantBits() != 0 || loadedOwner.getLeastSignificantBits() != 0) {
            ownerId = loadedOwner;
        }
        ownerEntity = null;
        readSpellData(compound);
        if (inGround) {
            updateEmbeddedWatchers(posX, posY, posZ);
        }
    }

    protected abstract void writeSpellData(NBTTagCompound compound);

    protected abstract void readSpellData(NBTTagCompound compound);

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        buffer.writeLong(ownerId.getMostSignificantBits());
        buffer.writeLong(ownerId.getLeastSignificantBits());
        writeSpellSpawnData(buffer);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        ownerId = new UUID(buffer.readLong(), buffer.readLong());
        ownerEntity = null;
        readSpellSpawnData(buffer);
    }

    protected abstract void writeSpellSpawnData(ByteBuf buffer);

    protected abstract void readSpellSpawnData(ByteBuf buffer);

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean canAttackWithItem() {
        return false;
    }

    private Entity nearestEntityHit(Vec3 origin, Vec3 end) {
        List<?> candidates = worldObj.getEntitiesWithinAABBExcludingEntity(
            this,
            boundingBox.addCoord(motionX, motionY, motionZ)
                .expand(1, 1, 1));
        Entity closest = null;
        double closestDistance = Double.MAX_VALUE;
        for (Object candidateObject : candidates) {
            if (!(candidateObject instanceof Entity candidate) || !candidate.canBeCollidedWith()
                || candidate == getThrower() && ticksInAir < ProjectileFlight.ARROW.graceTicks
                || isInvulnerablePlayer(candidate)) {
                continue;
            }
            MovingObjectPosition intercept = candidate.boundingBox
                .expand(ProjectileFlight.ENTITY_MARGIN, ProjectileFlight.ENTITY_MARGIN, ProjectileFlight.ENTITY_MARGIN)
                .calculateIntercept(origin, end);
            if (intercept == null) {
                continue;
            }
            double distance = origin.distanceTo(intercept.hitVec);
            if (distance < closestDistance) {
                closest = candidate;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private void impactEntity(Entity target) {
        boolean damaged = SpellDamage
            .attackIndirectProjectile(getSpellId(), this, this, target, getSpellDamage(), getSpellDamageType());
        if (damaged && target instanceof EntityLivingBase living) {
            onLivingHit(living);
            EntityLivingBase caster = getThrower();
            if (caster != null) {
                EnchantmentHelper.func_151384_a(living, caster);
                EnchantmentHelper.func_151385_b(caster, living);
                if (living != caster && living instanceof EntityPlayer && caster instanceof EntityPlayerMP player) {
                    player.playerNetServerHandler.sendPacket(new S2BPacketChangeGameState(6, 0));
                }
            }
        }
        if (!hasOverpenetration() && (!damaged || !(target instanceof EntityEnderman))) {
            setDead();
        }
    }

    private void embedInBlock(MovingObjectPosition hit) {
        blockX = hit.blockX;
        blockY = hit.blockY;
        blockZ = hit.blockZ;
        stuckInBlock = worldObj.getBlock(blockX, blockY, blockZ);
        stuckMetadata = worldObj.getBlockMetadata(blockX, blockY, blockZ);
        publishEmbeddedPosition(hit.hitVec.xCoord, hit.hitVec.yCoord, hit.hitVec.zCoord);
        onBlockHit(hit);
        if (stuckInBlock.getMaterial() != Material.air) {
            stuckInBlock.onEntityCollidedWithBlock(worldObj, blockX, blockY, blockZ, this);
        }
    }

    void publishEmbeddedPosition(double x, double y, double z) {
        pinEmbeddedPosition(x, y, z);
        motionX = 0;
        motionY = 0;
        motionZ = 0;
        inGround = true;
        arrowShake = 7;
        updateEmbeddedWatchers(x, y, z);
    }

    private void updateEmbeddedWatchers(double x, double y, double z) {
        dataWatcher.updateObject(EMBEDDED_X_WATCHER, Integer.valueOf(encodePosition(x)));
        dataWatcher.updateObject(EMBEDDED_Y_WATCHER, Integer.valueOf(encodePosition(y)));
        dataWatcher.updateObject(EMBEDDED_Z_WATCHER, Integer.valueOf(encodePosition(z)));
        dataWatcher.updateObject(EMBEDDED_WATCHER, Byte.valueOf((byte) 1));
    }

    boolean isEmbedded() {
        return inGround;
    }

    private void applySyncedEmbedding() {
        if (!worldObj.isRemote || !isSyncedEmbedded()) {
            return;
        }
        if (!inGround) {
            arrowShake = 7;
        }
        inGround = true;
        motionX = 0;
        motionY = 0;
        motionZ = 0;
        pinEmbeddedPosition(
            decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_X_WATCHER)),
            decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_Y_WATCHER)),
            decodePosition(dataWatcher.getWatchableObjectInt(EMBEDDED_Z_WATCHER)));
    }

    private void pinEmbeddedPosition(double x, double y, double z) {
        setPosition(x, y, z);
        prevPosX = lastTickPosX = x;
        prevPosY = lastTickPosY = y;
        prevPosZ = lastTickPosZ = z;
    }

    private boolean isSyncedEmbedded() {
        return dataWatcher.getWatchableObjectByte(EMBEDDED_WATCHER) != 0;
    }

    private static int encodePosition(double position) {
        return MathHelper.floor_double(position * NETWORK_POSITION_SCALE);
    }

    private static double decodePosition(int encoded) {
        return encoded / NETWORK_POSITION_SCALE;
    }

    private Entity resolveOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        if (worldObj == null) {
            return null;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        if (player != null) {
            ownerEntity = player;
            return player;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof Entity entity && ownerId.equals(entity.getUniqueID())) {
                ownerEntity = entity;
                return entity;
            }
        }
        return null;
    }

    private boolean isInvulnerablePlayer(Entity candidate) {
        if (!(candidate instanceof EntityPlayer player)) {
            return false;
        }
        EntityLivingBase caster = getThrower();
        return player.capabilities.disableDamage
            || caster instanceof EntityPlayer casterPlayer && !casterPlayer.canAttackPlayer(player);
    }

    private void initializeRotation() {
        if (prevRotationPitch == 0 && prevRotationYaw == 0) {
            float horizontal = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
            prevRotationYaw = rotationYaw = (float) (Math.atan2(motionX, motionZ) * 180 / Math.PI);
            prevRotationPitch = rotationPitch = (float) (Math.atan2(motionY, horizontal) * 180 / Math.PI);
        }
    }

    private void updateRotation() {
        rotationYaw = (float) (Math.atan2(motionX, motionZ) * 180 / Math.PI);
        float horizontal = MathHelper.sqrt_double(motionX * motionX + motionZ * motionZ);
        rotationPitch = (float) (Math.atan2(motionY, horizontal) * 180 / Math.PI);
        while (rotationPitch - prevRotationPitch < -180) {
            prevRotationPitch -= 360;
        }
        while (rotationPitch - prevRotationPitch >= 180) {
            prevRotationPitch += 360;
        }
        while (rotationYaw - prevRotationYaw < -180) {
            prevRotationYaw -= 360;
        }
        while (rotationYaw - prevRotationYaw >= 180) {
            prevRotationYaw += 360;
        }
        rotationPitch = prevRotationPitch + (rotationPitch - prevRotationPitch) * 0.2F;
        rotationYaw = prevRotationYaw + (rotationYaw - prevRotationYaw) * 0.2F;
    }

    private static Vec3 copy(Vec3 vector) {
        return Vec3.createVectorHelper(vector.xCoord, vector.yCoord, vector.zCoord);
    }
}
