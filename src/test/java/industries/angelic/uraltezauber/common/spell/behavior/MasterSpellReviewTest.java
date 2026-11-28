package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.BeforeClass;
import org.junit.Test;

import industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile;
import industries.angelic.uraltezauber.api.spell.SpellSnapshot;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

public class MasterSpellReviewTest {

    private static SpellSnapshot spells;

    @BeforeClass
    public static void loadSpells() {
        spells = new SpellDataLoader(
            MasterSpellReviewTest.class.getClassLoader(),
            BuiltInSpellProperties.createRegistry()).load(new File("build/nonexistent-master-review-overrides"));
    }

    @Test
    public void fireBreathHasDoubleRayDamageAndConsumesFifteenManaPerSecond() {
        var breath = ResolvedSpellProfile.resolve(spells.require(SpellIds.FIRE_BREATH), SpellModifiers.empty());
        var ray = ResolvedSpellProfile.resolve(spells.require(SpellIds.FLAME_RAY), SpellModifiers.empty());
        assertEquals(15, breath.getManaCost());
        assertEquals(
            2 * ray.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            breath.scale(BuiltInSpellProperties.DAMAGE, BuiltInSpellModifiers.POTENCY),
            0);
        ItemStack wand = new ItemStack(new Item());
        WandData.setMana(wand, 100, 1, 30);
        for (int tick = 0; tick < 40; tick++) {
            assertTrue(
                WandData.consumeMana(wand, 100, 1, SpellCasting.distributedManaCost(breath.getManaCost(), tick)));
        }
        assertEquals(0, WandData.getMana(wand, 100));
        assertFalse(WandData.consumeMana(wand, 100, 1, SpellCasting.distributedManaCost(breath.getManaCost(), 40)));
    }

    @Test
    public void greaterHealNpcTargetsItselfWithPotencyScaledFourHeartDefault() {
        EntityZombie npc = new EntityZombie(new SpellTestWorld());
        var profile = ResolvedSpellProfile.resolve(
            spells.require(SpellIds.GREATER_HEAL),
            SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
                .build());
        SpellCastContext context = new SpellCastContext(npc, profile, SpellCastSource.NPC);
        assertTrue(new GreaterHealBehavior().supportsCast(context.getOrigin(), SpellCastSource.NPC));
        assertSame(npc, SpellBehaviorTargets.casterOrNearestInOriginBlock(context));
        assertEquals(12, profile.scale(BuiltInSpellProperties.HEALTH, BuiltInSpellModifiers.POTENCY), 0);
        npc.setHealth(npc.getMaxHealth());
        assertFalse(new GreaterHealBehavior().cast(context));
    }
}
