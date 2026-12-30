package industries.angelic.uraltezauber.common.spell;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.network.play.server.S06PacketUpdateHealth;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.api.spell.event.ResurrectionEvent;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.ownership.SpellRelations;
import industries.angelic.uraltezauber.common.protection.SpellBlockPlacement;
import industries.angelic.uraltezauber.common.tile.TileEntityExpiringSpellBlock;

/** Death records outlive removal from loadedEntityList, but never a normal respawn or logout. */
public final class Resurrection {

    public static final Resurrection INSTANCE = new Resurrection();
    private static final Map<EntityPlayerMP, Death> DEAD = new WeakHashMap<>();
    /** The feet height each player last stood on solid ground at, for reviving them above the void. */
    private static final Map<EntityPlayerMP, Double> GROUND = new WeakHashMap<>();
    /** Players being respawned as a resurrection right now, which a mod watching respawns can tell apart. */
    private static final Set<UUID> REVIVING = new HashSet<>();

    /** A mod's grave holding the dead player's drops, which a revival restores; see {@link #installGraveKeeper}. */
    private static GraveKeeper graveKeeper;

    /**
     * {@code groundY} is where the player last stood, or NaN if they haven't stood anywhere since joining.
     * {@code grave} is where a grave mod put the drops, or null.
     */
    @com.github.bsideup.jabel.Desugar
    public record Death(int dimension, long time, double x, double y, double z, float yaw, float pitch, double groundY,
        Grave grave) {

        Death withGrave(Grave grave) {
            return new Death(dimension, time, x, y, z, yaw, pitch, groundY, grave);
        }

        public boolean ready(long now, int wait) {
            return now > time && now - time > wait;
        }

        public double distanceSq(double px, double py, double pz) {
            return (px - x) * (px - x) + (py - y) * (py - y) + (pz - z) * (pz - z);
        }
    }

    /** A grave's block, in the death's dimension; {@code overAir} if nothing was under it when it was placed. */
    @com.github.bsideup.jabel.Desugar
    public record Grave(int x, int y, int z, boolean overAir) {}

    /** What Resurrection needs from a mod that gathers a dead player's drops into a grave. */
    public interface GraveKeeper {

        /** Whether the owner's grave still stands at that block. */
        boolean holds(EntityPlayerMP owner, World world, int x, int y, int z);

        /** Gives the owner the grave's contents back, in their old slots where possible, and removes the grave. */
        void reclaim(EntityPlayerMP owner, World world, int x, int y, int z);
    }

    public static void installGraveKeeper(GraveKeeper keeper) {
        graveKeeper = keeper;
    }

    /** Records where a grave mod put a dead player's drops, before it places the grave. */
    public static void graveSpawned(EntityPlayerMP player, int x, int y, int z) {
        DEAD.computeIfPresent(
            player,
            (dead, death) -> death.withGrave(new Grave(x, y, z, player.worldObj.isAirBlock(x, y - 1, z))));
    }

