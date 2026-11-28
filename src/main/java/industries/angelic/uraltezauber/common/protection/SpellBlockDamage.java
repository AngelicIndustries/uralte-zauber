package industries.angelic.uraltezauber.common.protection;

import java.util.Objects;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.config.GameplayConfig;

/**
 * Resolves the global block-damage policy for each kind of spell origin.
 */
public final class SpellBlockDamage {

    public static boolean isAllowed(OwnerIdentity owner, World world) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(world, "world");
        Entity entity = owner.getEntity();
        if (entity == null) {
            return GameplayConfig.dispenserBlockDamage;
        }
        if (entity instanceof EntityPlayer player) {
            return player.capabilities.allowEdit && GameplayConfig.playerBlockDamage;
        }
        return world.getGameRules()
            .getGameRuleBooleanValue("mobGriefing");
    }

    private SpellBlockDamage() {}
}
