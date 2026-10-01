package org.fentanylsolutions.uraltezauber.common.effect;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.network.play.server.S1DPacketEntityEffect;
import net.minecraft.network.play.server.S1EPacketRemoveEntityEffect;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.WorldServer;

/** Runtime potion synchronization missing from vanilla 1.7 living entities other than players. */
public final class PotionEffectNetworkSync {

    public static void broadcastApplied(Potion potion, EntityLivingBase entity) {
        if (!(entity.worldObj instanceof WorldServer)) {
            return;
        }
        PotionEffect effect = entity.getActivePotionEffect(potion);
        if (effect != null) {
            ((WorldServer) entity.worldObj).getEntityTracker()
                .func_151247_a(entity, new S1DPacketEntityEffect(entity.getEntityId(), effect));
        }
    }

    public static void broadcastRemoved(Potion potion, EntityLivingBase entity, int amplifier) {
        if (entity.worldObj instanceof WorldServer) {
            ((WorldServer) entity.worldObj).getEntityTracker()
                .func_151247_a(
                    entity,
                    new S1EPacketRemoveEntityEffect(entity.getEntityId(), new PotionEffect(potion.id, 0, amplifier)));
        }
    }

    private PotionEffectNetworkSync() {}
}
