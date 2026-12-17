package industries.angelic.uraltezauber.compat.roguelike;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.Vec3;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.entity.EntityEvilWizard;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.tile.TileEntityLectern;

public final class WizardTrial {

    // Only live encounters participate in collision and protection. No barrier blocks to leave behind.
    static final List<WizardTrial> active = new CopyOnWriteArrayList<>();
    final TileEntity desk;
    static final int CIRCLE_DELAY = 40;
    private static final int SPAWN_DELAY = CIRCLE_DELAY + 10;
    private static final int SEAL_DELAY = 10;
    static final int RELEASE_TICKS = 18;

    private UUID id;
    final long started;
    double spawnX, spawnZ;
    long sealedAt;
    long releasedAt = -1;
    final String affinity;
    final List<AxisAlignedBB> seals = new ArrayList<>();
    final List<AxisAlignedBB> shell = new ArrayList<>();
    private final List<AxisAlignedBB> barriers = new ArrayList<>();
    private static final double RADIUS = 6, FLOOR = -.5, ROOF = 6.5, HALF_DEPTH = .125;
    final int x, y, z;
    private final AxisAlignedBB bounds;
    private double blinkMana;
    private EntityEvilWizard wizard;
    private static final int ABSENCE_TICKS = 100;
    private EntityPlayer lastPlayer;
    private long deathTick = -10;
    private int missing;
    int hitX, hitY, hitZ;
    long struck = -100;

