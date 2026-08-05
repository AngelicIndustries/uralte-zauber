package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData;
import org.fentanylsolutions.uraltezauber.common.world.ActiveConstructData.ConstructType;

/** Coordinates active construct leases with the entities currently loaded. */
public final class ActiveConstructs {

    public static void activate(EntityMagicConstruct construct, ConstructType type) {
        Objects.requireNonNull(construct, "construct");
        World world = Objects.requireNonNull(construct.worldObj, "construct world");
        if (world.isRemote) {
            throw new IllegalArgumentException("Cannot activate a construct on the client");
        }
        UUID ownerId = construct.getSpellOwnerId();
        UUID constructId = construct.getUniqueID();
        ActiveConstructData.get(world)
            .activate(type, ownerId, constructId);

        dismissReplacedInWorld(world, type, ownerId, constructId);
        for (WorldServer loadedWorld : DimensionManager.getWorlds()) {
            if (loadedWorld != null && loadedWorld != world) {
                dismissReplacedInWorld(loadedWorld, type, ownerId, constructId);
            }
        }
    }

    public static boolean claimOrValidate(EntityMagicConstruct construct, ConstructType type) {
        return ActiveConstructData.get(construct.worldObj)
            .claimOrValidate(type, construct.getSpellOwnerId(), construct.getUniqueID());
    }

    public static void release(EntityMagicConstruct construct, ConstructType type) {
        ActiveConstructData.get(construct.worldObj)
            .clearIfActive(type, construct.getSpellOwnerId(), construct.getUniqueID());
    }

    public static boolean hasForeignOverlap(List<? extends EntityMagicConstruct> overlaps, UUID ownerId) {
        Objects.requireNonNull(overlaps, "overlaps");
        Objects.requireNonNull(ownerId, "ownerId");
        for (EntityMagicConstruct overlap : overlaps) {
            if (!overlap.isDead && !ownerId.equals(overlap.getSpellOwnerId())) {
                return true;
            }
        }
        return false;
    }

    private static void dismissReplacedInWorld(World world, ConstructType type, UUID ownerId, UUID activeId) {
        dismissReplaced(new ArrayList<>(world.loadedEntityList), type, ownerId, activeId);
    }

    static int dismissReplaced(Iterable<?> loadedEntities, ConstructType type, UUID ownerId, UUID activeId) {
        Objects.requireNonNull(loadedEntities, "loadedEntities");
        int dismissed = 0;
        for (Object loaded : loadedEntities) {
            if (!(loaded instanceof EntityMagicConstruct construct) || construct.isDead
                || !matches(type, construct)
                || !ownerId.equals(construct.getSpellOwnerId())
                || activeId.equals(construct.getUniqueID())) {
                continue;
            }
            construct.despawn();
            dismissed++;
        }
        return dismissed;
    }

    private static boolean matches(ConstructType type, EntityMagicConstruct construct) {
        return switch (type) {
            case POCKET_FURNACE -> construct instanceof EntityPocketFurnace;
            case POCKET_WORKBENCH -> construct instanceof EntityPocketWorkbench;
        };
    }

    private ActiveConstructs() {}
}
