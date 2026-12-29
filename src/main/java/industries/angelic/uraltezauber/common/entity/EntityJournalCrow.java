/* Adapted from MobRewind's EntityCrow and Alex's Mobs. SPDX-License-Identifier: LGPL-3.0-only */
package industries.angelic.uraltezauber.common.entity;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.RenderJournalCrow;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.config.GameplayConfig;

/** A short-lived wild visitor. The player remembers the trade or a frightened departure. */
public final class EntityJournalCrow extends EntityCreature {

    private static final int FLY = 16, INTEREST = 17;
    private static final byte REFUSE = 55, PUFF = 56;
    private static final int SHAKE_DURATION = 16;
    private int shakeTicks;
    private EntityPlayer visitor;
    private EntityItem offering;
    private double perchX, perchY, perchZ;
    private int departing, lostInterest, hopDelay, flightTicks;
    private float departureYaw;
    private float previousFlight, flight, previousInterest, interest;

    public EntityJournalCrow(World world) {
        super(world);
        setSize(.45F, .45F);
        stepHeight = .6F;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(FLY, (byte) 1);
        dataWatcher.addObject(INTEREST, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(8);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.2);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    private static boolean flower(ItemStack stack) {
        return stack != null && stack.stackSize > 0
            && stack.getItem() == Item.getItemFromBlock(ModBlocks.CRYSTAL_FLOWER);
    }

    public static boolean holdsOffering(EntityPlayer player) {
        ItemStack main = PlayerHandCompat.getItem(player, CastingHand.MAIN_HAND);
        ItemStack off = PlayerHandCompat.getItem(player, CastingHand.OFF_HAND);
        return crystal(main) || flower(main) || crystal(off) || flower(off);
    }

    /** Once the bird is here, switching slots or crafting the flower need not scare it off. */
    private static boolean carriesOffering(EntityPlayer player) {
        if (holdsOffering(player)) return true;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (crystal(stack) || flower(stack)) return true;
        }
        return false;
    }

    public static EntityJournalCrow visit(EntityPlayer player) {
        World world = player.worldObj;
        if (world.isRemote || !player.isEntityAlive()
            || !holdsOffering(player)
            || PlayerSpellData.getOrCreate(player)
                .receivedJournal()
            || !visits(world.provider.dimensionId)
            || !openAbove(
                world,
                MathHelper.floor_double(player.posX),
                MathHelper.floor_double(player.boundingBox.minY + 1),
                MathHelper.floor_double(player.posZ)))
            return null;
        EntityJournalCrow bird = new EntityJournalCrow(world);
        bird.visitor = player;
        if (!bird.findPerch()) return null;
        // Approach from beyond the landing spot, gliding into the player's field of view.
        double x = bird.perchX + (bird.perchX - player.posX) * 1.4;
        double z = bird.perchZ + (bird.perchZ - player.posZ) * 1.4;
        double y = bird.perchY + 3.5;
        if (!world.blockExists(MathHelper.floor_double(x), (int) y, MathHelper.floor_double(z))
            || !bird.canGlideFrom(x, y, z)) {
            x = bird.perchX;
            z = bird.perchZ;
        }
        bird.setLocationAndAngles(x, y, z, player.rotationYaw + 180, 0);
        bird.setCurrentItemOrArmor(0, new ItemStack(ModItems.ARCANE_JOURNAL));
        if (!world.spawnEntityInWorld(bird)) return null;
        world.setEntityState(bird, PUFF);
        bird.playLivingSound();
        return bird;
    }

