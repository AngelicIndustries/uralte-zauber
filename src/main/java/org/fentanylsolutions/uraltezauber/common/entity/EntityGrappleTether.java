package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.protection.SpellMovement;
import org.fentanylsolutions.uraltezauber.common.protection.SpellProtections;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;

import io.netty.buffer.ByteBuf;

/** One locked vine connection, renewed by its authorized casting session. Never saved with the world. */
public final class EntityGrappleTether extends EntityTimedArea {

    public static final int MISS = 0, BLOCK = 1, ENTITY = 2;
    private int casterId = -1, targetId = -1, kind = MISS, blockX, blockY, blockZ;
    private UUID casterUuid, targetUuid;
    private double anchorX, anchorY, anchorZ, range = 20, extensionSpeed = 3.5, reelSpeed = 1;
    private long startedAt, lastRefresh;
    private boolean configured, attached;

    public EntityGrappleTether(World world) {
        super(world);
        setSize(0.1F, 0.1F);
        ignoreFrustumCheck = true;
    }

    private static final double PAYOUT_SPEED = .1;

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected void resize() {
        setSize(0.1F, 0.1F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(20, 3.5F);
        dataWatcher.addObject(21, 1F);
        dataWatcher.addObject(22, 20F);
    }

    public void configure(ContinuousSpellCastContext context, SpellRayTrace trace) {
        initialize(context.getOwner(), context.getX(), context.getY(), context.getZ(), 72000, 1, 0, 0);
        if (context.hasCaster()) {
            casterId = context.requireCaster()
                .getEntityId();
            casterUuid = context.requireCaster()
                .getUniqueID();
        }
        MovingObjectPosition hit = trace.getHit();
        Vec3 end = trace.getEnd();
        anchorX = end.xCoord;
        anchorY = end.yCoord;
        anchorZ = end.zCoord;
        if (hit != null && hit.entityHit != null && hit.entityHit.canBePushed() && mayMove(hit.entityHit)) {
            kind = ENTITY;
            targetId = hit.entityHit.getEntityId();
            targetUuid = hit.entityHit.getUniqueID();
        } else if (hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && worldObj.getBlock(hit.blockX, hit.blockY, hit.blockZ)
                .getMaterial()
                .blocksMovement()) {
                    kind = BLOCK;
                    blockX = hit.blockX;
                    blockY = hit.blockY;
                    blockZ = hit.blockZ;
                }
        startedAt = worldObj.getTotalWorldTime() - context.getCastingTick();
        configured = true;
        refresh(context);
    }

    public static boolean supported(double range, double extension, double reel) {
        return Double.isFinite(range) && range > 0
            && range <= 128
            && Double.isFinite(extension)
            && extension > 0
            && extension <= 32
            && Double.isFinite(reel)
            && reel > 0
            && reel <= 3.9;
    }

    public void refresh(ContinuousSpellCastContext context) {
        lastRefresh = worldObj.getTotalWorldTime();
        range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        extensionSpeed = context.getProfile()
            .scale(BuiltInSpellProperties.EXTENSION_SPEED, BuiltInSpellModifiers.POTENCY);
        reelSpeed = context.getProfile()
            .scale(BuiltInSpellProperties.REEL_SPEED, BuiltInSpellModifiers.POTENCY);
        dataWatcher.updateObject(20, (float) extensionSpeed);
        dataWatcher.updateObject(21, (float) reelSpeed);
        dataWatcher.updateObject(22, (float) range);
    }

    public int getTargetKind() {
        return kind;
    }

    public EntityLivingBase caster() {
        Entity entity = casterId < 0 ? null : worldObj.getEntityByID(casterId);
        return entity instanceof EntityLivingBase living && !living.isDead
            && living.getUniqueID()
                .equals(casterUuid) ? living : null;
    }

    public Entity target() {
        Entity entity = targetId < 0 ? null : worldObj.getEntityByID(targetId);
        return entity != null && !entity.isDead
            && entity.getUniqueID()
                .equals(targetUuid) ? entity : null;
    }

    public Vec3 origin(float partial) {
        EntityLivingBase caster = caster();
        if (caster == null) return Vec3.createVectorHelper(posX, posY, posZ);
        return Vec3.createVectorHelper(
            caster.prevPosX + (caster.posX - caster.prevPosX) * partial,
            caster.boundingBox.minY + caster.getEyeHeight(),
            caster.prevPosZ + (caster.posZ - caster.prevPosZ) * partial);
    }

    public Vec3 endpoint(float partial) {
        Entity target = target();
        if (target == null) return Vec3.createVectorHelper(anchorX, anchorY, anchorZ);
        return Vec3.createVectorHelper(
            target.prevPosX + (target.posX - target.prevPosX) * partial,
            target.boundingBox.minY + target.height / 2,
            target.prevPosZ + (target.posZ - target.prevPosZ) * partial);
    }

    public double extendedLength(float partial) {
        double age = Math.max(0, worldObj.getTotalWorldTime() - startedAt + 1 + partial);
        return Math.min(origin(partial).distanceTo(endpoint(partial)), age * dataWatcher.getWatchableObjectFloat(20));
    }

    public long getVineSeed() {
        return startedAt * 31 + getEntityId();
    }

    public boolean isAttached() {
        double length = Math.max(0, worldObj.getTotalWorldTime() - startedAt + 1)
            * dataWatcher.getWatchableObjectFloat(20);
        return kind != MISS && length + 1e-6 >= origin(1).distanceTo(endpoint(1));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            if (configured) UralteZauber.proxy.updateGrappleTether(this);
            return;
        }
        if (!configured || worldObj.getTotalWorldTime() - lastRefresh > 2 || casterId >= 0 && caster() == null) {
            end();
            return;
        }
        if (!supported(range, extensionSpeed, reelSpeed)) {
            end();
            return;
        }
        Vec3 origin = origin(1), end = endpoint(1);
        double distance = origin.distanceTo(end);
        if (distance > range * 1.5 || kind == ENTITY && (target() == null || !mayMove(target()))
            || kind == BLOCK
                && (!worldObj.blockExists(blockX, blockY, blockZ) || !worldObj.getBlock(blockX, blockY, blockZ)
                    .getMaterial()
                    .blocksMovement())) {
            end();
            return;
        }
        setPosition(origin.xCoord, origin.yCoord, origin.zCoord);
        if (!isAttached()) {
            if (kind == MISS && extendedLength(0) + 1e-6 >= distance) end();
            return;
        }
        if (!attached) {
            attached = true;
            playSound("uraltezauber:spell.grapple.pull", 1, 1);
            worldObj.playSoundEffect(end.xCoord, end.yCoord, end.zCoord, "uraltezauber:spell.grapple.attach", 1, 1);
        }
        if (kind == BLOCK && caster() != null) pullCaster(caster(), origin, end, reelSpeed, range);
        if (kind == ENTITY && distance > 3) {
            Entity target = target();
            pull(target, end, origin, reelSpeed);
            if (target instanceof EntityPlayerMP player)
                player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(target));
        }
    }

    public void predictBlockPull(EntityLivingBase localPlayer) {
        if (worldObj.isRemote && kind == BLOCK && caster() == localPlayer && isAttached()) pullCaster(
            localPlayer,
            origin(1),
            endpoint(1),
            dataWatcher.getWatchableObjectFloat(21),
            dataWatcher.getWatchableObjectFloat(22));
    }

    /**
     * Reels the caster towards a grappled block. With an Enchanted Twine, sneaking pays out the line instead: the
     * caster
     * still swings towards the anchor, but sinks slowly until the line is taut at its length.
     */
    static void pullCaster(EntityLivingBase caster, Vec3 from, Vec3 to, double speed, double length) {
        if (!(caster instanceof EntityPlayer player && player.isSneaking()
            && ArtefactAccess.isActive(player, ModItems.CHARM_ABSEILING))) {
            pull(caster, from, to, speed);
            return;
        }
        double dx = to.xCoord - from.xCoord, dy = to.yCoord - from.yCoord, dz = to.zCoord - from.zCoord,
            distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double multiplier = distance < 1e-6 ? 0 : speed / distance;
        double sink = distance < length - 1 ? -PAYOUT_SPEED : distance - length + 1;
        caster.motionX += (dx * multiplier - caster.motionX) * 0.3;
        caster.motionY += (sink - caster.motionY) * 0.3;
        caster.motionZ += (dz * multiplier - caster.motionZ) * 0.3;
        caster.fallDistance = 0;
        if (!(caster instanceof EntityPlayerMP)) caster.velocityChanged = true;
    }

    public static void pull(Entity entity, Vec3 from, Vec3 to, double speed) {
        double dx = to.xCoord - from.xCoord, dy = to.yCoord - from.yCoord, dz = to.zCoord - from.zCoord,
            length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double multiplier = length < 1e-6 ? 0 : speed / length;
        entity.motionX += (dx * multiplier - entity.motionX) * 0.3;
        entity.motionY += (dy * multiplier - entity.motionY) * 0.3;
        entity.motionZ += (dz * multiplier - entity.motionZ) * 0.3;
        if (entity.motionY > 0) entity.fallDistance = 0;
        // Block-grappling the local caster is predicted, not corrected with a velocity packet every tick.
        if (!(entity instanceof EntityPlayerMP)) entity.velocityChanged = true;
    }

    private boolean mayMove(Entity entity) {
        return entity instanceof EntityLivingBase living ? SpellMovement.canMove(getOwnerIdentity(), living)
            : SpellProtections.canMove(getOwnerIdentity(), entity);
    }

    public void end() {
        if (isDead) return;
        if (configured && !worldObj.isRemote) playSound("uraltezauber:spell.grapple.release", 1, 1);
        setDead();
    }

    @Override
    public void setDead() {
        if (!isDead && configured && worldObj != null && worldObj.isRemote)
            UralteZauber.proxy.releaseGrappleTether(this);
        super.setDead();
    }

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound tag) {
        super.readConstructFromNBT(tag);
        setDead();
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf buffer) {
        super.writeConstructSpawnData(buffer);
        buffer.writeInt(casterId);
        uuid(buffer, casterUuid);
        buffer.writeInt(targetId);
        uuid(buffer, targetUuid);
        buffer.writeInt(kind);
        buffer.writeDouble(anchorX);
        buffer.writeDouble(anchorY);
        buffer.writeDouble(anchorZ);
        buffer.writeLong(startedAt);
        buffer.writeDouble(extensionSpeed);
        buffer.writeDouble(reelSpeed);
        buffer.writeDouble(range);
    }

    @Override
    protected void readConstructSpawnData(ByteBuf buffer) {
        super.readConstructSpawnData(buffer);
        casterId = buffer.readInt();
        casterUuid = uuid(buffer);
        targetId = buffer.readInt();
        targetUuid = uuid(buffer);
        kind = buffer.readInt();
        anchorX = buffer.readDouble();
        anchorY = buffer.readDouble();
        anchorZ = buffer.readDouble();
        startedAt = buffer.readLong();
        extensionSpeed = buffer.readDouble();
        reelSpeed = buffer.readDouble();
        range = buffer.readDouble();
        configured = supported(range, extensionSpeed, reelSpeed) && kind >= MISS
            && kind <= ENTITY
            && Double.isFinite(anchorX)
            && Double.isFinite(anchorY)
            && Double.isFinite(anchorZ);
        dataWatcher.updateObject(20, (float) extensionSpeed);
        dataWatcher.updateObject(21, (float) reelSpeed);
        dataWatcher.updateObject(22, (float) range);
        if (!configured) setDead();
    }

    private static void uuid(ByteBuf buffer, UUID id) {
        buffer.writeLong(id == null ? 0 : id.getMostSignificantBits());
        buffer.writeLong(id == null ? 0 : id.getLeastSignificantBits());
    }

    private static UUID uuid(ByteBuf buffer) {
        return new UUID(buffer.readLong(), buffer.readLong());
    }
}
