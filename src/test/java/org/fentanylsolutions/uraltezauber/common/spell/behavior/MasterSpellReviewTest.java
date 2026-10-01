package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.uraltezauber.api.spell.ResolvedSpellProfile;
import org.fentanylsolutions.uraltezauber.api.spell.SpellSnapshot;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.api.wand.WandData;
import org.fentanylsolutions.uraltezauber.common.casting.SpellCasting;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.BeforeClass;
import org.junit.Test;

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
