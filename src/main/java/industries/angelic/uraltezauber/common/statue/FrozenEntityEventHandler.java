package industries.angelic.uraltezauber.common.statue;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;

/** Server-authoritative stasis, invulnerability, hit-to-thaw, and tracking sync. */
public final class FrozenEntityEventHandler {

    public static final FrozenEntityEventHandler INSTANCE = new FrozenEntityEventHandler();

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingUpdate(LivingUpdateEvent event) {
        if (holdStill(event.entityLiving)) event.setCanceled(true);
    }

    /**
     * Runs a statue's tick in place of its own: locks it to its pose, keeps its frost, thaws it when its time is up.
     * Returns whether the entity's own update must be skipped. The world calls this instead of {@code onUpdate}, so
     * what a mob's override does after {@code super.onUpdate()} (a fiery mutant zombie's flames, an animation clock)
     * stops too; {@link #onLivingUpdate} still catches entities updated by other means, and players.
     */
    public static boolean holdStill(EntityLivingBase entity) {
        EntityLivingBase owner = MultipartEntitySupport.resolveLivingOwner(entity);
        NBTTagCompound state = FrozenEntityState.validState(owner);
        if (state == null) {
            return false;
        }
        if (FrozenEntityState.hasExpired(owner, state)) {
            if (!owner.worldObj.isRemote) {
                FrozenEntityState.thaw(owner, FrozenEntityState.isBossFreeze(state));
                return false;
            }
            if (owner == entity) {
                FrozenEntityState.lock(owner, state);
            } else {
                MultipartEntitySupport.lockCapturedPart(entity);
            }
            return true;
        }
        if (owner != entity) {
            MultipartEntitySupport.lockCapturedPart(entity);
            return true;
        }
        FrozenEntityState.maintainFrozenEffects(owner, state);
        state = FrozenEntityState.validState(owner);
        if (state == null) {
            return false;
        }
        FrozenEntityState.lock(owner, state);
        return true;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerAttack(AttackEntityEvent event) {
        if (FrozenEntityState.isFrozen(event.entityPlayer)) {
            event.setCanceled(true);
            return;
        }
        EntityLivingBase target = MultipartEntitySupport.resolveLivingOwner(event.target);
        if (target == null || !FrozenEntityState.isFrozen(target)) {
            return;
        }
        event.setCanceled(true);
        if (!event.entityPlayer.worldObj.isRemote) {
            FrozenEntityState.hit(target, event.target);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onLivingAttack(LivingAttackEvent event) {
        Entity sourceEntity = event.source == null ? null : event.source.getEntity();
        EntityLivingBase sourceOwner = MultipartEntitySupport.resolveLivingOwner(sourceEntity);
        if (sourceOwner != null && FrozenEntityState.isFrozen(sourceOwner)) {
            event.setCanceled(true);
            return;
        }

        EntityLivingBase target = MultipartEntitySupport.resolveLivingOwner(event.entityLiving);
        if (target == null || !FrozenEntityState.isFrozen(target)) {
            return;
        }
        event.setCanceled(true);
        if (!event.entityLiving.worldObj.isRemote && sourceEntity instanceof EntityLivingBase) {
            FrozenEntityState.hit(target, event.entityLiving);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (FrozenEntityState.isFrozen(event.entityPlayer)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onEntityInteract(EntityInteractEvent event) {
        if (FrozenEntityState.isFrozen(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onItemUse(PlayerUseItemEvent.Start event) {
        if (FrozenEntityState.isFrozen(event.entityPlayer)) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBreak(BlockEvent.BreakEvent event) {
        if (FrozenEntityState.isFrozen(event.getPlayer())) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        NBTTagCompound state = FrozenEntityState.validState(event.player);
        if (state != null && !FrozenEntityState.hasExpired(event.player, state)) {
            FrozenEntityState.lock(event.player, state);
        }
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            MultipartEntitySupport.lockFrozenEntities(event.world);
        }
    }

    @SubscribeEvent
    public void onStartTracking(StartTracking event) {
        if (event.entityPlayer instanceof EntityPlayerMP player && event.target instanceof EntityLivingBase target
            && FrozenEntityState.isFrozen(target)) {
            UralteZauberNetwork.syncFrozenEntityTo(target, player);
        }
    }

    private FrozenEntityEventHandler() {}
}
