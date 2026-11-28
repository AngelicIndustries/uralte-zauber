package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;
import net.minecraftforge.common.util.ForgeDirection;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.effect.ModPotions;
import industries.angelic.uraltezauber.common.effect.PotionContainment;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.config.GameplayConfig;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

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
