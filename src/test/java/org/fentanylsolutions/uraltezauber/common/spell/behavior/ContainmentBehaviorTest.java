package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionContainment;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class ContainmentBehaviorTest {

    @Test
    public void ownDispenserCanContainItsOwnerWithoutEnablingFriendlyFire() {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        var previous = ModPotions.containment;
        boolean friendlyFire = GameplayConfig.allowFriendlyFire;
        try {
            GameplayConfig.allowFriendlyFire = false;
            ModPotions.containment = new PotionContainment(id);
            var world = new SpellTestWorld();
            var target = new EntityPig(world);
            target.setPosition(2, 64, 0);
            var data = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
                .load(new java.io.File("build/no-containment-overrides"));
            var profile = ResolvedSpellProfile.resolve(data.require(SpellIds.CONTAINMENT), SpellModifiers.empty());
            var behavior = new ContainmentBehavior();
            // Ordinary entity self-targeting still obeys the existing friendly-fire policy.
            behavior.onEntityHit(new SpellCastContext(target, profile, SpellCastSource.NPC), null, target);
            assertFalse(target.isPotionActive(id));
            // Match the persisted dispenser UUID, without requiring a loaded owner reference.
            var origin = SpellCastOrigin
                .dispenser(world, 0, 64, 0, ForgeDirection.EAST, OwnerIdentity.of(target.getUniqueID()));
            behavior.onEntityHit(new SpellCastContext(origin, profile, SpellCastSource.DISPENSER), null, target);
            assertTrue(target.isPotionActive(id));
            assertNotNull(PotionContainment.anchor(target));
            assertEquals(
                400,
                target.getActivePotionEffect(ModPotions.containment)
                    .getDuration());
        } finally {
            ModPotions.containment = previous;
            Potion.potionTypes[id] = null;
            GameplayConfig.allowFriendlyFire = friendlyFire;
        }
    }
}
