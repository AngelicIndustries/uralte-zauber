package industries.angelic.uraltezauber.common.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S12PacketEntityVelocity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.damage.SpellDamageType;
import industries.angelic.uraltezauber.common.block.BlockConfigMatcher;
import industries.angelic.uraltezauber.common.damage.SpellDamage;
import industries.angelic.uraltezauber.common.protection.SpellBlockBreaking;
import industries.angelic.uraltezauber.common.protection.SpellBlockDamage;
import industries.angelic.uraltezauber.common.protection.SpellMovement;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** Stationary singularity. Base spell affects living targets, not blocks (the latter needs a deferred artefact). */
public final class EntityBlackHole extends EntityTimedArea {

    // Void Opal
    private static final int BLOCK_SAMPLES_PER_TICK = 48;
    private static final int BLOCKS_TORN_PER_TICK = 3;
    private static final int MAX_LOOSE_BLOCKS = 48;
    private static final double DEVOUR_DISTANCE = 1.5;
    private static final double BLOCK_PULL_SPEED = .6;

    private boolean devoursBlocks;

    public EntityBlackHole(World world) {
        super(world);
        resize();
    }

    public static final double CRUSH_RADIUS = 2;

    public static double pullRadius(double radius) {
        return radius * 2;
    }

    @Override
    protected void resize() {
        setSize((float) (radius * 2), (float) radius);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (isDead) return;
        if (worldObj.isRemote) {
            if (remaining(0) > 40) for (int i = 0; i < 5; i++) worldObj.spawnParticle(
                "portal",
                posX,
                posY,
                posZ,
                (rand.nextDouble() - 0.5) * 4,
                (rand.nextDouble() - 0.5) * 4 - 1,
                (rand.nextDouble() - 0.5) * 4);
            return;
        }
        if (remaining(0) == 75) playSound("uraltezauber:entity.black_hole.vanish", 1.5F, 1);
        else if (ticksExisted % 80 == 1 && remaining(0) > 80)
            playSound("uraltezauber:entity.black_hole.ambient", 1.5F, 1);
        double r = pullRadius(radius);
        var owner = getOwnerIdentity();
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityLivingBase.class,
            AxisAlignedBB.getBoundingBox(posX - r, posY - r, posZ - r, posX + r, posY + r, posZ + r))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (!target.isEntityAlive() || target.getDistanceSq(posX, posY, posZ) > r * r
                || !SpellDamage.canAffect(owner, target)) continue;
            if (SpellMovement.canMove(owner, target)) {
                target.motionX = pull(target.motionX, posX - target.posX);
                target.motionY = pull(target.motionY + 0.08, posY - target.posY);
                target.motionZ = pull(target.motionZ, posZ - target.posZ);
                target.fallDistance = 0;
                target.velocityChanged = true;
                if (target instanceof EntityPlayerMP player)
                    player.playerNetServerHandler.sendPacket(new S12PacketEntityVelocity(player));
            }
            if (target.getDistanceSq(posX, posY, posZ) <= CRUSH_RADIUS * CRUSH_RADIUS) SpellDamage
                .attackIndirectWithoutKnockback(SpellIds.BLACK_HOLE, this, owner, target, power, SpellDamageType.MAGIC);
        }
        if (devoursBlocks) devour(r);
    }

    /** A Void Opal's black hole tears blocks loose and swallows them. */
    public void devourBlocks() {
        devoursBlocks = true;
    }

    /**
     * Pulls in loose blocks, swallowing those that reach the core, then tears a few more loose: the nearest of a sample
     * spread evenly through the whole reach, so blocks near the core go first but nothing in reach is left for long.
     */
    private void devour(double r) {
        var owner = getOwnerIdentity();
        int loose = 0;
        for (Object value : worldObj.getEntitiesWithinAABB(
            EntityFallingBlock.class,
            AxisAlignedBB.getBoundingBox(posX - r, posY - r, posZ - r, posX + r, posY + r, posZ + r))) {
            EntityFallingBlock block = (EntityFallingBlock) value;
            double dx = posX - block.posX, dy = posY - block.posY, dz = posZ - block.posZ;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance <= DEVOUR_DISTANCE) {
                block.setDead();
                continue;
            }
            loose++;
            block.motionX += (dx / distance * BLOCK_PULL_SPEED - block.motionX) * .3;
            // Falling blocks lose 0.04 a tick to gravity
            block.motionY += (dy / distance * BLOCK_PULL_SPEED + .04 - block.motionY) * .3;
            block.motionZ += (dz / distance * BLOCK_PULL_SPEED - block.motionZ) * .3;
            block.velocityChanged = true;
        }
        if (remaining(0) <= 80 || loose >= MAX_LOOSE_BLOCKS || !SpellBlockDamage.isAllowed(owner, worldObj)) return;
        java.util.List<int[]> candidates = new java.util.ArrayList<>();
        for (int sample = 0; sample < BLOCK_SAMPLES_PER_TICK; sample++) {
            double dx = (rand.nextDouble() * 2 - 1) * r, dy = (rand.nextDouble() * 2 - 1) * r,
                dz = (rand.nextDouble() * 2 - 1) * r;
            double distanceSq = dx * dx + dy * dy + dz * dz;
            if (distanceSq > r * r) continue;
            int x = MathHelper.floor_double(posX + dx), y = MathHelper.floor_double(posY + dy),
                z = MathHelper.floor_double(posZ + dz);
            if (y < 0 || y >= worldObj.getHeight() || !worldObj.blockExists(x, y, z)) continue;
            Block block = worldObj.getBlock(x, y, z);
            if (block.isAir(worldObj, x, y, z) || block.getMaterial()
                .isLiquid() || spared(x, y, z) || besideSpared(x, y, z)) continue;
            candidates.add(new int[] { x, y, z, (int) (distanceSq * 16) });
        }
        candidates.sort(java.util.Comparator.comparingInt(candidate -> candidate[3]));
        int torn = 0;
        for (int[] candidate : candidates) {
            if (torn >= BLOCKS_TORN_PER_TICK || loose >= MAX_LOOSE_BLOCKS) return;
            if (tearLoose(owner, candidate[0], candidate[1], candidate[2])) {
                torn++;
                loose++;
            }
        }
    }

    private boolean spared(int x, int y, int z) {
        return BlockConfigMatcher.matches(
            worldObj.getBlock(x, y, z),
            worldObj.getBlockMetadata(x, y, z),
            GameplayConfig.voidOpalBlockBlacklist);
    }

    /** A spared block keeps what it stands on or hangs from, so it doesn't break off. */
    private boolean besideSpared(int x, int y, int z) {
        return spared(x, y + 1, z) || spared(x, y - 1, z)
            || spared(x + 1, y, z)
            || spared(x - 1, y, z)
            || spared(x, y, z + 1)
            || spared(x, y, z - 1);
    }

    /**
     * Removes a block without anything dropping, including whatever its removal breaks off, such as a torch on it.
     */
    private boolean removeWithoutDrops(int x, int y, int z) {
        boolean restoring = worldObj.restoringBlockSnapshots;
        worldObj.restoringBlockSnapshots = true;
        try {
            return worldObj.setBlockToAir(x, y, z);
        } finally {
            worldObj.restoringBlockSnapshots = restoring;
        }
    }

    /**
     * Lifts one block out as a falling block, if spell protections and the owner's permissions let it go. A block that
     * isn't drawn as a plain cube, such as a torch or flower, would look wrong flying, so it vanishes on the spot.
     */
    private boolean tearLoose(industries.angelic.uraltezauber.api.ownership.OwnerIdentity owner, int x, int y, int z) {
        Block block = worldObj.getBlock(x, y, z);
        int meta = worldObj.getBlockMetadata(x, y, z);
        if (block.hasTileEntity(meta) || worldObj.getTileEntity(x, y, z) != null
            || !SpellBlockBreaking.canBreak(owner, worldObj, x, y, z)
            || worldObj.getBlock(x, y, z) != block
            || worldObj.getBlockMetadata(x, y, z) != meta) return false;
        if (block.getRenderType() != 0) {
            worldObj.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(block) + (meta << 12));
            return removeWithoutDrops(x, y, z);
        }
        EntityFallingBlock falling = new EntityFallingBlock(worldObj, x + .5, y + .5, z + .5, block, meta);
        // The block is gone below it, so vanilla's first-tick check mustn't remove it
        falling.field_145812_b = 1;
        // Launched towards the core at once: one that settles back onto the ground puts itself back
        double dx = posX - falling.posX, dy = posY - falling.posY, dz = posZ - falling.posZ;
        double distance = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy + dz * dz));
        falling.motionX = dx / distance * BLOCK_PULL_SPEED;
        falling.motionY = dy / distance * BLOCK_PULL_SPEED + .04;
        falling.motionZ = dz / distance * BLOCK_PULL_SPEED;
        if (!worldObj.spawnEntityInWorld(falling)) return false;
        if (removeWithoutDrops(x, y, z)) return true;
        falling.setDead();
        return false;
    }

    @Override
    protected void writeConstructToNBT(NBTTagCompound nbt) {
        super.writeConstructToNBT(nbt);
        nbt.setBoolean("devoursBlocks", devoursBlocks);
    }

    @Override
    protected void readConstructFromNBT(NBTTagCompound nbt) {
        super.readConstructFromNBT(nbt);
        devoursBlocks = nbt.getBoolean("devoursBlocks");
    }

    static double pull(double velocity, double delta) {
        return delta > 0 && velocity < 1 ? velocity + 0.075 : delta < 0 && velocity > -1 ? velocity - 0.075 : velocity;
    }
}
