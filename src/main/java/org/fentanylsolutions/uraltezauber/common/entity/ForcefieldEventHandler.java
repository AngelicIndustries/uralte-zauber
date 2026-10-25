package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** Boundary checks use one field snapshot per event, never one world query per explosion block. */
public final class ForcefieldEventHandler {

    public static final ForcefieldEventHandler INSTANCE = new ForcefieldEventHandler();

    private static List<EntityForcefield> fields(World world) {
        List<EntityForcefield> result = new ArrayList<>();
        for (Object loaded : world.loadedEntityList)
            if (loaded instanceof EntityForcefield field && !field.isDead) result.add(field);
        return result;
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
        if (crosses(blocking, center(event.source.getEntity()), center(event.entityLiving))) event.setCanceled(true);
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
        event.getAffectedEntities()
            .removeIf(entity -> crosses(fields, source, center(entity)));
        event.getAffectedBlocks()
            .removeIf(
                pos -> crosses(
                    fields,
                    source,
                    Vec3.createVectorHelper(pos.chunkPosX + 0.5, pos.chunkPosY + 0.5, pos.chunkPosZ + 0.5)));
    }

    private ForcefieldEventHandler() {}
}
