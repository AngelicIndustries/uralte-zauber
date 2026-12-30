package industries.angelic.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.Comparator;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.api.spell.casting.SpellRayTrace;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import io.netty.buffer.ByteBuf;

/** Solid falling hammer; its grounded head periodically discharges into nearby enemies. */
public final class EntityLightningHammer extends EntityTimedArea {

    public static final ResourceLocation HEAVY_IMPACT_EFFECT = new ResourceLocation(
        "uraltezauber:lightning_hammer_impact");
    private static final int SPINNING_WATCHER = 20;
    private static final float SPIN_DEGREES_PER_TICK = 15;
    private int attackInterval = 40, maxTargets = 8;
    private boolean expiredEffect;
    private double clientTargetX, clientTargetY, clientTargetZ;
    private int clientMoveTicks;
    private float spinStartAngle;
    private int spinStartTick;

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SPINNING_WATCHER, Byte.valueOf((byte) 0));
    }

    /** Sweep from a clear position at the caster's feet instead of spawning inside nearby terrain. */
    public boolean positionForThrow(EntityLivingBase caster, Vec3 direction) {
        setPosition(caster.posX, caster.boundingBox.minY, caster.posZ);
        if (!worldObj.getCollidingBoundingBoxes(this, boundingBox)
            .isEmpty()) return false;
        moveEntity(
            direction.xCoord,
            caster.posY + caster.getEyeHeight() - height / 2 + direction.yCoord - posY,
            direction.zCoord);
        return true;
    }

    public void startThrow(Vec3 direction, float casterYaw, float casterPitch) {
        motionX = direction.xCoord * .75;
        motionY = direction.yCoord * .75;
        motionZ = direction.zCoord * .75;
        rotationYaw = prevRotationYaw = casterYaw - 90;
        spinStartAngle = 180 + casterPitch;
        spinStartTick = ticksExisted;
        setSpinning(true);
    }

    public float spinAngle(float partial) {
        return isSpinning() ? spinStartAngle + (ticksExisted - spinStartTick + partial) * SPIN_DEGREES_PER_TICK : 0;
    }

    private boolean isSpinning() {
        return dataWatcher.getWatchableObjectByte(SPINNING_WATCHER) != 0;
    }

    private void setSpinning(boolean spinning) {
        dataWatcher.updateObject(SPINNING_WATCHER, Byte.valueOf((byte) (spinning ? 1 : 0)));
    }

    @Override
    public boolean interactFirst(net.minecraft.entity.player.EntityPlayer player) {
        if (isDead || ticksExisted <= 10
            || remaining(0) <= 0
            || !getSpellOwnerId().equals(player.getUniqueID())
            || industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat
                .getItem(player, industries.angelic.uraltezauber.common.compat.hand.CastingHand.MAIN_HAND) != null
            || !industries.angelic.uraltezauber.api.artefact.ArtefactAccess
                .isActive(player, industries.angelic.uraltezauber.common.item.ModItems.RING_HAMMER))
            return super.interactFirst(player);
        if (!worldObj.isRemote) {
            var stack = new net.minecraft.item.ItemStack(
                industries.angelic.uraltezauber.common.item.ModItems.LIGHTNING_HAMMER);
            industries.angelic.uraltezauber.api.item.ConjuredItemData
                .initialize(stack, worldObj.getTotalWorldTime(), Math.max(1, (int) remaining(0)), 1);
            NBTTagCompound state = new NBTTagCompound();
            writeConstructToNBT(state);
            stack.getTagCompound()
                .setTag("hammer", state);
            industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat
                .setItem(player, industries.angelic.uraltezauber.common.compat.hand.CastingHand.MAIN_HAND, stack);
            player.inventory.markDirty();
            expiredEffect = true; // Pickup is not an explosion, and must not reset the expiry timer.
            setDead();
        }
        return true;
    }

    public EntityLightningHammer(World world) {
        super(world);
        resize();
        noClip = false;
    }

    public void setAttacks(int interval, int count) {
        if (interval <= 0 || count < 0 || count > 128) throw new IllegalArgumentException("Invalid hammer attacks");
        attackInterval = interval;
        maxTargets = count;
    }

    @Override
    protected void resize() {
        setSize(1, 1.9F);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public AxisAlignedBB getBoundingBox() {
        return boundingBox;
    }

    @Override
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int increments) {
        if (!worldObj.isRemote) {
            super.setPositionAndRotation2(x, y, z, yaw, pitch, increments);
            return;
        }
        clientTargetX = x;
        clientTargetY = y;
        clientTargetZ = z;
        clientMoveTicks = Math.max(1, increments);
        setRotation(yaw, pitch);
    }

    /** Finish the last tracking step when the server reports contact, before the bolt and ground arcs draw. */
    public void landOnClient(double x, double y, double z) {
        if (!worldObj.isRemote) return;
        clientMoveTicks = 0;
        setPosition(x, y, z);
        lastTickPosX = prevPosX = x;
        lastTickPosY = prevPosY = y;
        lastTickPosZ = prevPosZ = z;
    }

    void updateClientPosition() {
        // As with levitated blocks, replay server positions only. Independently falling between
        // quantized tracking packets can bury the client hammer and repeatedly restart its spin.
        if (clientMoveTicks > 0) {
            setPosition(
                posX + (clientTargetX - posX) / clientMoveTicks,
                posY + (clientTargetY - posY) / clientMoveTicks,
                posZ + (clientTargetZ - posZ) / clientMoveTicks);
            clientMoveTicks--;
        }
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            updateClientPosition();
            industries.angelic.uraltezauber.UralteZauber.proxy.spawnHammerParticles(this);
            return;
        }
        motionY -= 0.04;
        // Query the swept volume as well: a fast falling hammer must not tunnel through a short mob.
        AxisAlignedBB swept = boundingBox.addCoord(motionX, motionY, motionZ);
        boolean falling = !onGround;
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.98;
        motionY *= 0.98;
        motionZ *= 0.98;
        var owner = getOwnerIdentity();
        if (falling) for (Object value : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, swept)) {
            EntityLivingBase target = (EntityLivingBase) value;
            SpellDamage.attackIndirect(SpellIds.LIGHTNING_HAMMER, this, this, target, healing, SpellDamageType.SHOCK);
        }
        if (!onGround) return;
        setSpinning(false);
        motionX *= 0.7;
        motionZ *= 0.7;
        motionY = 0;
        var targets = new ArrayList<EntityLivingBase>();
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(
                posX - radius,
                posY + 1 - radius,
                posZ - radius,
                posX + radius,
                posY + 1 + radius,
                posZ + radius))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (target.isEntityAlive() && target.getDistanceSq(posX, posY + 1, posZ) <= radius * radius
                && SpellDamage.canAffect(owner, target)) targets.add(target);
        }
        targets.sort(Comparator.comparingDouble(this::getDistanceSqToEntity));
        for (int i = 0; i < Math.min(maxTargets, targets.size()); i++) {
            EntityLivingBase target = targets.get(i);
            if (target.ticksExisted % attackInterval != 0) continue;
            SpellDamage.attackIndirect(SpellIds.LIGHTNING_HAMMER, this, this, target, power, SpellDamageType.SHOCK);
            Vec3 start = Vec3.createVectorHelper(posX, posY + height - 0.1, posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height * 0.5, target.posZ);
            Vec3 delta = start.subtract(end);
            double distance = delta.lengthVector();
            if (distance > 0.001) UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.CHAIN_LIGHTNING,
                new SpellRayTrace(start, delta.normalize(), new MovingObjectPosition(target), distance),
                worldObj.provider.dimensionId);
            target.playSound("uraltezauber:entity.hammer.attack", 1, 1.5F + rand.nextFloat() * 0.4F);
        }
    }

    @Override
    protected void fall(float distance) {
        if (worldObj.isRemote) return;
        if (distance > 10) worldObj
            .addWeatherEffect(EntitySpellLightningBolt.create(worldObj, getOwnerIdentity(), posX, posY, posZ, 5));
        if (distance > 0.1) {
            playSound("uraltezauber:entity.hammer.land", 1, 0.6F);
            if (distance > 10) UralteZauberNetwork.sendSpellEntityEffect(HEAVY_IMPACT_EFFECT, this, posX, posY, posZ);
            else UralteZauberNetwork.sendSpellAreaEffect(SpellIds.LIGHTNING_HAMMER, worldObj, posX, posY, posZ, 2);
        }
    }

    @Override
    public void setDead() {
        if (worldObj != null && !worldObj.isRemote && !expiredEffect && ticksExisted > 1) {
            expiredEffect = true;
            playSound("uraltezauber:entity.hammer.explode", 1, 1);
            UralteZauberNetwork.sendSpellAreaEffect(SpellIds.LIGHTNING_HAMMER, worldObj, posX, posY, posZ, 1);
        }
        super.setDead();
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setInteger("interval", attackInterval);
        nbt.setInteger("maxTargets", maxTargets);
        nbt.setBoolean("spinning", isSpinning());
        nbt.setFloat("spinAngle", spinAngle(0));
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        setSpinning(nbt.getBoolean("spinning") && !onGround);
        restoreSpinAngle(nbt.getFloat("spinAngle"));
        setAttacks(Math.max(1, nbt.getInteger("interval")), Math.max(0, Math.min(128, nbt.getInteger("maxTargets"))));
    }

    @Override
    protected void writeConstructSpawnData(ByteBuf data) {
        super.writeConstructSpawnData(data);
        data.writeInt(attackInterval);
        data.writeInt(maxTargets);
        data.writeBoolean(isSpinning());
        data.writeFloat(spinAngle(0));
    }

    @Override
    protected void readConstructSpawnData(ByteBuf data) {
        super.readConstructSpawnData(data);
        setAttacks(Math.max(1, data.readInt()), Math.max(0, Math.min(128, data.readInt())));
        setSpinning(data.readBoolean());
        restoreSpinAngle(data.readFloat());
    }

    private void restoreSpinAngle(float angle) {
        spinStartAngle = Float.isFinite(angle) ? angle : 0;
        spinStartTick = ticksExisted;
    }
}