    public static int waitTicks(int base, double potency) {
        if (!Double.isFinite(potency) || potency <= 0) return Integer.MAX_VALUE;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, base / potency));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void died(LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP player) {
            remember(player);
            industries.angelic.uraltezauber.common.item.AmuletResurrection.recordDeath(player);
        }
    }

    public static Death deathOf(EntityPlayerMP player) {
        return DEAD.get(player);
    }

    private static void remember(EntityPlayerMP player) {
        DEAD.put(
            player,
            new Death(
                player.dimension,
                player.worldObj.getTotalWorldTime(),
                player.posX,
                player.boundingBox.minY,
                player.posZ,
                player.rotationYaw,
                player.rotationPitch,
                GROUND.getOrDefault(player, Double.NaN),
                null));
    }

    public static boolean cast(EntityPlayerMP caster, double radius, int wait) {
        EntityPlayerMP nearest = readyAlly(caster, radius, wait);
        return nearest != null && revive(nearest, caster, () -> true);
    }

    public static EntityPlayerMP readyAlly(EntityPlayerMP caster, double radius, int wait) {
        if (!Double.isFinite(radius) || radius <= 0 || radius > 128 || !caster.isEntityAlive()) return null;
        EntityPlayerMP nearest = null;
        double best = radius * radius;
        for (Object object : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            if (!(object instanceof EntityPlayerMP target) || target == caster
                || target.isEntityAlive()
                || target.worldObj != caster.worldObj
                || !SpellRelations.isAllied(caster, target)) continue;
            Death death = DEAD.get(target);
            if (death == null || death.dimension != caster.dimension
                || !death.ready(caster.worldObj.getTotalWorldTime(), wait)) continue;
            double distance = death.distanceSq(caster.posX, caster.boundingBox.minY, caster.posZ);
            if (distance < best) {
                best = distance;
                nearest = target;
            }
        }
        return nearest;
    }

    /** Shared vanilla/Forge clone path for allied and amulet-assisted resurrection. */
    public static boolean revive(EntityPlayerMP nearest, EntityPlayerMP caster,
        java.util.function.BooleanSupplier payment) {
        Death death = DEAD.get(nearest);
        if (death == null || nearest.isEntityAlive()
            || MinecraftForge.EVENT_BUS.post(new ResurrectionEvent(nearest, caster))
            || !payment.getAsBoolean()) return false;
        DEAD.remove(nearest);
        var manager = MinecraftServer.getServer()
            .getConfigurationManager();
        // Let vanilla/Forge clone capabilities and apply keepInventory exactly once. Never copy a death inventory.
        industries.angelic.uraltezauber.common.item.AmuletResurrection.beginRevival(nearest);
        EntityPlayerMP revived;
        REVIVING.add(nearest.getUniqueID());
        try {
            revived = manager.respawnPlayer(nearest, death.dimension, false);
        } finally {
            REVIVING.remove(nearest.getUniqueID());
            industries.angelic.uraltezauber.common.item.AmuletResurrection.endRevival(nearest);
        }
        revived.playerNetServerHandler.playerEntity = revived;
        if (revived.dimension != death.dimension) manager.transferPlayerToDimension(revived, death.dimension);
        revived.experience = 0;
        revived.experienceLevel = 0;
        revived.experienceTotal = 0;
        revived.getEntityData()
            .removeTag("Potion Core - Health Fix");
        revived.setHealth(revived.getMaxHealth() / 2);
        World world = revived.worldObj;
        Grave grave = death.grave != null && graveKeeper != null
            && graveKeeper.holds(revived, world, death.grave.x, death.grave.y, death.grave.z) ? death.grave : null;
        // A revived player stands where their grave stood, with its contents back, or else where they died.
        if (grave != null) revived.playerNetServerHandler
            .setPlayerLocation(grave.x + .5, grave.y, grave.z + .5, death.yaw, death.pitch);
        else revived.playerNetServerHandler
            .setPlayerLocation(death.x, standingY(revived, death.y, death.groundY), death.z, death.yaw, death.pitch);
        // Respawning queued the chunks around the death spot to unload. Claim them for the revived player at once
        // and move it into its new chunk, as a dimension change does; otherwise the unload can drop the player from
        // the world before the client confirms the move, and nothing sends it terrain again.
        manager.updatePlayerPertinentChunks(revived);
        revived.getServerForPlayer()
            .updateEntityWithOptionalForce(revived, false);
        if (grave != null) {
            graveKeeper.reclaim(revived, world, grave.x, grave.y, grave.z);
            // A grave placed in the air sits on a block of dirt; the revival leaves nothing floating behind.
            if (grave.overAir && world.getBlock(grave.x, grave.y - 1, grave.z) == Blocks.dirt) {
                world.setBlockToAir(grave.x, grave.y - 1, grave.z);
            }
        }
        // After the grave's contents, so they get their old slots back first.
        industries.angelic.uraltezauber.common.item.AmuletResurrection.finishRevival(nearest, revived);
        if (!hasFooting(revived)) placeSpectralFooting(revived);
        announce(revived, nearest, caster);
        return true;
    }

    private static void announce(EntityPlayerMP revived, EntityPlayerMP deceased, EntityPlayerMP caster) {
        var manager = MinecraftServer.getServer()
            .getConfigurationManager();
        revived.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(0, 0, 0));
        revived.playerNetServerHandler.sendPacket(
            new S06PacketUpdateHealth(
                revived.getHealth(),
                revived.getFoodStats()
                    .getFoodLevel(),
                revived.getFoodStats()
                    .getSaturationLevel()));
        manager.syncPlayerInventory(revived);
        UralteZauberNetwork.sendSpellAreaEffect(
            SpellIds.RESURRECTION,
            revived.worldObj,
            revived.posX,
            revived.boundingBox.minY,
            revived.posZ,
            1);
        revived.worldObj.playSoundAtEntity(revived, "uraltezauber:spell.resurrection", 1, 1);
        manager.sendChatMsg(
            deceased == caster
                ? new ChatComponentTranslation(
                    "spell.uraltezauber.resurrection.resurrect_self",
                    revived.getCommandSenderName())
                : new ChatComponentTranslation(
                    "spell.uraltezauber.resurrection.resurrect_ally",
                    revived.getCommandSenderName(),
                    caster.getCommandSenderName()));
    }

    /** Whether a player is respawning because they are being resurrected, rather than by choice. */
    public static boolean isReviving(EntityPlayer player) {
        return REVIVING.contains(player.getUniqueID());
    }

    /**
     * Where a revived player stands: where they died, or, below the world, at the height they last stood on; never
     * above the highest block a footing can be placed on.
     */
    private static double standingY(EntityPlayerMP player, double y, double groundY) {
        if (y < 0) y = Double.isNaN(groundY) ? player.worldObj.provider.getAverageGroundLevel() : groundY;
        return Math.min(y, player.worldObj.getHeight());
    }

    /** Whether something within 3 blocks below a player would break their fall. */
    private static boolean hasFooting(EntityPlayerMP player) {
        World world = player.worldObj;
        int x = MathHelper.floor_double(player.posX), z = MathHelper.floor_double(player.posZ);
        int feet = MathHelper.floor_double(player.boundingBox.minY + 0.01);
        for (int y = feet - 1; y >= Math.max(0, feet - 3); y--) {
            Block block = world.getBlock(x, y, z);
            if (block.getMaterial()
                .isLiquid() || block.getCollisionBoundingBoxFromPool(world, x, y, z) != null) return true;
        }
        return false;
    }

    /** Puts a spectral block under a revived player with nothing to stand on, lasting as long as Spectral Pathway's. */
    private static void placeSpectralFooting(EntityPlayerMP player) {
        World world = player.worldObj;
        int x = MathHelper.floor_double(player.posX);
        int y = MathHelper.floor_double(player.boundingBox.minY + 0.01) - 1;
        int z = MathHelper.floor_double(player.posZ);
        if (y < 0 || y >= world.getHeight()
            || !world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z))
            return;
        int duration = SpellDataManager.current()
            .require(SpellIds.SPECTRAL_PATHWAY)
            .getBaseProperties()
            .require(BuiltInSpellProperties.DURATION);
        if (SpellBlockPlacement.place(player, world, x, y, z, 1, ModBlocks.SPECTRAL_BLOCK, 0)
            && world.getTileEntity(x, y, z) instanceof TileEntityExpiringSpellBlock block) block.initialize(duration);
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP player
            && player.onGround
            && player.boundingBox.minY >= 0) GROUND.put(player, player.boundingBox.minY);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var server = MinecraftServer.getServer();
        if (server == null) return;
        var players = server.getConfigurationManager().playerEntityList;
        for (var iterator = DEAD.keySet()
            .iterator(); iterator.hasNext();) {
            EntityPlayerMP player = iterator.next();
            if (player.isEntityAlive()) {
                // Another mod cancelled the death after it was recorded, e.g. to divert it.
                industries.angelic.uraltezauber.common.item.AmuletResurrection.forget(player);
                iterator.remove();
            } else if (!players.contains(player)) iterator.remove();
        }
        for (Object object : players)
            if (object instanceof EntityPlayerMP player && !player.isEntityAlive() && !DEAD.containsKey(player))
                remember(player);
        for (Object object : players) if (object instanceof EntityPlayerMP player && !player.isEntityAlive()
            && player.worldObj.getTotalWorldTime() % 10 == 0)
            industries.angelic.uraltezauber.common.item.AmuletResurrection.sendStatus(player);
        for (Object object : players) if (object instanceof EntityPlayerMP observer && observer.isEntityAlive()
            && observer.worldObj.getTotalWorldTime() % 10 == 0) {
                var stack = observer.getHeldItem();
                if (stack == null || !(stack.getItem() instanceof WandItem wand)
                    || !SpellIds.RESURRECTION.equals(WandData.getSelectedSpell(stack, wand.getSpellSlotCount(stack))))
                    continue;
                int wait = SpellDataManager.current()
                    .require(SpellIds.RESURRECTION)
                    .getBaseProperties()
                    .require(BuiltInSpellProperties.WAIT_TIME);
                for (var entry : DEAD.entrySet()) {
                    var death = entry.getValue();
                    if (death.dimension != observer.dimension || entry.getKey().worldObj != observer.worldObj
                        || death.distanceSq(observer.posX, observer.posY, observer.posZ) > 32 * 32
                        || !SpellRelations.isAllied(observer, entry.getKey())) continue;
                    UralteZauberNetwork.sendSpellAreaEffectTo(
                        observer,
                        death.ready(observer.worldObj.getTotalWorldTime(), wait) ? SpellEffectIds.RESURRECTION_READY
                            : SpellEffectIds.RESURRECTION_WAIT,
                        death.x,
                        death.y,
                        death.z,
                        .5);
                }
            }
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent event) {
        DEAD.keySet()
            .removeIf(
                p -> p.getUniqueID()
                    .equals(event.player.getUniqueID()));
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        DEAD.remove(event.player);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (!event.world.isRemote) DEAD.keySet()
            .removeIf(p -> p.worldObj == event.world);
    }

    private Resurrection() {}
}