    /** Two lines, since the ray trace can miss a wall when a line runs exactly through a block's edge. */
    private boolean canGlideFrom(double x, double y, double z) {
        for (double height = .2; height < .5; height += .2) if (worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(x, y, z), Vec3.createVectorHelper(perchX, perchY + height, perchZ))
            != null) return false;
        return true;
    }

    private static boolean visits(int dimension) {
        for (int blocked : GameplayConfig.crowDimensionBlacklist) if (blocked == dimension) return false;
        return true;
    }

    private static boolean hasSky(World world) {
        return world.provider.isSurfaceWorld() && !world.provider.hasNoSky;
    }

    /** Where there is no sky to come from, as under the Nether's roof, some open air is enough. */
    private static boolean openAbove(World world, int x, int y, int z) {
        if (hasSky(world)) return world.canBlockSeeTheSky(x, y, z);
        for (int i = 0; i < 4; i++) if (world.getBlock(x, y + i, z)
            .getMaterial()
            .blocksMovement()) return false;
        return true;
    }

    private int landingHeight(int x, int z) {
        if (hasSky(worldObj)) return worldObj.getTopSolidOrLiquidBlock(x, z);
        int feet = MathHelper.floor_double(visitor.boundingBox.minY + .01);
        for (int y = feet + 1; y >= feet - 1; y--)
            if (World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z) && worldObj.isAirBlock(x, y, z)) return y;
        return -1;
    }

    private boolean findPerch() {
        // Look just to one side of the player's gaze, then try wider angles on uneven ground.
        for (int i = 0; i < 10; i++) {
            double yaw = Math.toRadians(visitor.rotationYaw + (i % 2 == 0 ? 1 : -1) * (16 + i / 2 * 29));
            int x = MathHelper.floor_double(visitor.posX - Math.sin(yaw) * 3.5);
            int z = MathHelper.floor_double(visitor.posZ + Math.cos(yaw) * 3.5);
            if (!worldObj.blockExists(x, 64, z)) continue;
            int y = landingHeight(x, z);
            if (Math.abs(y - visitor.boundingBox.minY) > 1.5
                || !World.doesBlockHaveSolidTopSurface(worldObj, x, y - 1, z)
                || !openAbove(worldObj, x, y + 1, z)
                || !worldObj.isAirBlock(x, y, z)) continue;
            perchX = x + .5;
            perchY = y;
            perchZ = z + .5;
            return true;
        }
        return false;
    }

    private static boolean crystal(ItemStack stack) {
        return stack != null && stack.stackSize > 0 && stack.getItem() == ModItems.MAGIC_CRYSTAL;
    }

    /** Only the visitor's own tosses reach this bird, including drops from the inventory screen. */
    public void offer(EntityItem drop) {
        if (departing == 0 && crystal(drop.getEntityItem()) && getDistanceSqToEntity(drop) <= 64) {
            offering = drop;
            hopDelay = 0;
        }
    }

    private boolean canReachOffering() {
        return !offering.isDead && offering.worldObj == worldObj
            && worldObj.getEntityByID(offering.getEntityId()) == offering
            && crystal(offering.getEntityItem())
            && getDistanceSqToEntity(offering) <= 64
            && canEntityBeSeen(offering);
    }

    public boolean isFlying() {
        return dataWatcher.getWatchableObjectByte(FLY) != 0;
    }

    public float flight(float partial) {
        return previousFlight + (flight - previousFlight) * partial;
    }

    public float interest(float partial) {
        return previousInterest + (interest - previousInterest) * partial;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte status) {
        if (status == REFUSE) shakeTicks = SHAKE_DURATION;
        else if (status == PUFF) RenderJournalCrow.puff(this);
        else super.handleHealthUpdate(status);
    }

    /** Two side-to-side shakes, easing into and out of the usual attentive pose. */
    public float refusalYaw(float partial) {
        if (shakeTicks == 0 || crystal(getHeldItem())) return 0;
        float t = (SHAKE_DURATION - shakeTicks + partial) / SHAKE_DURATION;
        float envelope = Math.min(1, Math.min(t, 1 - t) * 6);
        return .58F * envelope * MathHelper.sin((float) (4 * Math.PI * t));
    }

    @Override
    public void onLivingUpdate() {
        if (shakeTicks > 0) shakeTicks--;
        super.onLivingUpdate();
        previousFlight = flight;
        previousInterest = interest;
        flight = approach(flight, isFlying() ? 1 : 0);
        interest = approach(interest, dataWatcher.getWatchableObjectByte(INTEREST) / 2F);
    }

    private static float approach(float value, float target) {
        return value + MathHelper.clamp_float(target - value, -.16F, .16F);
    }

    public void vanish() {
        // Send while the crow is still tracked. A chunk unload is not a departure.
        worldObj.setEntityState(this, PUFF);
        setDead();
    }

    @Override
    protected void updateEntityActionState() {
        if (visitor == null || visitor.worldObj != worldObj
            || !visitor.isEntityAlive()
            || getDistanceSqToEntity(visitor) > 32 * 32) {
            vanish();
            return;
        }
        if (departing > 0) {
            if (--departing == 0) {
                vanish();
                return;
            }
            // Hold the crystal in view for a beat, then bank away.
            if (departing > 55) return;
            dataWatcher.updateObject(FLY, (byte) 1);
            rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(departureYaw - rotationYaw), -23, 23);
            motionX = -Math.sin(Math.toRadians(rotationYaw)) * .32;
            motionZ = Math.cos(Math.toRadians(rotationYaw)) * .32;
            motionY = .21 + Math.sin(ticksExisted * .18) * .04;
            return;
        }
        if (offering != null && !canReachOffering()) offering = null;
        if (offering != null && offering.onGround && onGround && getDistanceSqToEntity(offering) < .81) {
            if (trade(offering.getEntityItem(), offering)) return;
        }
        if (ticksExisted % 10 == 0) {
            lostInterest = offering != null || carriesOffering(visitor) ? 0 : lostInterest + 10;
            if (lostInterest >= 60 || ticksExisted > 20 * 90) {
                leave();
                return;
            }
        }
        ItemStack held = visitor.getHeldItem();
        ItemStack off = PlayerHandCompat.getItem(visitor, CastingHand.OFF_HAND);
        boolean eager = offering != null || crystal(held) || crystal(off);
        dataWatcher.updateObject(INTEREST, (byte) (eager ? 2 : flower(held) || flower(off) ? 1 : 0));

        double dx = (offering == null ? visitor.posX : offering.posX) - posX;
        double dz = (offering == null ? visitor.posZ : offering.posZ) - posZ;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (offering == null && ticksExisted % 10 == 0
            && !isFlying()
            && getDistanceSqToEntity(visitor) > 36
            && findPerch()) {
            dataWatcher.updateObject(FLY, (byte) 1);
        }
        if (isFlying()) {
            if (++flightTicks > 120) {
                leave();
                return;
            }
            double x = perchX - posX, z = perchZ - posZ;
            double range = Math.sqrt(x * x + z * z);
            if (range > .6) face(x, z);
            else face(dx, dz);
            double speed = Math.min(.22, .15 * range);
            motionX = range > .01 ? x / range * speed : 0;
            motionZ = range > .01 ? z / range * speed : 0;
            double targetY = perchY + Math.min(2.4, range * .65);
            motionY = MathHelper.clamp_double((targetY - posY) * .2, -.14, .22);
            if (isCollidedHorizontally) motionY = .26;
            if (range < .3 && Math.abs(posY - perchY) < .1) {
                dataWatcher.updateObject(FLY, (byte) 0);
                flightTicks = 0;
                hopDelay = 8;
            }
            return;
        }
        face(dx, dz);
        if (isInWater() || isCollidedHorizontally && distance > 2) {
            if (findPerch()) dataWatcher.updateObject(FLY, (byte) 1);
            else leave();
        } else if (onGround && --hopDelay <= 0 && distance > (offering != null ? .45 : eager ? 2 : 4.2)) {
            hopDelay = eager ? 11 : 24;
            motionY = .23;
            double speed = Math.min(.17, (offering == null ? distance - 1.8 : distance) / 6.4);
            motionX = dx / distance * speed;
            motionZ = dz / distance * speed;
        }
    }

    private void face(double dx, double dz) {
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(yaw - rotationYaw), -24, 24);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (worldObj.isRemote) return true;
        if (departing > 0 || !isEntityAlive()
            || !player.isEntityAlive()
            || getDistanceSqToEntity(player) > 25
            || !player.canEntityBeSeen(this)) return false;
        ItemStack held = player.getHeldItem();
        if (!crystal(held)) {
            if (shakeTicks == 0) {
                shakeTicks = SHAKE_DURATION;
                worldObj.setEntityState(this, REFUSE);
                livingSoundTime = -getTalkInterval();
                playLivingSound();
            }
            return true;
        }
        return player == visitor && trade(held, null);
    }

    private boolean trade(ItemStack held, EntityItem drop) {
        EntityPlayer player = visitor;
        PlayerSpellData data = PlayerSpellData.getOrCreate(player);
        if (data.receivedJournal()) return false;
        EntityItem journal = new EntityItem(worldObj, posX, posY + .25, posZ, new ItemStack(ModItems.ARCANE_JOURNAL));
        journal.motionX = (player.posX - posX) * .09;
        journal.motionZ = (player.posZ - posZ) * .09;
        journal.delayBeforeCanPickup = 6;
        journal.func_145797_a(player.getCommandSenderName());
        if (!worldObj.spawnEntityInWorld(journal)) return false;
        data.markJournalReceived();
        ItemStack gift = held.copy();
        gift.stackSize = 1;
        if (drop != null) {
            if (--held.stackSize == 0) drop.setDead();
            else drop.setEntityItemStack(held);
        } else if (!player.capabilities.isCreativeMode) {
            player.inventory.decrStackSize(player.inventory.currentItem, 1);
            player.inventory.markDirty();
        }
        setCurrentItemOrArmor(0, gift);
        leave();
        return true;
    }

    private void leave() {
        if (departing != 0) return;
        offering = null;
        departing = crystal(getHeldItem()) ? 63 : 55;
        departureYaw = rotationYaw + 165;
        motionX = motionZ = 0;
        dataWatcher.updateObject(INTEREST, (byte) 0);
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hit = super.attackEntityFrom(source, amount);
        if (hit && !worldObj.isRemote) {
            if (visitor != null && source.getEntity() == visitor && !crystal(getHeldItem())) {
                PlayerSpellData.getOrCreate(visitor)
                    .scareCrow();
            }
            leave();
        }
        return hit;
    }

    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (worldObj.isRemote) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (!isFlying()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveEntity(motionX, motionY, motionZ);
        fallDistance = 0;
    }

    @Override
    protected float func_110146_f(float yaw, float limb) {
        renderYawOffset = rotationYaw;
        return limb;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean allowLeashing() {
        return false;
    }

    @Override
    protected void dropEquipment(boolean hit, int looting) {}

    @Override
    public boolean writeToNBTOptional(NBTTagCompound tag) {
        return false;
    }

    @Override
    public int getTalkInterval() {
        return 60;
    }

    @Override
    protected String getLivingSound() {
        return "uraltezauber:crow_idle";
    }

    @Override
    protected String getHurtSound() {
        return "uraltezauber:crow_hurt";
    }

    @Override
    protected String getDeathSound() {
        return getHurtSound();
    }
}
