package org.fentanylsolutions.uraltezauber.common.magic;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;

import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;

/**
 * The magic of creatures that are not players: an affinity for each element, 1 unless set. The server keeps it in the
 * creature's own data; the players who see the creature are told it, for what their spells weigh against it.
 */
public final class MobMagic {

    private static final String NBT_KEY = "UralteZauberAffinity";
    private static final int ELEMENTS = MagicElement.values().length;
    /** On the client: what was sensed of the creatures around. */
    private static final Map<Entity, double[]> SENSED = new WeakHashMap<>();

    /** A creature's affinity in an element, or a player's. */
    public static double affinity(EntityLivingBase entity, MagicElement element) {
        if (entity instanceof EntityPlayer player) {
            MagicStats stats = MagicStats.get(player);
            return stats == null ? 1 : stats.effectiveAffinity(element);
        }
        return Math.max(MagicDraw.MIN_AFFINITY, affinities(entity)[element.ordinal()]);
    }

    /** All a creature's affinities, by element. */
    public static double[] affinities(EntityLivingBase entity) {
        if (entity.worldObj != null && entity.worldObj.isRemote) {
            double[] sensed = SENSED.get(entity);
            return sensed == null ? neutral() : sensed.clone();
        }
        double[] values = neutral();
        NBTTagCompound tag = entity.getEntityData()
            .getCompoundTag(NBT_KEY);
        for (MagicElement element : MagicElement.values()) if (tag.hasKey(element.getSerializedName()))
            values[element.ordinal()] = tag.getDouble(element.getSerializedName());
        return values;
    }

    /** Whether any of a creature's affinities was set, so that the players who see it need telling. */
    public static boolean isSet(EntityLivingBase entity) {
        return !entity.getEntityData()
            .getCompoundTag(NBT_KEY)
            .hasNoTags();
    }

    /** Sets a creature's affinity in an element, and tells the players who see it. */
    public static void setAffinity(EntityLivingBase entity, MagicElement element, double value) {
        NBTTagCompound data = entity.getEntityData();
        NBTTagCompound tag = data.getCompoundTag(NBT_KEY);
        tag.setDouble(element.getSerializedName(), Math.max(MagicDraw.MIN_AFFINITY, value));
        data.setTag(NBT_KEY, tag);
        if (entity.worldObj instanceof WorldServer world) for (EntityPlayer viewer : world.getEntityTracker()
            .getTrackingPlayers(entity))
            if (viewer instanceof EntityPlayerMP watcher) UralteZauberNetwork.syncMobMagicTo(entity, watcher);
    }

    /** On the client: takes in what was sensed of a creature. */
    public static void receive(EntityLivingBase entity, double[] affinity) {
        SENSED.put(entity, affinity.clone());
    }

    private static double[] neutral() {
        double[] values = new double[ELEMENTS];
        java.util.Arrays.fill(values, 1);
        return values;
    }

    private MobMagic() {}
}
