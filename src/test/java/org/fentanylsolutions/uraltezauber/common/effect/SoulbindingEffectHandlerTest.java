package org.fentanylsolutions.uraltezauber.common.effect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class SoulbindingEffectHandlerTest {

    @Test
    public void reverseCasterLinksSurviveEntityNbtAndCleanUpCompletely() {
        EntityZombie target = new EntityZombie(null);
        UUID first = UUID.fromString("a3e337e8-9ea2-441c-a211-b1618268a9f4");
        UUID second = UUID.fromString("a263fdb8-1af7-452b-a6fe-cdf4575f77ef");

        assertTrue(SoulbindingEffectHandler.addCaster(target, first));
        assertTrue(SoulbindingEffectHandler.addCaster(target, second));
        NBTTagCompound saved = new NBTTagCompound();
        target.writeToNBT(saved);
        EntityZombie reloaded = new EntityZombie(null);
        reloaded.readFromNBT(saved);

        assertEquals(
            new java.util.HashSet<>(java.util.Arrays.asList(first, second)),
            SoulbindingEffectHandler.getCasters(reloaded));
        SoulbindingEffectHandler.removeCaster(reloaded, first);
        assertEquals(java.util.Collections.singleton(second), SoulbindingEffectHandler.getCasters(reloaded));
        SoulbindingEffectHandler.removeCaster(reloaded, second);
        assertTrue(
            SoulbindingEffectHandler.getCasters(reloaded)
                .isEmpty());
        assertFalse(
            reloaded.getEntityData()
                .hasKey(SoulbindingEffectHandler.CASTER_DATA_KEY));
    }

    @Test
    public void curseEffectIsPermanentAndNotMilkCurable() {
        int potionId = firstAvailablePotionId();
        PotionSoulbinding previous = ModPotions.soulbinding;
        try {
            ModPotions.soulbinding = new PotionSoulbinding(potionId);
            assertEquals(
                Integer.MAX_VALUE,
                SoulbindingEffectHandler.createCurseEffect()
                    .getDuration());
            assertTrue(
                SoulbindingEffectHandler.createCurseEffect()
                    .getCurativeItems()
                    .isEmpty());
        } finally {
            Potion.potionTypes[potionId] = null;
            ModPotions.soulbinding = previous;
        }
    }

    @Test
    public void unblockableRetaliatoryAndInvalidDamageNeverMirror() {
        TestWorld world = new TestWorld();
        EntityZombie caster = new EntityZombie(world);
        EntityZombie attacker = new EntityZombie(world);

        assertFalse(
            SoulbindingEffectHandler.canMirror(
                caster,
                DamageSource.causeMobDamage(attacker)
                    .setDamageBypassesArmor(),
                4));
        assertFalse(
            SoulbindingEffectHandler.canMirror(
                caster,
                SpellDamage.directSource(SpellIds.STATIC_AURA, attacker, SpellDamageType.SHOCK, true),
                4));
        assertFalse(SoulbindingEffectHandler.canMirror(caster, DamageSource.causeMobDamage(attacker), 0));
        assertFalse(SoulbindingEffectHandler.canMirror(caster, DamageSource.causeMobDamage(attacker), Float.NaN));
        assertTrue(SoulbindingEffectHandler.canMirror(caster, DamageSource.causeMobDamage(attacker), 4));
    }

    private static int firstAvailablePotionId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) {
                return id;
            }
        }
        throw new AssertionError("No available potion ID");
    }

    private static final class TestWorld extends World {

        private TestWorld() {
            super(
                null,
                "soulbinding-effect-handler-test",
                WorldProvider.getProviderForDimension(0),
                new WorldSettings(0, WorldSettings.GameType.SURVIVAL, false, false, WorldType.DEFAULT),
                new Profiler());
        }

        @Override
        protected IChunkProvider createChunkProvider() {
            return null;
        }

        @Override
        protected int func_152379_p() {
            return 0;
        }

        @Override
        public Entity getEntityByID(int id) {
            return null;
        }
    }
}
