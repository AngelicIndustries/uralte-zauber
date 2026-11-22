package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ConjuredItemDisplayBlocksTest {

    @Test
    public void entriesMatchExactlyOrByTheirBeginning() {
        String[] entries = { "BiblioCraft:BiblioSwordPedestal", " antiquities:shelf* " };
        assertTrue(ConjuredItemEventHandler.matches("BiblioCraft:BiblioSwordPedestal", entries));
        assertFalse(ConjuredItemEventHandler.matches("BiblioCraft:BiblioSwordPedestalX", entries));
        assertTrue(ConjuredItemEventHandler.matches("antiquities:shelf_bop_3", entries));
        assertFalse(ConjuredItemEventHandler.matches("antiquities:jar", entries));
    }
}
