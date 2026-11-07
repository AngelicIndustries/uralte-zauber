package org.fentanylsolutions.uraltezauber.api.artefact;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class ArtefactAccessTest {

    @Test
    public void officialActiveLimitsIgnoreLaterExtraSlotsAndDisabledArtefacts() {
        ItemStack firstRing = stack(ArtefactType.RING, true);
        // Identical equipped rings remain separate active copies, up to the two-ring limit.
        ItemStack secondRing = new ItemStack(firstRing.getItem());
        ItemStack extraRing = new ItemStack(firstRing.getItem());
        ItemStack disabledCharm = stack(ArtefactType.CHARM, false);
        ItemStack activeCharm = stack(ArtefactType.CHARM, true);
        ItemStack extraCharm = stack(ArtefactType.CHARM, true);
        ItemStack amulet = stack(ArtefactType.AMULET, true);
        ItemStack extraAmulet = stack(ArtefactType.AMULET, true);

        List<ItemStack> active = ArtefactAccess.limitActiveStacks(
            Arrays
                .asList(firstRing, secondRing, extraRing, disabledCharm, activeCharm, extraCharm, amulet, extraAmulet));

        assertEquals(Arrays.asList(firstRing, secondRing, activeCharm, amulet), active);
    }

    @Test
    public void typeFilterOnlyReturnsTheRequestedFamily() {
        ItemStack ring = stack(ArtefactType.RING, true);
        ItemStack charm = stack(ArtefactType.CHARM, true);

        assertEquals(
            java.util.Collections.singletonList(charm),
            ArtefactAccess.limitActiveStacks(Arrays.asList(ring, charm), ArtefactType.CHARM));
    }

    private static ItemStack stack(ArtefactType type, boolean enabled) {
        return new ItemStack(new TestArtefact(type, enabled));
    }

    private static final class TestArtefact extends Item implements ArtefactItem {

        private final ArtefactType type;
        private final boolean enabled;

        private TestArtefact(ArtefactType type, boolean enabled) {
            this.type = type;
            this.enabled = enabled;
        }

        @Override
        public ArtefactType getArtefactType() {
            return type;
        }

        @Override
        public boolean isArtefactEnabled() {
            return enabled;
        }
    }
}