    private WizardTrial(TileEntity tile, NBTTagCompound state) {
        desk = tile;
        x = tile.xCoord;
        y = tile.yCoord;
        z = tile.zCoord;
        started = state.hasKey("started") ? state.getLong("started") : -100;
        if (state.hasKey("most")) id = new UUID(state.getLong("most"), state.getLong("least"));
        readEffects(state);
        affinity = state.getString("affinity");
        // The masonry is one block behind the shelves. Put each plane halfway through its block
        // so intact walls, floor and roof hide it from both sides, even in an open cave.
        double cx = x + .5, cz = z + .5;
        bounds = AxisAlignedBB.getBoundingBox(cx - RADIUS, y + FLOOR, cz - RADIUS, cx + RADIUS, y + ROOF, cz + RADIUS)
            .expand(HALF_DEPTH, HALF_DEPTH, HALF_DEPTH);
        for (double h : new double[] { FLOOR, ROOF }) {
            shell.add(
                AxisAlignedBB.getBoundingBox(
                    cx - RADIUS,
                    y + h - HALF_DEPTH,
                    cz - RADIUS,
                    cx + RADIUS,
                    y + h + HALF_DEPTH,
                    cz + RADIUS));
        }
        int doors = state.getInteger("doors");
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (dir.offsetY != 0) continue;
            if ((doors & 1 << dir.ordinal()) == 0) {
                shell.add(panel(dir, -RADIUS, RADIUS, FLOOR, ROOF));
                continue;
            }
            // Jambs, sill and lintel meet the rune seal without covering any of its opening.
            shell.add(panel(dir, -RADIUS, -1.5, FLOOR, ROOF));
            shell.add(panel(dir, 1.5, RADIUS, FLOOR, ROOF));
            shell.add(panel(dir, -1.5, 1.5, FLOOR, 0));
            shell.add(panel(dir, -1.5, 1.5, 3, ROOF));
            seals.add(panel(dir, -1.5, 1.5, 0, 3));
        }
        barriers.addAll(shell);
        barriers.addAll(seals);
    }

    private AxisAlignedBB panel(ForgeDirection side, double left, double right, double bottom, double top) {
        double cx = x + .5 + RADIUS * side.offsetX, cz = z + .5 + RADIUS * side.offsetZ;
        if (side.offsetX != 0) return AxisAlignedBB
            .getBoundingBox(cx - HALF_DEPTH, y + bottom, cz + left, cx + HALF_DEPTH, y + top, cz + right);
        return AxisAlignedBB
            .getBoundingBox(cx + left, y + bottom, cz - HALF_DEPTH, cx + right, y + top, cz + HALF_DEPTH);
    }

    private void readEffects(NBTTagCompound state) {
        // A saved trial may still be waiting for its mage's chunk. Never grant a free crossing.
        blinkMana = state.hasKey("blinkMana") ? state.getInteger("blinkMana") : Double.POSITIVE_INFINITY;
        spawnX = state.getDouble("spawnX");
        spawnZ = state.getDouble("spawnZ");
        // Trials saved before the delayed entrance already have a summoned wizard.
        sealedAt = state.hasKey("started") ? state.getLong("sealedAt") : 1;
    }

    private boolean sealed() {
        return sealedAt > 0 && releasedAt < 0;
    }

    private boolean contains(int bx, int by, int bz) {
        return Math.abs(bx - x) <= 6 && Math.abs(bz - z) <= 6 && by >= y - 1 && by <= y + 6;
    }

    public static boolean use(TileEntity tile, EntityPlayer player) {
        NBTTagCompound state = MageHall.state(tile);
        if (!MageHall.enabled || state == null || state.getBoolean("cleared")) return false;
        World world = tile.getWorldObj();
        if (state.hasKey("started") || state.hasKey("most") || world.isRemote) return true;
        if (world.difficultySetting == EnumDifficulty.PEACEFUL) {
            finish(tile, state, true);
            return true;
        }
        double cx = tile.xCoord + .5, cz = tile.zCoord + .5;
        double angle = Math.atan2(cz - player.posZ, cx - player.posX);
        SpellDefinition spell = ((TileEntityLectern) tile).trialSpell();
        if (spell == null) {
            // A removed spell definition must not lock the lectern forever.
            finish(tile, state, true);
            return true;
        }
        long now = world.getTotalWorldTime();
        state.setLong("started", now);
        state.setLong("lastPresent", now);
        state.setDouble("spawnX", cx + Math.cos(angle) * 1.8);
        state.setDouble("spawnZ", cz + Math.sin(angle) * 1.8);
        state.setBoolean("master", spell.getTier() == SpellTier.MASTER);
        state.setString(
            "affinity",
            MagicElement.of(spell.getElement())
                .getSerializedName());
        WizardTrial trial = new WizardTrial(tile, state);
        trial.lastPlayer = player;
        active.add(trial);
        MageHall.lights(tile, false);
        world.playSoundEffect(cx, tile.yCoord + 1, cz, "uraltezauber:misc.book_open", .65F, 1.15F);
        world.playSoundEffect(cx, tile.yCoord + 1, cz, "random.fizz", 1F, .65F);
        sync(tile);
        return true;
    }

    private boolean summon(NBTTagCompound state, EntityPlayer player) {
        World world = desk.getWorldObj();
        SpellDefinition spell = ((TileEntityLectern) desk).trialSpell();
        if (spell == null) return false;
        EntityEvilWizard mage = new EntityEvilWizard(world);
        mage.equipForSpell(spell);
        if (state.getBoolean("master")) {
            mage.getEntityAttribute(SharedMonsterAttributes.maxHealth)
                .setBaseValue(40);
            mage.setHealth(mage.getMaxHealth());
        }
        double cx = x + .5, cz = z + .5;
        double angle = Math.atan2(spawnZ - cz, spawnX - cx);
        for (int i = 0; i < 16; i++) {
            // Try straight across the book first, then alternate to either side around the inner ring.
            double a = angle + (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * Math.PI / 8;
            double px = cx + Math.cos(a) * 1.8, pz = cz + Math.sin(a) * 1.8;
            float yaw = (float) Math.toDegrees(Math.atan2(player.posZ - pz, player.posX - px)) - 90;
            mage.setLocationAndAngles(px, y, pz, yaw, 0);
            mage.rotationYawHead = mage.renderYawOffset = yaw;
            if (!world.getCollidingBoundingBoxes(mage, mage.boundingBox)
                .isEmpty() || !world.checkNoEntityCollision(mage.boundingBox) || world.isAnyLiquid(mage.boundingBox))
                continue;
            mage.setHomeArea(x, y, z, 5);
            if (!player.capabilities.disableDamage) mage.setAttackTarget(player);
            if (!world.spawnEntityInWorld(mage)) return false;
            wizard = mage;
            id = mage.getUniqueID();
            state.setLong("most", id.getMostSignificantBits());
            state.setLong("least", id.getLeastSignificantBits());
            state.setLong("spawned", world.getTotalWorldTime());
            state.setDouble("spawnX", px);
            state.setDouble("spawnZ", pz);
            sync(desk);
            world.playSoundEffect(px, y + 1, pz, "mob.endermen.portal", 1F, .9F);
            if (world instanceof WorldServer server)
                server.func_147487_a("portal", px, y + .9, pz, 72, .38, .6, .38, .65);
            return true;
        }
        return false;
    }

    private static void sync(TileEntity tile) {
        tile.markDirty();
        tile.getWorldObj()
            .markBlockForUpdate(tile.xCoord, tile.yCoord, tile.zCoord);
    }

    private static void finish(TileEntity tile, NBTTagCompound state, boolean cleared) {
        if (state.hasKey("sealedAt") || state.hasKey("most") && !state.hasKey("started")) tile.getWorldObj()
            .playSoundEffect(
                tile.xCoord + .5,
                tile.yCoord + 1,
                tile.zCoord + .5,
                "uraltezauber:spell.arcane_lock",
                1F,
                .72F);
        if (state.hasKey("started")) MageHall.lights(tile, true);
        state.setBoolean("cleared", cleared);
        state.removeTag("started");
        state.removeTag("spawned");
        state.removeTag("spawnX");
        state.removeTag("spawnZ");
        state.removeTag("sealedAt");
        state.removeTag("lastPresent");
        state.removeTag("hitX");
        state.removeTag("hitY");
        state.removeTag("hitZ");
        state.removeTag("struck");
        state.removeTag("master");
        state.removeTag("blinkMana");
        state.removeTag("affinity");
        state.removeTag("most");
        state.removeTag("least");
        forget(tile);
        sync(tile);
    }

    public static void forget(TileEntity tile) {
        if (!active.isEmpty()) active.removeIf(t -> t.desk == tile);
    }

    public static void tick(TileEntity tile, NBTTagCompound state) {
        if (!MageHall.enabled) return;
        World world = tile.getWorldObj();
        WizardTrial trial = null;
        for (WizardTrial other : active) if (other.desk == tile) trial = other;
        if (!state.hasKey("started") && !state.hasKey("most")) {
            if (trial == null) return;
            // Retain just the visual on the client until its shards have dispersed.
            if (world.isRemote && trial.sealedAt > 0) {
                if (trial.releasedAt < 0) trial.releasedAt = world.getTotalWorldTime();
                if (world.getTotalWorldTime() - trial.releasedAt < RELEASE_TICKS) return;
            }
            forget(tile);
            return;
        }
        if (trial == null || trial.releasedAt >= 0) {
            if (trial != null) forget(tile);
            trial = new WizardTrial(tile, state);
            active.add(trial);
        }
        if (world.isRemote) {
            trial.readEffects(state);
            trial.struck = state.hasKey("struck") ? state.getLong("struck") : -100;
            trial.hitX = state.getInteger("hitX");
            trial.hitY = state.getInteger("hitY");
            trial.hitZ = state.getInteger("hitZ");
        } else trial.checkMage(state);
    }

    private void checkMage(NBTTagCompound state) {
        World world = desk.getWorldObj();
        if (wizard != null && (wizard.isDead || wizard.deathTime > 0)) {
            finish(desk, state, true);
            return;
        }
        if (id != null && (wizard == null || world.getEntityByID(wizard.getEntityId()) != wizard)) {
            // Entity and lectern chunks may arrive in either order on restart.
            wizard = null;
            if (!world.checkChunksExist(x - 6, y, z - 6, x + 6, y, z + 6) || missing++ % 10 != 0) return;
            for (Object entry : world.loadedEntityList) {
                if (entry instanceof EntityEvilWizard mob && id.equals(mob.getUniqueID())) {
                    wizard = mob;
                    missing = 0;
                    break;
                }
            }
            if (wizard == null) {
                if (missing > ABSENCE_TICKS) finish(desk, state, false);
                return;
            }
        }

        // World time keeps running while a teleport has the room unloaded. Check the old
        // timestamp before accepting a returning player, even if they land inside the room.
        long now = world.getTotalWorldTime();
        boolean expired = state.hasKey("lastPresent") && now - state.getLong("lastPresent") >= ABSENCE_TICKS;
        EntityPlayer player = expired ? null : participant(world);
        if (player == null || world.difficultySetting == EnumDifficulty.PEACEFUL) {
            if (!state.hasKey("lastPresent")) state.setLong("lastPresent", now);
            boolean died = lastPlayer != null
                && (lastPlayer.getHealth() <= 0 || lastPlayer.worldObj != world && now - deathTick <= 2);
            if (!expired && !died && world.difficultySetting != EnumDifficulty.PEACEFUL) return;
            if (wizard != null) wizard.setDead();
            finish(desk, state, false);
            return;
        }
        if (lastPlayer != player) deathTick = -10;
        lastPlayer = player;
        state.setLong("lastPresent", now);
        if (now % 20 == 0) desk.markDirty();
        if (id == null) {
            if (now - started >= SPAWN_DELAY && !summon(state, player)) finish(desk, state, false);
            return;
        }
        if (!sealed()) {
            if (now - state.getLong("spawned") < SEAL_DELAY) return;
            sealedAt = now;
            state.setLong("sealedAt", now);
            world.playSoundEffect(x + .5, y + 1, z + .5, "uraltezauber:spell.forcefield", 1F, 1F);
        }
        // Spending the mage's reserve weakens every face of the ward. Send only price changes
        // so the client can quote the server's price without tracking the mage's private mana.
        int price = (int) Math.ceil(wizard.getMaxHealth() * (1 + wizard.reserveFraction()));
        if (now == sealedAt || price != blinkMana) {
            blinkMana = price;
            state.setInteger("blinkMana", price);
            sync(desk);
        }
    }

    private EntityPlayer participant(World world) {
        for (Object entity : world.playerEntities) {
            if (entity instanceof EntityPlayer player && player.isEntityAlive()
                && Math.abs(player.posX - x - .5) < 6
                && Math.abs(player.posZ - z - .5) < 6
                && player.posY >= y - .5
                && player.posY < y + 6) return player;
        }
        return null;
    }

    public static double blinkCost(EntityPlayer player, Vec3 landing) {
        if (active.isEmpty()) return 0;
        Vec3 from = Vec3.createVectorHelper(player.posX, player.boundingBox.minY + player.height / 2, player.posZ);
        Vec3 to = landing.addVector(0, player.height / 2 - player.yOffset, 0);
        AxisAlignedBB body = player.boundingBox.getOffsetBoundingBox(
            landing.xCoord - player.posX,
            landing.yCoord - player.posY,
            landing.zCoord - player.posZ);
        double cost = 0;
        for (WizardTrial trial : active) {
            if (!trial.sealed() || trial.desk.getWorldObj() != player.worldObj || trial.desk.isInvalid()) continue;
            // A safe block landing can still be inside a collision plane. Never strand a player in it.
            for (AxisAlignedBB barrier : trial.barriers) {
                if (barrier.intersectsWith(body)) return Double.POSITIVE_INFINITY;
                if (barrier.calculateIntercept(from, to) != null) cost = Math.max(cost, trial.blinkMana);
            }
            // Blink can adjust its landing to a nearby free block, including around a door jamb.
            if (trial.inside(from) != trial.inside(to)) cost = Math.max(cost, trial.blinkMana);
        }
        return cost;
    }

    private boolean inside(Vec3 point) {
        return Math.abs(point.xCoord - x - .5) < RADIUS && Math.abs(point.zCoord - z - .5) < RADIUS
            && point.yCoord >= y + FLOOR
            && point.yCoord < y + ROOF;
    }

    public static void collide(World world, AxisAlignedBB bounds, List<AxisAlignedBB> result) {
        if (active.isEmpty()) return;
        for (WizardTrial trial : active) {
            if (!trial.sealed() || trial.desk.getWorldObj() != world || trial.desk.isInvalid()) continue;
            // World asks about every moving entity, usually well away from the trial.
            if (!trial.bounds.intersectsWith(bounds)) continue;
            for (AxisAlignedBB barrier : trial.barriers) if (barrier.intersectsWith(bounds)) result.add(barrier);
        }
    }

    private static WizardTrial at(World world, int x, int y, int z) {
        for (WizardTrial trial : active) {
            if (trial.releasedAt < 0 && trial.desk.getWorldObj() == world
                && !trial.desk.isInvalid()
                && trial.contains(x, y, z)) return trial;
        }
        return null;
    }

    private static boolean armed(World world, int x, int y, int z) {
        if (world.getBlock(x, y, z) != ModBlocks.LECTERN) return false;
        NBTTagCompound data = MageHall.state(world.getTileEntity(x, y, z));
        return data != null && !data.getBoolean("cleared");
    }

    private void repel(int bx, int by, int bz) {
        NBTTagCompound state = MageHall.state(desk);
        long now = desk.getWorldObj()
            .getTotalWorldTime();
        if (state.hasKey("struck") && now - state.getLong("struck") < 4) return;
        state.setLong("struck", now);
        state.setInteger("hitX", bx);
        state.setInteger("hitY", by);
        state.setInteger("hitZ", bz);
        sync(desk);
    }

    public static final class Events {

        // Dimensional Doors cancels death, heals the player, then moves them to Limbo at
        // tick end. Confirm the departure on the next tick, after checking for survivors.
        @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
        public void death(LivingDeathEvent event) {
            if (!(event.entityLiving instanceof EntityPlayer player) || player.worldObj.isRemote) return;
            for (WizardTrial trial : active) {
                if (trial.lastPlayer == player) trial.deathTick = trial.desk.getWorldObj()
                    .getTotalWorldTime();
            }
        }

        @SubscribeEvent
        public void interact(PlayerInteractEvent event) {
            if (event.world.isRemote || event.action == PlayerInteractEvent.Action.RIGHT_CLICK_AIR) return;
            if (event.action == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) {
                if (armed(event.world, event.x, event.y, event.z)) {
                    use(event.world.getTileEntity(event.x, event.y, event.z), event.entityPlayer);
                    event.setCanceled(true);
                }
                return;
            }
            WizardTrial trial = at(event.world, event.x, event.y, event.z);
            if (trial != null) trial.repel(event.x, event.y, event.z);
            if (trial != null || armed(event.world, event.x, event.y, event.z)) event.setCanceled(true);
        }

        @SubscribeEvent
        public void breaking(BlockEvent.BreakEvent event) {
            WizardTrial trial = at(event.world, event.x, event.y, event.z);
            if (trial != null) trial.repel(event.x, event.y, event.z);
            if (trial != null || armed(event.world, event.x, event.y, event.z)) event.setCanceled(true);
        }

        @SubscribeEvent
        public void mining(PlayerEvent.BreakSpeed event) {
            if (at(event.entityPlayer.worldObj, event.x, event.y, event.z) != null) event.setCanceled(true);
        }

        @SubscribeEvent
        public void blast(ExplosionEvent.Detonate event) {
            event.getAffectedBlocks()
                .removeIf(
                    p -> at(event.world, p.chunkPosX, p.chunkPosY, p.chunkPosZ) != null
                        || armed(event.world, p.chunkPosX, p.chunkPosY, p.chunkPosZ));
        }

        @SubscribeEvent
        public void unload(ChunkEvent.Unload event) {
            active.removeIf(
                t -> t.desk.getWorldObj() == event.world && (t.x >> 4) == event.getChunk().xPosition
                    && (t.z >> 4) == event.getChunk().zPosition);
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            active.removeIf(t -> t.desk.getWorldObj() == event.world);
        }
    }
}
