package org.fentanylsolutions.uraltezauber.compat.serverutilities;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

import serverutils.lib.EnumTeamStatus;
import serverutils.lib.data.ForgePlayer;
import serverutils.lib.data.ForgeTeam;
import serverutils.lib.data.TeamType;
import serverutils.lib.data.Universe;

public class ServerUtilitiesCompatTest {

    @Test
    public void followsDirectionalServerUtilitiesAlliancesWithoutCopyingThem() {
        TestUniverse universe = new TestUniverse();
        ForgePlayer owner = universe.addPlayer(UUID.randomUUID(), "owner");
        ForgePlayer target = universe.addPlayer(UUID.randomUUID(), "target");
        ForgeTeam ownerTeam = new ForgeTeam(universe, (short) 10, "owner_team", TeamType.PLAYER);
        ForgeTeam targetTeam = new ForgeTeam(universe, (short) 11, "target_team", TeamType.PLAYER);
        ownerTeam.owner = owner;
        targetTeam.owner = target;
        owner.team = ownerTeam;
        target.team = targetTeam;
        ownerTeam.players.put(target, EnumTeamStatus.ALLY);

        ServerUtilitiesCompat compat = new ServerUtilitiesCompat(() -> universe);

        assertTrue(compat.isAllied(OwnerIdentity.of(owner.getId()), OwnerIdentity.of(target.getId())));
        assertFalse(compat.isAllied(OwnerIdentity.of(target.getId()), OwnerIdentity.of(owner.getId())));
    }

    @Test
    public void teamIntegrationCanBeDisabledBySyncedGameplayConfig() {
        boolean previous = GameplayConfig.respectServerUtilitiesTeams;
        GameplayConfig.respectServerUtilitiesTeams = false;
        try {
            assertFalse(
                new ServerUtilitiesCompat(() -> new TestUniverse())
                    .isAllied(OwnerIdentity.of(UUID.randomUUID()), OwnerIdentity.of(UUID.randomUUID())));
        } finally {
            GameplayConfig.respectServerUtilitiesTeams = previous;
        }
    }

    @Test
    public void interactionIntegrationCanBeDisabledBySyncedGameplayConfig() {
        boolean previous = GameplayConfig.respectServerUtilitiesClaims;
        GameplayConfig.respectServerUtilitiesClaims = false;
        try {
            assertTrue(new ServerUtilitiesCompat(() -> null).canInteract(null, null, 1, 2, 3));
        } finally {
            GameplayConfig.respectServerUtilitiesClaims = previous;
        }
    }

    private static final class TestUniverse extends Universe {

        private final Map<UUID, ForgePlayer> testPlayers = new HashMap<>();

        private TestUniverse() {
            super(null);
        }

        private ForgePlayer addPlayer(UUID id, String name) {
            ForgePlayer player = new ForgePlayer(this, id, name);
            testPlayers.put(id, player);
            return player;
        }

        @Override
        public ForgePlayer getPlayer(UUID id) {
            return testPlayers.get(id);
        }
    }
}
