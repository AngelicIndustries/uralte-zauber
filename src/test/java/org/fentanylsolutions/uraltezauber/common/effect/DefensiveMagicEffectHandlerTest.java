package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;

import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class DefensiveMagicEffectHandlerTest {

    @Test
    public void jammerUsesStableFifteenTickWindows() {
        int blocked = 0, clear = 0;
        for (long start = 0; start < 15000; start += 15) {
            boolean first = DefensiveMagicEffectHandler.blocksCasting(start, 0);
            if (first) blocked++;
            else clear++;
            for (int tick = 1; tick < 15; tick++)
                assertEquals(first, DefensiveMagicEffectHandler.blocksCasting(start + tick, 0));
        }
        assertTrue(blocked > 350);
        assertTrue(clear > 350);
    }

    @Test
    public void strongerJammerBlocksMoreWindows() {
        int weak = 0, strong = 0;
        for (long tick = 0; tick < 15000; tick += 15) {
            if (DefensiveMagicEffectHandler.blocksCasting(tick, 0)) weak++;
            if (DefensiveMagicEffectHandler.blocksCasting(tick, 3)) strong++;
        }
        assertTrue(strong > weak);
    }

    @Test
    public void transienceBlocksIncomingAndOutgoingDamageButNotVoid() {
        int slot = freePotionSlot();
        var previous = ModPotions.transience;
        try {
            ModPotions.transience = new PotionSynchronizedMagic(slot, false, 0, "transience");
            SpellTestWorld world = new SpellTestWorld();
            EntityZombie ghost = new EntityZombie(world), other = new EntityZombie(world);
            ghost.addPotionEffect(new PotionEffect(slot, 400));
            LivingAttackEvent incoming = attack(ghost, DamageSource.causeMobDamage(other));
            LivingAttackEvent outgoing = attack(other, DamageSource.causeMobDamage(ghost));
            LivingAttackEvent voidDamage = attack(ghost, DamageSource.outOfWorld);
            DefensiveMagicEffectHandler.INSTANCE.onAttack(incoming);
            DefensiveMagicEffectHandler.INSTANCE.onAttack(outgoing);
            DefensiveMagicEffectHandler.INSTANCE.onAttack(voidDamage);
            assertTrue(incoming.isCanceled());
            assertTrue(outgoing.isCanceled());
            assertFalse(voidDamage.isCanceled());
            ghost.removePotionEffect(slot);
            assertFalse(DefensiveMagicEffectHandler.isTransient(ghost));
        } finally {
            ModPotions.transience = previous;
            Potion.potionTypes[slot] = null;
        }
    }

    private static int freePotionSlot() {
        for (int id = 1; id < Potion.potionTypes.length; id++) if (Potion.potionTypes[id] == null) return id;
        throw new AssertionError("No free potion slot");
    }

    private static LivingAttackEvent attack(EntityZombie entity, DamageSource source) {
        // Forge injects isCancelable at launch; plain unit tests do not run its transformer.
        return new LivingAttackEvent(entity, source, 5) {

            @Override
            public boolean isCancelable() {
                return true;
            }
        };
    }
}
