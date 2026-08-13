package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.monster.EntityZombie;

import org.junit.Test;

public class PotionFireskinTest {

    @Test
    public void ambientParticlesUseBoundingBoxFeetInsteadOfEyeLevelPosition() {
        EntityZombie wearer = new EntityZombie(null);
        wearer.setPosition(4, 64, 8);
        wearer.posY = 65.62;

        assertEquals(wearer.boundingBox.minY, PotionFireskin.ambientParticleY(wearer, 0), 0);
        assertEquals(wearer.boundingBox.minY + wearer.height / 2, PotionFireskin.ambientParticleY(wearer, 0.5), 0.0001);
    }
}
