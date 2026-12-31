package industries.angelic.uraltezauber.common.spell;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityFlying;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.passive.EntityBat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.WorldEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.compat.etfuturum.EtFuturumAssets;
import industries.angelic.uraltezauber.common.effect.PotionParalysis;
import industries.angelic.uraltezauber.common.entity.EntityDecoy;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.protection.SpellProtections;

/** Remote control of a live mob; the vulnerable caster and their inventory remain at the casting location. */
public final class Possession {

    public static final Possession INSTANCE = new Possession();
    private static final Map<EntityPlayerMP, Session> SERVER = new HashMap<>();
    private static final Map<EntityLivingBase, Session> BODIES = new HashMap<>();
    private static final Map<World, Map<Integer, ClientLink>> CLIENT = java.util.Collections
        .synchronizedMap(new WeakHashMap<>());

    static final class Session {

        final EntityPlayerMP player;
        final EntityLiving body;
        long expires;
        final float critical;
        final double x, y, z;
        final float yaw, pitch;
        net.minecraftforge.common.ForgeChunkManager.Ticket ticket;
        float lookYaw, lookPitch;
        float forward, strafe;
        boolean jump;
        int inputSequence;
        int simulatedSequence;
        final PossessionInputBuffer inputs = new PossessionInputBuffer();
        final PossessionMovement.State movement = new PossessionMovement.State();
        final PossessionBow.Draw bow = new PossessionBow.Draw();
        long inputTick = Long.MIN_VALUE, meleeTick = Long.MIN_VALUE, abilityTick = Long.MIN_VALUE;

        Session(EntityPlayerMP player, EntityLiving body, long expires, float critical) {
            this.player = player;
            this.body = body;
            this.expires = expires;
            this.critical = critical;
            x = player.posX;
            y = player.posY;
            z = player.posZ;
            yaw = player.rotationYaw;
            pitch = player.rotationPitch;
            lookYaw = body.rotationYaw;
            lookPitch = body.rotationPitch;
        }
    }

    @com.github.bsideup.jabel.Desugar
    private record ClientLink(int body, long received) {}

    public static boolean canPossess(Entity entity) {
        return targetRejection(entity) == null;
    }

    private static String targetRejection(Entity entity) {
        if (!(entity instanceof EntityLiving living)) return "not a living mob";
        if (!living.isEntityAlive()) return "mob is dead";
        if (living instanceof net.minecraft.entity.boss.IBossDisplayData) return "boss";
        if (living instanceof EntityDecoy) return "decoy";
        if (living.riddenByEntity != null) return "mob is occupied";
        if (controller(living) != null) return "already possessed";
        if (PotionParalysis.active(living)) return "mob is paralyzed";
        if (industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(living))
            return "mob is frozen/petrified";
        return null;
    }

