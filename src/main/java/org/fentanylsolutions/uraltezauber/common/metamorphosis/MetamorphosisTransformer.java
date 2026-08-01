package org.fentanylsolutions.uraltezauber.common.metamorphosis;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.metamorphosis.MetamorphosisForm;

/** Transactional entity replacement and 1.12-compatible state transfer. */
public final class MetamorphosisTransformer {

    public static EntityLivingBase transform(EntityLivingBase source, MetamorphosisForm destination) {
        if (source == null || destination == null
            || source.worldObj == null
            || source.worldObj.isRemote
            || source.isDead) {
            return null;
        }
        World world = source.worldObj;
        double x = source.posX;
        double y = source.posY;
        double z = source.posZ;
        float yaw = source.rotationYaw;
        float pitch = source.rotationPitch;

        NBTTagCompound state = new NBTTagCompound();
        source.writeToNBT(state);
        state.removeTag("UUIDMost");
        state.removeTag("UUIDLeast");

        EntityLivingBase replacement = destination.createEntity(world);
        replacement.readFromNBT(state);
        destination.initialize(replacement);
        replacement.setLocationAndAngles(x, y, z, yaw, pitch);

        if (!world.spawnEntityInWorld(replacement)) {
            replacement.setDead();
            return null;
        }
        source.setDead();
        return replacement;
    }

    private MetamorphosisTransformer() {}
}
