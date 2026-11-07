package org.fentanylsolutions.uraltezauber.gametest;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S38PacketPlayerListItem;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactItem;
import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import com.mojang.authlib.GameProfile;

import baubles.api.BaublesApi;
import baubles.api.expanded.BaubleExpandedSlots;
import cpw.mods.fml.relauncher.ReflectionHelper;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.concurrent.GenericFutureListener;

/**
 * A scripted player for game tests. It is a real {@link EntityPlayerMP} in the world, so mobs see, chase and hurt it
 * and spells affect it exactly as they would a person. Its connection drops every packet. It isn't on the server's
 * player list unless a test calls {@link #list()}, so broadcasts skip it.
 *
 * <p>
 * It moves with real player physics: each tick the runner sets its inputs and calls {@code onUpdateEntity}, which
 * is what the server does for each movement packet from a real client.
 */
public final class TestPlayer {

    /** Owns {@link #hurt} damage: unloaded and allied to nobody, like a stranger's spell. */
    public static final UUID NEUTRAL_OWNER = UUID.fromString("5e1f0000-0000-4000-8000-000000000000");

    private static final double ARRIVED = 0.6;

    private static int spawned;

    private final EntityPlayerMP entity;
    private boolean walking;
    private double goalX;
    private double goalZ;

    private TestPlayer(EntityPlayerMP entity) {
        this.entity = entity;
    }

    /** Wraps a player the server made from a test player, such as the one {@code respawnPlayer} returns. */
    static TestPlayer adopt(EntityPlayerMP entity) {
        if (!isTestPlayer(entity)) {
            throw new IllegalArgumentException(entity.getCommandSenderName() + " is not a test player");
        }
        return new TestPlayer(entity);
    }

    static TestPlayer spawn(WorldServer world, String name, double x, double y, double z) {
        MinecraftServer server = MinecraftServer.getServer();
        // Every test player gets its own name and UUID: Baubles caches inventories by name, bound to the first
        // entity, and prunes them once that entity is dead, which would empty a later player of the same name.
        String suffix = "-" + ++spawned;
        String unique = name.substring(0, Math.min(name.length(), 16 - suffix.length())) + suffix;
        GameProfile profile = new GameProfile(
            UUID.nameUUIDFromBytes(("Uralte Zauber test player:" + unique).getBytes(StandardCharsets.UTF_8)),
            unique);
        ItemInWorldManager interaction = new ItemInWorldManager(world);
        EntityPlayerMP player = new EntityPlayerMP(server, world, profile, interaction);
        new NetHandlerPlayServer(server, new SilentConnection(), player);
        interaction.setGameType(WorldSettings.GameType.SURVIVAL);
        // Vanilla makes a freshly joined player invulnerable for 60 ticks; a test player should be hittable at once,
        // like someone who has been online for a while.
        ReflectionHelper.setPrivateValue(EntityPlayerMP.class, player, 0, "field_147101_bU");
        player.setLocationAndAngles(x, y, z, 0f, 0f);
        world.spawnEntityInWorld(player);
        // Like a joining player, it keeps the chunks around it loaded and is sent them.
        world.getPlayerManager()
            .addPlayer(player);
        return new TestPlayer(player);
    }

    /** Whether a player is a game test player, whose connection drops everything. */
    public static boolean isTestPlayer(EntityPlayerMP player) {
        return player.playerNetServerHandler != null
            && player.playerNetServerHandler.netManager instanceof SilentConnection;
    }

    public EntityPlayerMP entity() {
        return entity;
    }

    /** Walks toward a point until within 0.6 blocks of it. */
    public TestPlayer walkTo(double x, double z) {
        walking = true;
        goalX = x;
        goalZ = z;
        return this;
    }

    public TestPlayer walkTo(Entity target) {
        return walkTo(target.posX, target.posZ);
    }

    public void stop() {
        walking = false;
    }

    public boolean isWalking() {
        return walking;
    }

    /**
     * Adds the player to the server's player list, which code such as Resurrection requires of a dead player. It is
     * taken off again when the test ends.
     */
    public TestPlayer list() {
        List<EntityPlayerMP> players = playerList();
        if (!players.contains(entity)) {
            players.add(entity);
        }
        return this;
    }

    /** Moves the player to an absolute position, as a teleport does. */
    public TestPlayer teleport(double x, double y, double z) {
        entity.setPositionAndUpdate(x, y, z);
        return this;
    }

    public TestPlayer gameMode(WorldSettings.GameType mode) {
        entity.setGameType(mode);
        return this;
    }

    /** Faces a compass yaw: 0 is south (+z), 90 west (-x), 180 north, 270 east. */
    public TestPlayer face(float yaw) {
        return face(yaw, 0f);
    }

    /** Faces a compass yaw and a pitch: 90 looks straight down. */
    public TestPlayer face(float yaw, float pitch) {
        entity.rotationYaw = yaw;
        entity.rotationYawHead = yaw;
        entity.rotationPitch = pitch;
        return this;
    }

    public void lookAt(Entity target) {
        lookAt(target.posX, target.posY + target.getEyeHeight(), target.posZ);
    }

    /** Looks from the eyes at a point, e.g. the middle of a block's top face to aim a spell there. */
    public TestPlayer lookAt(double x, double y, double z) {
        double dx = x - entity.posX;
        double dz = z - entity.posZ;
        double dy = y - (entity.posY + entity.getEyeHeight());
        entity.rotationYaw = yawToward(dx, dz);
        entity.rotationPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        entity.rotationYawHead = entity.rotationYaw;
        return this;
    }

    /** Faces the target and hits it with whatever is in hand, through the normal player attack. */
    public void attack(Entity target) {
        lookAt(target);
        entity.swingItem();
        entity.attackTargetEntityWithCurrentItem(target);
    }

