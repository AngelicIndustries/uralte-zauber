package org.fentanylsolutions.uraltezauber.compat.serverutilities;

import java.util.function.Supplier;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import org.fentanylsolutions.uraltezauber.api.ownership.AllianceProvider;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.protection.BlockInteractionProvider;
import org.fentanylsolutions.uraltezauber.api.protection.SpellProtectionProvider;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import serverutils.data.ClaimedChunks;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.Universe;

public final class ServerUtilitiesCompat
    implements AllianceProvider, SpellProtectionProvider, BlockInteractionProvider {

    private final Supplier<Universe> universeSupplier;

    public ServerUtilitiesCompat() {
        this(Universe::getNullable);
    }

    ServerUtilitiesCompat(Supplier<Universe> universeSupplier) {
        this.universeSupplier = universeSupplier;
    }

    @Override
    public boolean isAllied(OwnerIdentity owner, OwnerIdentity target) {
        if (!GameplayConfig.respectServerUtilitiesTeams) {
            return false;
        }
        Universe universe = universeSupplier.get();
        if (universe == null) {
            return false;
        }
        ForgePlayer ownerPlayer = universe.getPlayer(owner.getId());
        ForgePlayer targetPlayer = universe.getPlayer(target.getId());
        return ownerPlayer != null && targetPlayer != null && ownerPlayer.team.isAlly(targetPlayer);
    }

    @Override
    public boolean canDamage(OwnerIdentity owner, Entity target) {
        if (!GameplayConfig.respectServerUtilitiesClaims) {
            return true;
        }
        EntityPlayer player = resolvePlayerOwner(owner, target.worldObj);
        return player == null ? !isKnownPlayer(owner) : ClaimedChunks.canAttackEntity(player, target);
    }

    @Override
    public boolean canEditBlock(OwnerIdentity owner, World world, int x, int y, int z) {
        if (!GameplayConfig.respectServerUtilitiesClaims) {
            return true;
        }
        EntityPlayer player = resolvePlayerOwner(owner, world);
        if (player == null) {
            return !isKnownPlayer(owner);
        }
        return !ClaimedChunks.blockBlockEditing(player, x, y, z, 0);
    }

    @Override
    public boolean canInteract(EntityPlayer player, World world, int x, int y, int z) {
        if (!GameplayConfig.respectServerUtilitiesClaims) {
            return true;
        }
        return player.worldObj == world && !ClaimedChunks.blockBlockInteractions(player, x, y, z, 0);
    }

    private EntityPlayer resolvePlayerOwner(OwnerIdentity owner, World actionWorld) {
        Entity entity = owner.getEntity();
        if (entity instanceof EntityPlayer player && player.worldObj == actionWorld) {
            return player;
        }
        Universe universe = universeSupplier.get();
        ForgePlayer knownPlayer = universe == null ? null : universe.getPlayer(owner.getId());
        if (knownPlayer == null || !(actionWorld instanceof WorldServer serverWorld)) {
            return null;
        }
        return FakePlayerFactory.get(serverWorld, knownPlayer.getProfile());
    }

    private boolean isKnownPlayer(OwnerIdentity owner) {
        Universe universe = universeSupplier.get();
        return universe != null && universe.getPlayer(owner.getId()) != null;
    }
}
