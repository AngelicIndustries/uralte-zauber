package org.fentanylsolutions.uraltezauber.api.artefact;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

public class ArtefactAccessTest {

    @Test
    public void everyEquippedSlotCountsButDisabledArtefactsDoNot() {
        ItemStack firstRing = stack(ArtefactType.RING, true);
        // Identical equipped rings remain separate active copies, however many ring slots there are
        ItemStack secondRing = new ItemStack(firstRing.getItem());
        ItemStack thirdRing = new ItemStack(firstRing.getItem());
        ItemStack disabledCharm = stack(ArtefactType.CHARM, false);
        ItemStack firstCharm = stack(ArtefactType.CHARM, true);
        ItemStack secondCharm = stack(ArtefactType.CHARM, true);
        ItemStack firstAmulet = stack(ArtefactType.AMULET, true);
        ItemStack secondAmulet = stack(ArtefactType.AMULET, true);

        List<ItemStack> active = ArtefactAccess.activeStacks(
            Arrays.asList(
                firstRing,
                secondRing,
                thirdRing,
                disabledCharm,
                firstCharm,
                secondCharm,
                null,
                firstAmulet,
                secondAmulet));

        assertEquals(
            Arrays.asList(firstRing, secondRing, thirdRing, firstCharm, secondCharm, firstAmulet, secondAmulet),
            active);
    }

    @Test
    public void typeFilterOnlyReturnsTheRequestedFamily() {
        ItemStack ring = stack(ArtefactType.RING, true);
        ItemStack charm = stack(ArtefactType.CHARM, true);

        assertEquals(
            java.util.Collections.singletonList(charm),
            ArtefactAccess.activeStacks(Arrays.asList(ring, charm), ArtefactType.CHARM));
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