    public double distanceTo(Entity target) {
        return entity.getDistanceToEntity(target);
    }

    public float health() {
        return entity.getHealth();
    }

    public TestPlayer health(float health) {
        entity.setHealth(health);
        return this;
    }

    /**
     * Hits the player with spell damage from {@link #NEUTRAL_OWNER}, through the same path spells use, and returns
     * the health it lost. Clears the hurt cooldown first, so hits in a row all land in full.
     */
    public float hurt(SpellDamageType type, float amount) {
        entity.hurtResistantTime = 0;
        float before = entity.getHealth() + entity.getAbsorptionAmount();
        SpellDamage.attackDirect(SpellIds.MAGIC_MISSILE, OwnerIdentity.of(NEUTRAL_OWNER), entity, amount, type);
        return before - (entity.getHealth() + entity.getAbsorptionAmount());
    }

    /**
     * Hits the player with any damage source and returns the health it lost, like
     * {@link #hurt(SpellDamageType, float)}.
     */
    public float hurt(DamageSource source, float amount) {
        entity.hurtResistantTime = 0;
        float before = entity.getHealth() + entity.getAbsorptionAmount();
        entity.attackEntityFrom(source, amount);
        return before - (entity.getHealth() + entity.getAbsorptionAmount());
    }

    /** Puts an artefact in the first free Baubles slot of its type. */
    public TestPlayer equip(Item artefact) {
        String slotType = ((ArtefactItem) artefact).getArtefactType()
            .getBaubleSlotType();
        IInventory baubles = BaublesApi.getBaubles(entity);
        for (int slot : BaubleExpandedSlots.getIndexesOfAssignedSlotsOfType(slotType)) {
            if (baubles.getStackInSlot(slot) == null) {
                baubles.setInventorySlotContents(slot, new ItemStack(artefact));
                return this;
            }
        }
        throw new GameTestFailure("no free " + slotType + " slot for " + artefact.getUnlocalizedName());
    }

    /** Takes every copy of an artefact out of the Baubles slots. */
    public TestPlayer unequip(Item artefact) {
        IInventory baubles = BaublesApi.getBaubles(entity);
        for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
            ItemStack stack = baubles.getStackInSlot(slot);
            if (stack != null && stack.getItem() == artefact) {
                baubles.setInventorySlotContents(slot, null);
            }
        }
        return this;
    }

    public TestPlayer clearBaubles() {
        IInventory baubles = BaublesApi.getBaubles(entity);
        if (baubles != null) {
            for (int slot = 0; slot < baubles.getSizeInventory(); slot++) {
                baubles.setInventorySlotContents(slot, null);
            }
        }
        return this;
    }

    /** Sets an armour slot: 0 boots, 1 leggings, 2 chestplate, 3 helmet. */
    public TestPlayer wear(int slot, ItemStack armour) {
        entity.inventory.armorInventory[slot] = armour;
        return this;
    }

    /** Puts a stack in an inventory slot without selecting it; 0-8 are the hotbar. */
    public TestPlayer carry(int slot, ItemStack stack) {
        entity.inventory.setInventorySlotContents(slot, stack);
        return this;
    }

    /** Puts a stack in a hotbar slot and selects it. */
    public TestPlayer hold(int hotbarSlot, ItemStack stack) {
        entity.inventory.setInventorySlotContents(hotbarSlot, stack);
        entity.inventory.currentItem = hotbarSlot;
        return this;
    }

    void tick() {
        if (entity.isDead) {
            return;
        }
        if (walking) {
            double dx = goalX - entity.posX;
            double dz = goalZ - entity.posZ;
            if (dx * dx + dz * dz < ARRIVED * ARRIVED) {
                walking = false;
            } else {
                entity.rotationYaw = yawToward(dx, dz);
                entity.rotationYawHead = entity.rotationYaw;
            }
        }
        entity.moveForward = walking ? 1f : 0f;
        entity.moveStrafing = 0f;
        entity.setJumping(walking && entity.onGround && entity.isCollidedHorizontally);
        double y = entity.posY;
        entity.onUpdateEntity();
        // The server tracks a player's fall and pertinent chunks from movement packets, not from its own physics.
        entity.handleFalling(entity.posY - y, entity.onGround);
        MinecraftServer.getServer()
            .getConfigurationManager()
            .updatePlayerPertinentChunks(entity);
    }

    void remove() {
        entity.getServerForPlayer()
            .getPlayerManager()
            .removePlayer(entity);
        entity.worldObj.removeEntity(entity);
        if (playerList().remove(entity)) {
            MinecraftServer.getServer()
                .getConfigurationManager()
                .sendPacketToAllPlayers(new S38PacketPlayerListItem(entity.getCommandSenderName(), false, 9999));
        }
    }

    @SuppressWarnings("unchecked")
    private static List<EntityPlayerMP> playerList() {
        return MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList;
    }

    private static float yawToward(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
    }

    /** A connection that swallows everything the server sends. */
    private static final class SilentConnection extends NetworkManager {

        /**
         * FML looks up a player's network dispatcher on its channel, and skips players without one, as it does fake
         * players. A null channel would instead throw inside FML's pipeline and break the mod channel for real
         * clients. Netty 4.0 needs at least one handler.
         */
        private static final Channel NO_DISPATCHER = new EmbeddedChannel(new ChannelInboundHandlerAdapter());

        SilentConnection() {
            super(false);
        }

        @Override
        public Channel channel() {
            return NO_DISPATCHER;
        }

        @Override
        public void scheduleOutboundPacket(Packet packet, GenericFutureListener... listeners) {}
    }
}
