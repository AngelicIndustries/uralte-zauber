package org.fentanylsolutions.uraltezauber.common.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.casting.ArtefactWandCasting;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.entity.EntityShield;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.GlideMovement;
import org.fentanylsolutions.uraltezauber.common.spell.GlideStats;
import org.fentanylsolutions.uraltezauber.common.spell.Possession;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.common.spell.behavior.ShieldBehavior;
import org.fentanylsolutions.uraltezauber.common.statue.FrozenEntityState;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Bounded automatic sessions; never hijacks item-use state or a manual cast. */
public final class AmuletCasting {

    public static final AmuletCasting INSTANCE = new AmuletCasting();
    private final Map<EntityPlayerMP, State> states = new WeakHashMap<>();

    private static final class State {

        boolean fallRolled;
        int glideTicks, shieldTicks;
        ResolvedSpellProfile glide;
        ArtefactWandCasting.Prepared shield;
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.player instanceof EntityPlayerMP player)) return;
        boolean windfeather = ArtefactAccess.isActive(player, ModItems.AMULET_GLIDE);
        boolean hyeleth = ArtefactAccess.isActive(player, ModItems.AMULET_AUTO_SHIELD);
        State state = states.get(player);
        if (state == null && !windfeather && !hyeleth) return;
        if (state == null) {
            state = new State();
            states.put(player, state);
        }
        var data = PlayerSpellData.get(player);
        boolean busy = data != null && data.getActiveSpell() != null || player.isUsingItem() && SpellCasting
            .usesHeldWandLifecycle(org.fentanylsolutions.uraltezauber.common.casting.ItemsInUse.of(player));
        boolean unable = !player.isEntityAlive() || FrozenEntityState.isFrozen(player) || Possession.active(player);
        if (unable || busy) {
            stopGlide(player, state);
            stopShield(player, state);
            return;
        }
        boolean landed = player.onGround || player.isInWater() || player.isRiding() || player.capabilities.isFlying;
        if (landed) state.fallRolled = false;
        if (!windfeather || landed) stopGlide(player, state);
        else if (state.glide == null && !state.fallRolled && player.fallDistance > 3) {
            state.fallRolled = true;
            if (player.getRNG()
                .nextFloat() < .5F) startGlide(player, state);
        }
        if (state.glide != null) {
            var tick = new SpellCastEvent.Tick(
                SpellCastSource.OTHER,
                state.glide.getDefinition(),
                player,
                state.glide.getModifiers(),
                state.glideTicks);
            if (state.glideTicks >= 600 || !SpellCastSource.WAND.isEnabledFor(state.glide.getDefinition())
                || MinecraftForge.EVENT_BUS.post(tick)) stopGlide(player, state);
            else {
                GlideMovement.apply(player, GlideStats.resolve(state.glide));
                if (state.glideTicks++ % 40 == 0)
                    UralteZauberNetwork.sendContinuousCastState(player, SpellIds.GLIDE, true);
            }
        }
        if (!hyeleth) stopShield(player, state);
        else if (state.shield == null && incomingProjectile(player)) {
            state.shield = ArtefactWandCasting.prepare(player, ArtefactWandCasting.find(player, SpellIds.SHIELD));
            state.shieldTicks = 0;
        }
        if (state.shield != null) tickShield(player, state);
        if (!windfeather && !hyeleth) states.remove(player);
    }

    private void startGlide(EntityPlayerMP player, State state) {
        var definition = SpellDataManager.current()
            .get(SpellIds.GLIDE);
        if (definition == null || !SpellCastSource.WAND.isEnabledFor(definition)) return;
        var pre = new SpellCastEvent.Pre(SpellCastSource.OTHER, definition, player, SpellModifiers.empty());
        if (MinecraftForge.EVENT_BUS.post(pre)) return;
        // Free Glide uses its base movement on both sides, not the selected wand's upgrades.
        state.glide = ResolvedSpellProfile.resolve(definition, SpellModifiers.empty());
        if (!GlideStats.resolve(state.glide)
            .isSupported()) {
            state.glide = null;
            return;
        }
        state.glideTicks = 0;
        MinecraftForge.EVENT_BUS
            .post(new SpellCastEvent.Post(SpellCastSource.OTHER, definition, player, SpellModifiers.empty()));
    }

    private void tickShield(EntityPlayerMP player, State state) {
        var cast = state.shield;
        var profile = cast.profile();
        var tick = new SpellCastEvent.Tick(
            SpellCastSource.WAND,
            profile.getDefinition(),
            player,
            profile.getModifiers(),
            state.shieldTicks);
        if (state.shieldTicks >= 60 || !ArtefactWandCasting.carriedWands(player)
            .contains(cast.stack())
            || !SpellCastSource.WAND.isEnabledFor(profile.getDefinition())
            || !org.fentanylsolutions.uraltezauber.api.wand.WandData.getSpells(
                cast.stack(),
                cast.wand()
                    .getSpellSlotCount(cast.stack()))
                .contains(SpellIds.SHIELD)
            || MinecraftForge.EVENT_BUS.post(tick)) {
            stopShield(player, state);
            return;
        }
        int cost = SpellCasting.distributedManaCost(profile.getManaCost(), state.shieldTicks);
        if (!cast.pay(player, cost)) {
            stopShield(player, state);
            return;
        }
        if (!ShieldBehavior.maintainShield(
            player,
            profile.getDefinition()
                .getBaseProperties()
                .require(BuiltInSpellProperties.EFFECT_STRENGTH),
            2)) {
            cast.refund(player, cost);
            stopShield(player, state);
            return;
        }
        if (state.shieldTicks == 0) cast.complete(player, true);
        if (cost > 0) {
            player.inventory.markDirty();
            player.inventoryContainer.detectAndSendChanges();
        }
        if (state.shieldTicks++ % 40 == 0) UralteZauberNetwork.sendContinuousCastState(player, SpellIds.SHIELD, true);
    }

    static boolean isIncoming(Vec3 look, Vec3 offset, Vec3 velocity) {
        double distance = offset.lengthVector(), speed = velocity.lengthVector();
        if (distance <= 1.0E-6 || distance > 5 || speed <= 1.0E-6) return false;
        return look.dotProduct(offset) / distance > Math.cos(Math.PI * .4)
            && -offset.dotProduct(velocity) / (distance * speed) > Math.cos(Math.PI * .2);
    }

    private boolean incomingProjectile(EntityPlayerMP player) {
        Vec3 look = player.getLookVec();
        for (Object value : player.worldObj
            .getEntitiesWithinAABBExcludingEntity(player, player.boundingBox.expand(5, 5, 5))) {
            Entity entity = (Entity) value;
            if (entity.isDead
                || !(entity instanceof IProjectile || entity instanceof net.minecraft.entity.projectile.EntityFireball))
                continue;
            if (isIncoming(
                look,
                Vec3.createVectorHelper(
                    entity.posX - player.posX,
                    entity.posY - player.boundingBox.minY - player.height / 2,
                    entity.posZ - player.posZ),
                Vec3.createVectorHelper(entity.motionX, entity.motionY, entity.motionZ))) return true;
        }
        return false;
    }

    private void stopGlide(EntityPlayerMP player, State state) {
        if (state.glide == null) return;
        MinecraftForge.EVENT_BUS.post(
            new SpellCastEvent.Finish(
                SpellCastSource.OTHER,
                state.glide.getDefinition(),
                player,
                state.glide.getModifiers(),
                state.glideTicks));
        var data = PlayerSpellData.get(player);
        if (data == null || !SpellIds.GLIDE.equals(data.getActiveSpell()))
            UralteZauberNetwork.sendContinuousCastState(player, SpellIds.GLIDE, false);
        state.glide = null;
    }

    private void stopShield(EntityPlayerMP player, State state) {
        if (state.shield == null) return;
        MinecraftForge.EVENT_BUS.post(
            new SpellCastEvent.Finish(
                SpellCastSource.WAND,
                state.shield.profile()
                    .getDefinition(),
                player,
                state.shield.profile()
                    .getModifiers(),
                state.shieldTicks));
        var data = PlayerSpellData.get(player);
        if (data == null || !SpellIds.SHIELD.equals(data.getActiveSpell())) {
            if (data != null && player.worldObj.getEntityByID(data.getActiveShieldId()) instanceof EntityShield shield)
                shield.setDead();
            UralteZauberNetwork.sendContinuousCastState(player, SpellIds.SHIELD, false);
        }
        state.shield = null;
    }

    private void clear(EntityPlayerMP player) {
        State state = states.remove(player);
        if (state != null) {
            stopGlide(player, state);
            stopShield(player, state);
        }
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.player instanceof EntityPlayerMP player) clear(player);
    }

    @SubscribeEvent
    public void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.player instanceof EntityPlayerMP player) clear(player);
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        states.keySet()
            .removeIf(player -> player.worldObj == event.world);
    }

    private AmuletCasting() {}
}
