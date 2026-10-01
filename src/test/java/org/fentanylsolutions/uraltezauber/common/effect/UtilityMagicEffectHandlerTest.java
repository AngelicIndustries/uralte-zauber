package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.*;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class UtilityMagicEffectHandlerTest {

    @Test
    public void wardReducesOnlyMagicAndSacrificeConsumesOnOneMagicHit() {
        int slot = freeSlot();
        var oldWard = ModPotions.ward;
        var oldMark = ModPotions.markOfSacrifice;
        try {
            ModPotions.ward = new PotionSynchronizedMagic(slot, false, 0, "ward");
            ModPotions.markOfSacrifice = new PotionSynchronizedMagic(slot + 1, true, 0, "mark_of_sacrifice");
            var target = new EntityPig(new SpellTestWorld());
            target.addPotionEffect(new PotionEffect(slot, 600, 0));
            target.addPotionEffect(new PotionEffect(slot + 1, 200, 0));
            var physical = new LivingHurtEvent(target, DamageSource.generic, 10);
            UtilityMagicEffectHandler.INSTANCE.onHurt(physical);
            assertEquals(10, physical.ammount, 0);
            assertTrue(target.isPotionActive(slot + 1));
            var magic = new LivingHurtEvent(target, DamageSource.magic, 10);
            UtilityMagicEffectHandler.INSTANCE.onHurt(magic);
            assertEquals(12.8, magic.ammount, 0.00001);
            assertFalse(target.isPotionActive(slot + 1));
            var next = new LivingHurtEvent(target, DamageSource.magic, 10);
            UtilityMagicEffectHandler.INSTANCE.onHurt(next);
            assertEquals(8, next.ammount, 0);
            assertEquals(0, UtilityMagicEffectHandler.wardMultiplier(255), 0);
        } finally {
            ModPotions.ward = oldWard;
            ModPotions.markOfSacrifice = oldMark;
            Potion.potionTypes[slot] = null;
            Potion.potionTypes[slot + 1] = null;
        }
    }

    @Test
    public void freshlyMuffledAndPersistedMobsAreHiddenBehindAnObserver() {
        int slot = freeSlot();
        var old = ModPotions.muffle;
        try {
            ModPotions.muffle = new PotionSynchronizedMagic(slot, false, 0, "muffle");
            var world = new SpellTestWorld();
            var observer = new EntityZombie(world);
            var target = new EntityPig(world);
            observer.setPosition(0, 64, 0);
            target.setPosition(0, 64, -5);
            assertFalse(UtilityMagicEffectHandler.hiddenFrom(observer, target));
            target.addPotionEffect(new PotionEffect(slot, 600));
            assertTrue(UtilityMagicEffectHandler.hiddenFrom(observer, target));
            NBTTagCompound tag = new NBTTagCompound();
            target.writeToNBT(tag);
            var restored = new EntityPig(world);
            restored.readFromNBT(tag);
            assertTrue(UtilityMagicEffectHandler.hiddenFrom(observer, restored));
            restored.setPosition(0, 64, 5);
            assertFalse(UtilityMagicEffectHandler.hiddenFrom(observer, restored));
            target.removePotionEffect(slot);
            assertFalse(UtilityMagicEffectHandler.hiddenFrom(observer, target));
            observer.addPotionEffect(new PotionEffect(Potion.blindness.id, 300));
            assertTrue(UtilityMagicEffectHandler.hiddenFrom(observer, target));
            target.setPosition(0, 64, -2);
            assertFalse(UtilityMagicEffectHandler.hiddenFrom(observer, target));
        } finally {
            ModPotions.muffle = old;
            Potion.potionTypes[slot] = null;
        }
    }

    @Test
    public void empowermentMultipliesExistingUpgradesButNotItself() throws Exception {
        int slot = freeSlot();
        var old = ModPotions.empowerment;
        var field = SpellDataManager.class.getDeclaredField("current");
        field.setAccessible(true);
        var oldData = field.get(null);
        try {
            ModPotions.empowerment = new PotionSynchronizedMagic(slot, false, 0, "empowerment");
            var data = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
                .load(new java.io.File("build/no-empower-overrides"));
            field.set(null, data);
            var caster = new EntityPig(new SpellTestWorld());
            caster.addPotionEffect(new PotionEffect(slot, 900, 1));
            var upgrades = SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.POTENCY, 1.5)
                .build();
            var event = new SpellCastEvent.Pre(
                SpellCastSource.NPC,
                data.require(SpellIds.MAGIC_MISSILE),
                caster,
                upgrades);
            UtilityMagicEffectHandler.INSTANCE.onCast(event);
            assertEquals(
                1.95,
                event.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY),
                0.00001);
            var recursive = new SpellCastEvent.Pre(
                SpellCastSource.NPC,
                data.require(SpellIds.EMPOWERING_PRESENCE),
                caster,
                upgrades);
            UtilityMagicEffectHandler.INSTANCE.onCast(recursive);
            assertEquals(
                1.5,
                recursive.getModifiers()
                    .get(BuiltInSpellModifiers.POTENCY),
                0);
        } finally {
            field.set(null, oldData);
            ModPotions.empowerment = old;
            Potion.potionTypes[slot] = null;
        }
    }

    private static int freeSlot() {
        for (int i = 24; i < Potion.potionTypes.length - 1; i++)
            if (Potion.potionTypes[i] == null && Potion.potionTypes[i + 1] == null) return i;
        throw new AssertionError("No potion slots");
    }
}
