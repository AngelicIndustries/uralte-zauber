package org.fentanylsolutions.uraltezauber.common.ownership;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import org.fentanylsolutions.uraltezauber.api.ownership.AllianceProvider;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.effect.MindControlEffectHandler;
import org.fentanylsolutions.uraltezauber.common.player.PlayerSpellData;

public final class SpellRelations {

    private static final Map<ResourceLocation, AllianceProvider> PROVIDERS = new LinkedHashMap<>();

    public static synchronized void registerProvider(ResourceLocation id, AllianceProvider provider) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(provider, "provider");
        if (PROVIDERS.putIfAbsent(id, provider) != null) {
            throw new IllegalArgumentException("Duplicate alliance provider: " + id);
        }
    }

    public static boolean isAllied(Entity owner, Entity target) {
        return isAllied(SpellOwnership.resolve(owner), SpellOwnership.resolve(target));
    }

    public static boolean isAllied(OwnerIdentity owner, OwnerIdentity target) {
        return isAllied(owner, target, true);
    }

    private static boolean isAllied(OwnerIdentity owner, OwnerIdentity target, boolean includeMindControl) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(target, "target");
        if (owner.equals(target)) {
            return true;
        }

        Entity ownerEntity = owner.getEntity();
        Entity targetEntity = target.getEntity();
        if (ownerEntity instanceof EntityLivingBase ownerLiving && targetEntity instanceof EntityLivingBase targetLiving
            && ownerLiving.isOnSameTeam(targetLiving)) {
            return true;
        }
        if (ownerEntity instanceof EntityPlayer ownerPlayer) {
            PlayerSpellData ownerData = PlayerSpellData.get(ownerPlayer);
            if (ownerData != null && ownerData.isAllied(target.getId())) {
                return true;
            }
        }
        if (includeMindControl && targetEntity instanceof EntityLivingBase targetLiving) {
            OwnerIdentity controller = MindControlEffectHandler.getControllerIdentity(targetLiving);
            if (controller != null && (owner.equals(controller) || isAllied(owner, controller, false))) {
                return true;
            }
        }

        AllianceProvider[] providers;
        synchronized (SpellRelations.class) {
            providers = PROVIDERS.values()
                .toArray(new AllianceProvider[0]);
        }
        for (AllianceProvider provider : providers) {
            if (provider.isAllied(owner, target)) {
                return true;
            }
        }
        return false;
    }

    private SpellRelations() {}
}
