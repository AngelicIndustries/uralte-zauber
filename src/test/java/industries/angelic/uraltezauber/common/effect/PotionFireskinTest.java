package industries.angelic.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;

import org.junit.Test;

import industries.angelic.uraltezauber.common.block.ModBlocks;

public class PotionFireskinTest {

    @Test
    public void ambientParticlesUseBoundingBoxFeetInsteadOfEyeLevelPosition() {
        EntityZombie wearer = new EntityZombie(null);
        wearer.setPosition(4, 64, 8);
        wearer.posY = 65.62;

        assertEquals(wearer.boundingBox.minY, PotionFireskin.ambientParticleY(wearer, 0), 0);
        assertEquals(wearer.boundingBox.minY + wearer.height / 2, PotionFireskin.ambientParticleY(wearer, 0.5), 0.0001);
    }

    @Test
    public void meltsBothPermanentAndSpellCreatedCobwebs() {
        assertTrue(PotionFireskin.isSmeltableOnContact(Blocks.web));
        assertTrue(PotionFireskin.isSmeltableOnContact(ModBlocks.VANISHING_COBWEB));
    }
}
