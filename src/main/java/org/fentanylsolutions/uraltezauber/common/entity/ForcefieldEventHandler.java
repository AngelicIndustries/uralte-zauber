package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import org.fentanylsolutions.uraltezauber.common.magic.MagicForce;
import org.fentanylsolutions.uraltezauber.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Boundary checks use one field snapshot per event, never one world query per explosion block. */
public final class ForcefieldEventHandler {

    public static final ForcefieldEventHandler INSTANCE = new ForcefieldEventHandler();

    /**
     * The last attack a sustained field met for each entity. Players hear of one attack twice, and must not pay for
     * it twice.
     */
    private final Map<EntityLivingBase, MetAttack> metAttacks = new WeakHashMap<>();

    private static List<EntityForcefield> fields(World world) {
        List<EntityForcefield> result = new ArrayList<>();
        for (Object loaded : world.loadedEntityList)
            if (loaded instanceof EntityForcefield field && field.isHolding()) result.add(field);
        return result;
    }

    private static boolean crosses(EntityForcefield field, Vec3 source, Vec3 destination) {
        return field.contains(source.xCoord, source.yCoord, source.zCoord)
            != field.contains(destination.xCoord, destination.yCoord, destination.zCoord);
    }

    static boolean crosses(List<EntityForcefield> fields, Vec3 source, Vec3 destination) {
        for (EntityForcefield field : fields) if (field.contains(source.xCoord, source.yCoord, source.zCoord)
            != field.contains(destination.xCoord, destination.yCoord, destination.zCoord)) return true;
        return false;
    }

    private static Vec3 center(Entity entity) {
        return Vec3.createVectorHelper(entity.posX, entity.boundingBox.minY + entity.height / 2, entity.posZ);
    }

    @SubscribeEvent
    public void onAttack(LivingAttackEvent event) {
        if (event.source == null || event.source.isUnblockable() || event.source.getEntity() == null) return;
        if (event.source.getSourceOfDamage() instanceof EntityForcefield) return;
        List<EntityForcefield> blocking = fields(event.entityLiving.worldObj);
        if (event.source.isProjectile()) blocking.removeIf(field -> field.allowsShooter(event.source.getEntity()));
        Vec3 source = center(event.source.getEntity()), target = center(event.entityLiving);
        long tick = event.entityLiving.worldObj.getTotalWorldTime();
        MetAttack met = metAttacks.get(event.entityLiving);
        if (met != null && met.tick == tick && met.amount == event.ammount && met.source == event.source.getEntity()) {
            if (met.blocked) event.setCanceled(true);
            return;
        }
        boolean blocked = false;
        for (EntityForcefield field : blocking) {
            if (!crosses(field, source, target)) continue;
            if (!field.isSustained()) {
                blocked = true;
                break;
            }
            double covered = field
                .absorb(event.ammount * MagicConfig.forcefield.manaPerDamage, "forcefield attack", source);
            if (covered >= 1) {
                blocked = true;
                break;
            }
            MagicForce.weakenNextHit(event.entityLiving, 1 - covered);
        }
        metAttacks.put(event.entityLiving, new MetAttack(tick, event.ammount, event.source.getEntity(), blocked));
        if (blocked) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR && crosses(
            fields(event.world),
            center(event.entityPlayer),
            Vec3.createVectorHelper(event.x + 0.5, event.y + 0.5, event.z + 0.5))) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onBreak(BlockEvent.BreakEvent event) {
        if (crosses(
            fields(event.world),
            center(event.getPlayer()),
            Vec3.createVectorHelper(event.x + 0.5, event.y + 0.5, event.z + 0.5))) event.setCanceled(true);
    }

    @SubscribeEvent
    public void onEntityInteract(EntityInteractEvent event) {
        if (crosses(fields(event.entityPlayer.worldObj), center(event.entityPlayer), center(event.target)))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public void onExplosion(ExplosionEvent.Detonate event) {
        List<EntityForcefield> fields = fields(event.world);
        if (fields.isEmpty()) return;
        Vec3 source = Vec3
            .createVectorHelper(event.explosion.explosionX, event.explosion.explosionY, event.explosion.explosionZ);
        // A sustained field the blast reaches across either holds, or shatters and softens it for those behind.
        fields.removeIf(field -> {
            if (!field.isSustained()) return false;
            List<Entity> behind = new ArrayList<>();
            for (Entity entity : event.getAffectedEntities())
                if (crosses(field, source, center(entity))) behind.add(entity);
            boolean reachesBlocks = event.getAffectedBlocks()
                .stream()
                .anyMatch(
                    pos -> crosses(
                        field,
                        source,
                        Vec3.createVectorHelper(pos.chunkPosX + 0.5, pos.chunkPosY + 0.5, pos.chunkPosZ + 0.5)));
            if (behind.isEmpty() && !reachesBlocks) return true;
            double covered = field.absorb(
                event.explosion.explosionSize * MagicConfig.forcefield.manaPerExplosionSize,
                "forcefield blast",
                source);
            if (covered >= 1) return false;
            for (Entity entity : behind)
                if (entity instanceof EntityLivingBase living) MagicForce.weakenNextHit(living, 1 - covered);
            return true;
        });
        if (fields.isEmpty()) return;
        event.getAffectedEntities()
            .removeIf(entity -> crosses(fields, source, center(entity)));
        event.getAffectedBlocks()
            .removeIf(
                pos -> crosses(
                    fields,
                    source,
                    Vec3.createVectorHelper(pos.chunkPosX + 0.5, pos.chunkPosY + 0.5, pos.chunkPosZ + 0.5)));
    }

    private static final class MetAttack {

        private final long tick;
        private final float amount;
        private final Entity source;
        private final boolean blocked;

        private MetAttack(long tick, float amount, Entity source, boolean blocked) {
            this.tick = tick;
            this.amount = amount;
            this.source = source;
            this.blocked = blocked;
        }
    }

    private ForcefieldEventHandler() {}
}