    public static boolean start(EntityPlayerMP player, EntityLiving body, int duration, float critical) {
        String rejection = targetRejection(body);
        if (rejection == null) {
            if (player.ridingEntity != null || player.riddenByEntity != null) rejection = "caster riding or occupied";
            else if (player.isSneaking()) rejection = "caster sneaking";
            else if (player.worldObj != body.worldObj) rejection = "different worlds";
            else if (!player.isEntityAlive()) rejection = "caster dead";
            else if (active(player)) rejection = "caster already possessing";
            else if (!Float.isFinite(critical) || critical < 0) rejection = "invalid critical health";
            else if (player.getHealth() <= critical) rejection = "caster health below critical threshold";
            else if (duration <= 0) rejection = "zero duration";
            else if (!SpellProtections.canMove(OwnerIdentity.of(player), body))
                rejection = "movement protection denied";
        }
        if (rejection != null) {
            industries.angelic.uraltezauber.UralteZauber.LOG.debug(
                "[Possession] rejected: {}; caster={} health={} critical={} duration={} target={}#{} distance={}",
                rejection,
                player.getCommandSenderName(),
                player.getHealth(),
                critical,
                duration,
                body.getClass()
                    .getName(),
                body.getEntityId(),
                player.getDistanceToEntity(body));
            return false;
        }
        var session = new Session(
            player,
            body,
            player.worldObj.getTotalWorldTime() + Math.min(72000, duration),
            critical);
        SERVER.put(player, session);
        BODIES.put(body, session);
        session.ticket = net.minecraftforge.common.ForgeChunkManager
            .requestTicket(mod(), player.worldObj, net.minecraftforge.common.ForgeChunkManager.Type.NORMAL);
        if (session.ticket == null) {
            industries.angelic.uraltezauber.UralteZauber.LOG
                .warn("[Possession] rejected: no caster chunk ticket available");
            SERVER.remove(player);
            BODIES.remove(body);
            return false;
        }
        // Chunk streaming follows the remote eyes. Keep the abandoned body and its immediate surroundings alive.
        int cx = MathHelper.floor_double(session.x) >> 4, cz = MathHelper.floor_double(session.z) >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) net.minecraftforge.common.ForgeChunkManager
            .forceChunk(session.ticket, new net.minecraft.world.ChunkCoordIntPair(cx + dx, cz + dz));
        player.closeScreen();
        player.clearItemInUse();
        // Also recover mobs left seated by an earlier possession, including after saving/reloading.
        if (body.ridingEntity != null) body.mountEntity(null);
        body.setAttackTarget(null);
        body.getNavigator()
            .clearPathEntity();
        if (body instanceof net.minecraft.entity.passive.EntityHorse horse) horse.setEatingHaystack(false);
        if (body instanceof EntityBat bat) bat.setIsBatHanging(false);
        body.setJumping(false);
        body.moveForward = body.moveStrafing = 0;
        body.motionX = body.motionZ = 0;
        player.motionX = player.motionY = player.motionZ = 0;
        player.fallDistance = 0;
        broadcast(session, body.getEntityId());
        industries.angelic.uraltezauber.UralteZauber.LOG.debug(
            "[Possession] started: caster={} target={}#{} duration={}",
            player.getCommandSenderName(),
            body.getClass()
                .getName(),
            body.getEntityId(),
            duration);
        body.worldObj.playSoundAtEntity(
            body,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.EVOKER_PREPARE_ATTACK, "uraltezauber:dark_aura_start"),
            1,
            1);
        return true;
    }

    /** Puts off the end of {@code player}'s possession of {@code body} to {@code ticks} from now, if it is later. */
    public static void extend(EntityPlayerMP player, EntityLiving body, int ticks) {
        var session = SERVER.get(player);
        if (session != null && session.body == body)
            session.expires = Math.max(session.expires, player.worldObj.getTotalWorldTime() + Math.min(72000, ticks));
    }

    public static void end(EntityPlayerMP player) {
        var session = SERVER.remove(player);
        if (session == null) return;
        industries.angelic.uraltezauber.UralteZauber.LOG.debug(
            "[Possession] ended: caster={} target={} alive={} casterAlive={} sneaking={} ticksRemaining={}",
            player.getCommandSenderName(),
            session.body.getEntityId(),
            session.body.isEntityAlive(),
            player.isEntityAlive(),
            player.isSneaking(),
            session.expires - player.worldObj.getTotalWorldTime());
        var body = session.body;
        BODIES.remove(body);
        if (PossessionInventory.isOpen(player)) player.closeScreen();
        if (session.ticket != null) net.minecraftforge.common.ForgeChunkManager.releaseTicket(session.ticket);
        body.moveForward = body.moveStrafing = 0;
        body.setJumping(false);
        body.setAttackTarget(null);
        body.getNavigator()
            .clearPathEntity();
        player.clearItemInUse();
        player.motionX = player.motionY = player.motionZ = 0;
        player.fallDistance = 0;
        UralteZauberNetwork.sendPossessionMotion(player, body, session.simulatedSequence, session.movement);
        broadcast(session, -1);
        if (!player.isDead && player.playerNetServerHandler != null && player.worldObj == body.worldObj)
            player.playerNetServerHandler
                .setPlayerLocation(player.posX, player.posY, player.posZ, player.rotationYaw, player.rotationPitch);
        if (!body.worldObj.isRemote) body.worldObj.playSoundAtEntity(
            body,
            EtFuturumAssets.soundOrFallback(EtFuturumAssets.ELDER_GUARDIAN_AMBIENT, "mob.ghast.moan"),
            .65F,
            1);
    }

    private static void broadcast(Session session, int body) {
        if (session.player.worldObj instanceof WorldServer)
            UralteZauberNetwork.sendPossessionState(session.player, body);
    }

    public static void receive(World world, int player, int body) {
        var links = CLIENT.computeIfAbsent(world, ignored -> new HashMap<>());
        if (body < 0) links.remove(player);
        else links.put(player, new ClientLink(body, world.getTotalWorldTime()));
    }

    public static boolean active(Entity entity) {
        if (!(entity instanceof EntityPlayer player) || player.worldObj == null) return false;
        if (!player.worldObj.isRemote) return player instanceof EntityPlayerMP mp && SERVER.containsKey(mp);
        return clientBodyId(player.worldObj, player.getEntityId()) >= 0;
    }

    static int clientBodyId(World world, int player) {
        var links = CLIENT.get(world);
        var link = links == null ? null : links.get(player);
        return link != null && world.getTotalWorldTime() - link.received <= 45 ? link.body : -1;
    }

    public static EntityLiving body(EntityPlayer player) {
        if (!active(player)) return null;
        if (!player.worldObj.isRemote) return SERVER.get(player).body;
        var link = CLIENT.get(player.worldObj)
            .get(player.getEntityId());
        var entity = player.worldObj.getEntityByID(link.body);
        return entity instanceof EntityLiving living ? living : null;
    }

    public static EntityPlayer controller(Entity entity) {
        if (entity == null || entity.worldObj == null) return null;
        var session = entity.worldObj.isRemote ? null : BODIES.get(entity);
        if (session != null) return session.player;
        if (entity.worldObj.isRemote) for (Object object : entity.worldObj.playerEntities)
            if (object instanceof EntityPlayer player && body(player) == entity) return player;
        return null;
    }

    public static Object mod() {
        return cpw.mods.fml.common.Loader.instance()
            .getIndexedModList()
            .get("uraltezauber")
            .getMod();
    }

    public static void init() {
        net.minecraftforge.common.ForgeChunkManager.setForcedChunkLoadingCallback(
            mod(),
            (tickets, world) -> tickets.forEach(net.minecraftforge.common.ForgeChunkManager::releaseTicket));
        PossessionInventory.init();
    }

    public static void holdCaster(EntityPlayer player) {
        if (!active(player)) return;
        if (player.isSprinting()) player.setSprinting(false);
        player.motionX = player.motionY = player.motionZ = 0;
        player.moveForward = player.moveStrafing = 0;
        player.setJumping(false);
        player.fallDistance = 0;
        var session = player.worldObj.isRemote ? null : SERVER.get(player);
        if (session != null) {
            player.setPosition(session.x, session.y, session.z);
            player.rotationYaw = player.rotationYawHead = player.renderYawOffset = session.yaw;
            player.rotationPitch = session.pitch;
        }
    }

    public static void input(EntityPlayerMP player, float forward, float strafe, float yaw, float pitch, int flags,
        int sequence) {
        var session = SERVER.get(player);
        if (session == null) return;
        if (sequence <= session.inputSequence) return;
        session.inputSequence = sequence;
        if ((flags & 8) != 0) {
            end(player);
            return;
        }
        if (!player.isEntityAlive() || !session.body.isEntityAlive()
            || player.worldObj != session.body.worldObj
            || PotionParalysis.active(session.body)
            || PotionParalysis.active(player)
            || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(session.body)
            || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(player)) {
            session.forward = session.strafe = 0;
            session.jump = false;
            session.bow.cancel();
            session.inputs.clear();
            return;
        }
        long now = player.worldObj.getTotalWorldTime();
        if ((flags & 16) != 0 && player.openContainer == player.inventoryContainer
            && PossessionInventory.storage(session.body) != null)
            player.openGui(
                mod(),
                1,
                player.worldObj,
                session.body.getEntityId(),
                PossessionInventory.storage(session.body)
                    .getSizeInventory(),
                0);
        // Abilities use the newest button state, but movement preserves every predicted input step.
        session.inputTick = now;
        session.forward = MathHelper.clamp_float(forward, -1, 1);
        session.strafe = MathHelper.clamp_float(strafe, -1, 1);
        session.jump = (flags & 1) != 0;
        session.lookYaw = MathHelper.wrapAngleTo180_float(yaw);
        session.lookPitch = MathHelper.clamp_float(pitch, -90, 90);
        session.inputs.add(
            sequence,
            new PossessionMovement.Input(
                session.forward,
                session.strafe,
                session.lookYaw,
                session.lookPitch,
                session.jump));
        session.body.rotationYaw = session.body.rotationYawHead = session.lookYaw;
        session.body.rotationPitch = session.lookPitch;
        if ((flags & 2) != 0 && (session.meleeTick == Long.MIN_VALUE || now - session.meleeTick >= 10)) {
            session.meleeTick = now;
            PossessionAbilities.primary(player, session.body);
        }
        if (SERVER.get(player) != session) return;
        boolean cancelAbility = (flags & 48) != 0 || player.openContainer != player.inventoryContainer;
        if (PossessionBow.supports(session.body)) {
            float power = session.bow.update(session.body.getHeldItem(), (flags & 4) != 0, cancelAbility, now);
            if (power >= 0) PossessionAbilities.shootBow(player, session.body, power);
        } else if (!cancelAbility && (flags & 4) != 0
            && (session.abilityTick == Long.MIN_VALUE || now - session.abilityTick >= 30)) {
                session.bow.cancel();
                session.abilityTick = now;
                PossessionAbilities.secondary(player, session.body);
            } else {
                session.bow.cancel();
            }
    }

    public static boolean controlAi(EntityLivingBase living) {
        if (!(controller(living) instanceof EntityPlayerMP player)) return false;
        var session = SERVER.get(player);
        boolean stopped = PotionParalysis.active(living) || session.inputTick == Long.MIN_VALUE
            || living.worldObj.getTotalWorldTime() - session.inputTick > 10;
        living.rotationYaw = living.rotationYawHead = session.lookYaw;
        living.rotationPitch = session.lookPitch;
        living.renderYawOffset = living.rotationYaw;
        if (living instanceof net.minecraft.entity.passive.EntityHorse horse) horse.setEatingHaystack(false);
        if (living instanceof EntityBat bat) bat.setIsBatHanging(false);
        applyMovementInput(living, stopped ? 0 : session.forward, stopped ? 0 : session.strafe);
        living.setJumping(false); // Shared prediction/server physics owns jumping, including its cooldown.
        return true;
    }

    static void applyMovementInput(EntityLivingBase living, float forward, float strafe) {
        // EntityLiving's override also writes moveForward. The player's directional input must be applied last.
        living.setAIMoveSpeed(
            (float) living.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue());
        living.moveForward = forward;
        living.moveStrafing = strafe;
    }

    public static boolean flies(Entity entity) {
        return entity instanceof EntityFlying || entity instanceof EntityBlaze || entity instanceof EntityBat;
    }

    /** One bounded controller physics step; virtual horse/flying overrides cannot take control back. */
    public static boolean travel(EntityLivingBase living) {
        var player = controller(living);
        if (player == null) return false;
        if (!living.worldObj.isRemote) {
            var session = SERVER.get(player);
            boolean stopped = session.inputTick == Long.MIN_VALUE
                || living.worldObj.getTotalWorldTime() - session.inputTick > 10
                || PotionParalysis.active(living)
                || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(living)
                || PotionParalysis.active(player)
                || industries.angelic.uraltezauber.common.statue.FrozenEntityState.isFrozen(player);
            if (stopped) {
                session.inputs.clear();
                PossessionMovement.step(
                    living,
                    new PossessionMovement.Input(0, 0, session.lookYaw, session.lookPitch, false),
                    session.movement);
                session.simulatedSequence = session.inputSequence;
            } else {
                // Two steps only when saved tick credit allows catching up a packet batch. No repeated
                // held-input step while waiting for a packet: the predicting client has already done it.
                PossessionInputBuffer.Frame frame;
                while ((frame = session.inputs.poll(living.worldObj.getTotalWorldTime())) != null) {
                    PossessionMovement.step(living, frame.input(), session.movement);
                    session.simulatedSequence = frame.sequence();
                }
            }
        } else {
            industries.angelic.uraltezauber.UralteZauber.proxy.predictPossessionMovement(living);
        }
        living.prevLimbSwingAmount = living.limbSwingAmount;
        double dx = living.posX - living.prevPosX, dz = living.posZ - living.prevPosZ;
        living.limbSwingAmount += (Math.min(1, Math.sqrt(dx * dx + dz * dz) * 4) - living.limbSwingAmount) * .4F;
        living.limbSwing += living.limbSwingAmount;
        return true;
    }

    /** Called after native armour, absorption and damage hooks have changed the body's actual health. */
    public static void damaged(EntityLivingBase body, float healthBefore) {
        if (!(controller(body) instanceof EntityPlayerMP player)) return;
        var session = SERVER.get(player);
        float loss = Math.max(0, healthBefore - body.getHealth());
        if (loss > 0 && !player.capabilities.isCreativeMode)
            player.setHealth(sharedHealth(player.getHealth(), loss, session.critical));
        // Never sever the link before LivingDeathEvent: a fatal hit must kill the caster as well.
    }

    public static float sharedHealth(float health, float bodyDamage, float critical) {
        return Math.max(critical, health - Math.max(0, bodyDamage) * .5F);
    }

    @SubscribeEvent
    public void interact(PlayerInteractEvent event) {
        if (active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void interact(EntityInteractEvent event) {
        if (active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void attack(AttackEntityEvent event) {
        if (active(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void tracking(StartTracking event) {
        if (!(event.entityPlayer instanceof EntityPlayerMP observer)) return;
        for (var session : SERVER.values())
            if (session.body == event.target || session.player == event.target) UralteZauberNetwork
                .sendPossessionStateTo(observer, session.player.getEntityId(), session.body.getEntityId());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void died(net.minecraftforge.event.entity.living.LivingDeathEvent event) {
        if (event.entityLiving instanceof EntityPlayerMP player) end(player);
        else if (controller(event.entityLiving) instanceof EntityPlayerMP player) killController(player, event.source);
    }

    private static void killController(EntityPlayerMP player, DamageSource source) {
        end(player);
        if (!player.isEntityAlive()) return;
        player.setHealth(0);
        player.onDeath(source);
    }

    @SubscribeEvent
    public void retarget(net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent event) {
        if (event.target == null || !(event.entityLiving instanceof EntityLiving attacker)) return;
        if (controller(attacker) != null) attacker.setAttackTarget(null);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (var session : SERVER.values()
            .toArray(new Session[0])) {
            var player = session.player;
            var body = session.body;
            long now = player.worldObj.getTotalWorldTime();
            if (session.inputTick == Long.MIN_VALUE || now - session.inputTick > 10) session.bow.cancel();
            if (!body.isEntityAlive()) {
                killController(player, DamageSource.magic);
                continue;
            }
            if (!player.isEntityAlive() || player.worldObj != body.worldObj
                || player.isSneaking()
                || now >= session.expires
                || !SpellProtections.canMove(OwnerIdentity.of(player), body)) {
                end(player);
                continue;
            }
            holdCaster(player);
            if (body.ridingEntity != null) body.mountEntity(null);
            // Movement packets are blocked, including their vanilla onUpdateEntity call. Keep survival, potions,
            // health synchronization and the abandoned body's normal tick running exactly once per server tick.
            player.onUpdateEntity();
            if (SERVER.get(player) != session) continue;
            if (player.worldObj instanceof WorldServer world) world.getPlayerManager()
                .updatePlayerPertinentChunks(player);
            if (now % 20 == 0) broadcast(session, body.getEntityId());
            UralteZauberNetwork.sendPossessionMotion(player, body, session.simulatedSequence, session.movement);
        }
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP player) end(player);
    }

    @SubscribeEvent
    public void changedWorld(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP player) end(player);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        if (event.world.isRemote) CLIENT.remove(event.world);
        else for (var session : SERVER.values()
            .toArray(new Session[0]))
            if (session.body.worldObj == event.world || session.player.worldObj == event.world) end(session.player);
    }

    private Possession() {}
}
