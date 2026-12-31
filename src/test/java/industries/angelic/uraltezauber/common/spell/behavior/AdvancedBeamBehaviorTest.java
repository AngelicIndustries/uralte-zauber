package industries.angelic.uraltezauber.common.spell.behavior;

import static org.junit.Assert.*;

import java.io.File;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.api.spell.casting.ContinuousSpellCastContext;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastOrigin;
import industries.angelic.uraltezauber.api.spell.casting.SpellCastSource;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.common.spell.BuiltInSpellProperties;
import industries.angelic.uraltezauber.common.spell.SpellDataLoader;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;

public class AdvancedBeamBehaviorTest {

    @Test
    public void guardianDrainLeavesTheNextDrowningTickIntact() {
        var world = new SpellTestWorld();
        var target = new EntityPig(world) {

            @Override
            public boolean isEntityInsideOpaqueBlock() {
                return false;
            }

            @Override
            public boolean isWet() {
                return true;
            }

            @Override
            public boolean handleWaterMovement() {
                return true;
            }

            @Override
            public boolean handleLavaMovement() {
                return false;
            }

            @Override
            public boolean isInsideOfMaterial(net.minecraft.block.material.Material material) {
                return material == net.minecraft.block.material.Material.water;
            }

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                if (source == net.minecraft.util.DamageSource.drown) setHealth(getHealth() - amount);
                return true;
            }
        };
        target.setAir(30);
        float health = target.getHealth();
        new AdvancedBeamBehavior(true).apply(context(world, true, 1), target);
        target.onEntityUpdate();
        assertEquals(0, target.getAir());
        assertEquals(health - 2, target.getHealth(), .001);
    }

    @Test
    public void guardianHitsImmediatelyButRecastingCannotResetDamageOrAirInterval() {
        var world = new SpellTestWorld();
        var target = new EntityPig(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                return true;
            }
        };
        target.setAir(300);
        var behavior = new AdvancedBeamBehavior(true);
        var start = context(world, true, 1);
        float health = target.getHealth();
        behavior.apply(start, target);
        for (int cast = 0; cast < 20; cast++) behavior.apply(start, target);
        assertEquals(health - 5, target.getHealth(), .001);
        assertEquals(230, target.getAir());
        world.setTotalWorldTime(49);
        behavior.apply(start, target);
        assertEquals(health - 5, target.getHealth(), .001);
        assertEquals(230, target.getAir());
        var otherTarget = new EntityPig(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                return true;
            }
        };
        behavior.apply(start, otherTarget);
        assertEquals(otherTarget.getMaxHealth(), otherTarget.getHealth(), 0);
        behavior.apply(context(world, true, 1), otherTarget);
        assertEquals(otherTarget.getMaxHealth() - 5, otherTarget.getHealth(), .001);
        target.addPotionEffect(new PotionEffect(Potion.waterBreathing.id, 100));
        world.setTotalWorldTime(50);
        // The next hit follows elapsed world time, even halfway into a restarted channel.
        behavior
            .apply(new ContinuousSpellCastContext(start.getOrigin(), start.getProfile(), start.getSource(), 7), target);
        assertEquals(health - 10, target.getHealth(), .001);
        assertEquals(230, target.getAir());
    }

    @Test
    public void purificationBlindsAndDoublesItsUndeadDamageWithoutKnockback() {
        var world = new SpellTestWorld();
        var target = new EntityZombie(world) {

            @Override
            public boolean attackEntityFrom(net.minecraft.util.DamageSource source, float amount) {
                setHealth(getHealth() - amount);
                motionX = motionY = motionZ = 1;
                return true;
            }
        };
        target.motionX = .1;
        target.motionY = .2;
        target.motionZ = .3;
        float before = target.getHealth();
        var behavior = new AdvancedBeamBehavior(false);
        behavior.apply(context(world, false, 1), target);
        assertEquals(before, target.getHealth(), 0);
        behavior.apply(context(world, false, 10), target);
        assertEquals(before - 4, target.getHealth(), .001);
        assertEquals(
            60,
            target.getActivePotionEffect(Potion.blindness)
                .getDuration());
        assertEquals(.1, target.motionX, 0);
        assertEquals(.2, target.motionY, 0);
        assertEquals(.3, target.motionZ, 0);
    }

    private static ContinuousSpellCastContext context(SpellTestWorld world, boolean guardian, int tick) {
        var snapshot = new SpellDataLoader(
            AdvancedBeamBehaviorTest.class.getClassLoader(),
            BuiltInSpellProperties.createRegistry()).load(new File("build/nonexistent-beam-overrides"));
        var owner = new EntityPig(world);
        var definition = snapshot.require(guardian ? SpellIds.GUARDIAN_BEAM : SpellIds.RAY_OF_PURIFICATION);
        return new ContinuousSpellCastContext(
            SpellCastOrigin.entity(owner, OwnerIdentity.of(owner)),
            industries.angelic.uraltezauber.api.spell.ResolvedSpellProfile.resolve(definition, SpellModifiers.empty()),
            SpellCastSource.WAND,
            tick);
    }
}
