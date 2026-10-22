package org.fentanylsolutions.uraltezauber.common.entity;

import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;

/** Ephemeral ownership source for a native explosion. Never spawned, tracked, rendered or saved. */
public final class EntitySpellExplosion extends EntityMagicConstruct {

    private EntitySpellExplosion(World world, OwnerIdentity owner, double x, double y, double z) {
        super(world);
        initializeConstruct(owner, 0);
        setPosition(x, y, z);
    }

    public static void explode(OwnerIdentity owner, World world, double x, double y, double z, float strength) {
        if (world.isRemote) return;
        EntitySpellExplosion source = new EntitySpellExplosion(world, owner, x, y, z);
        // WorldServer broadcasts the usual sound, particles and knockback. The shared explosion handler
        // removes allies/protected entities; neither blocks nor fires are created by this artefact.
        world.newExplosion(source, x, y, z, strength, false, false);
        source.setDead();
    }
}
