package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.world.Explosion;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.ExplosionEvent;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactType;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.common.effect.PotionFrost;
import org.fentanylsolutions.uraltezauber.common.entity.EntityIceShard;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellExplosion;
import org.fentanylsolutions.uraltezauber.common.entity.SpellWitherSkullExplosionHandler;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataLoader;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.fentanylsolutions.uraltezauber.testutil.SpellTestWorld;
import org.junit.Test;

public class RingBatchTest {

    @Test
    public void allTenRingsHaveAssetsAndIndependentLiveEnableSettings() throws Exception {
        String[][] rings = { { "SIPHONING", "siphoning", "enableRingOfSiphoning" },
            { "BATTLEMAGE", "battlemage", "enableRingOfTheBattlemage" },
            { "COMBUSTION", "combustion", "enableRingOfCombustion" },
            { "FIRE_MELEE", "fire_melee", "enableRingOfFieryTouch" },
            { "FIRE_BIOME", "fire_biome", "enableRingOfTheDesertSun" },
            { "DISINTEGRATION", "disintegration", "enableRingOfSearingEmbers" },
            { "METEOR", "meteor", "enableRingOfVolthraa" }, { "ICE_MELEE", "ice_melee", "enableRingOfIcyTouch" },
            { "ICE_BIOME", "ice_biome", "enableRingOfGlaciation" },
            { "ARCANE_FROST", "arcane_frost", "enableRingOfArcaneFrost" } };
        for (String[] entry : rings) {
            ItemArtefact ring = (ItemArtefact) ModItems.class.getField("RING_" + entry[0])
                .get(null);
            var config = GameplayConfig.class.getField(entry[2]);
            boolean enabled = config.getBoolean(null);
            try {
                config.setBoolean(null, true);
                assertEquals(ArtefactType.RING, ring.getArtefactType());
                assertTrue(ring.canEquip(new ItemStack(ring), null));
                assertEquals("item.uraltezauber.ring_" + entry[1], ring.getUnlocalizedName());
                assertNotNull(getClass().getResource("/assets/uraltezauber/textures/items/ring_" + entry[1] + ".png"));
                config.setBoolean(null, false);
                assertFalse(ring.isArtefactEnabled());
                assertFalse(ring.canEquip(new ItemStack(ring), null));
                assertTrue(ring.canUnequip(new ItemStack(ring), null));
            } finally {
                config.setBoolean(null, enabled);
            }
        }
    }

    @Test
    public void castingBonusesRequireCorrectHandsAndBiomeAndMultiplyPerCopy() {
        ItemStack sword = new ItemStack(new ItemSword(Item.ToolMaterial.IRON));
        ItemStack wand = new ItemStack(ModItems.NOVICE_WAND);
        BiomeDictionary.registerBiomeType(BiomeGenBase.desert, BiomeDictionary.Type.HOT, BiomeDictionary.Type.DRY);
        BiomeDictionary.registerBiomeType(BiomeGenBase.icePlains, BiomeDictionary.Type.SNOWY);
        BiomeDictionary.registerBiomeType(BiomeGenBase.jungle, BiomeDictionary.Type.HOT, BiomeDictionary.Type.WET);
        assertEquals(
            1.1 * 1.3,
            ArtefactEventHandler.castingModifiers(SpellElement.FIRE, sword, wand, BiomeGenBase.desert, 1, 1, 0)
                .get(BuiltInSpellModifiers.POTENCY),
            1.0E-6);
        assertEquals(
            1.69,
            ArtefactEventHandler.castingModifiers(SpellElement.FIRE, null, wand, BiomeGenBase.desert, 0, 2, 0)
                .get(BuiltInSpellModifiers.POTENCY),
            1.0E-6);
        assertEquals(
            1.3,
            ArtefactEventHandler.castingModifiers(SpellElement.ICE, wand, sword, BiomeGenBase.icePlains, 1, 0, 1)
                .get(BuiltInSpellModifiers.POTENCY),
            1.0E-6);
        assertEquals(
            1.21,
            ArtefactEventHandler.castingModifiers(SpellElement.MAGIC, sword, wand, BiomeGenBase.desert, 2, 0, 0)
                .get(BuiltInSpellModifiers.POTENCY),
            1.0E-6);
        assertEquals(
            1,
            ArtefactEventHandler.castingModifiers(SpellElement.FIRE, null, null, BiomeGenBase.jungle, 1, 1, 1)
                .get(BuiltInSpellModifiers.POTENCY),
            0);
        assertEquals(
            1,
            ArtefactEventHandler.castingModifiers(SpellElement.ICE, null, null, BiomeGenBase.desert, 0, 1, 1)
                .get(BuiltInSpellModifiers.POTENCY),
            0);
    }

    @Test
    public void touchesUseFiveSecondFireAndExistingTenSecondSyncedFrostPotion() throws Exception {
        int id = 24;
        while (Potion.potionTypes[id] != null) id++;
        var old = ModPotions.frost;
        var constructor = PotionFrost.class.getDeclaredConstructor(int.class, double.class);
        constructor.setAccessible(true);
        try {
            ModPotions.frost = constructor.newInstance(id, .2);
            var world = new SpellTestWorld();
            var target = new RecordingPig(world);
            ArtefactEventHandler.applyTouch(target, SpellElement.FIRE);
            assertEquals(5, target.burn);
            ArtefactEventHandler.applyTouch(target, SpellElement.ICE);
            assertEquals(
                200,
                target.getActivePotionEffect(ModPotions.frost)
                    .getDuration());
            assertEquals(
                0,
                target.getActivePotionEffect(ModPotions.frost)
                    .getAmplifier());
            target.removePotionEffect(id);
            world.isRemote = true;
            target.burn = 0;
            ArtefactEventHandler.applyTouch(target, SpellElement.FIRE);
            ArtefactEventHandler.applyTouch(target, SpellElement.ICE);
            assertEquals(0, target.burn);
            assertFalse(target.isPotionActive(id));
        } finally {
            ModPotions.frost = old;
            Potion.potionTypes[id] = null;
        }
    }

    @Test
    public void deathBurstsUseOwnedRealProjectilesAndProtectedTerrainSafeExplosion() {
        var world = new RecordingWorld();
        var caster = new EntityPig(world);
        var victim = new EntityPig(world);
        victim.setPosition(3, 65, -2);
        OwnerIdentity owner = OwnerIdentity.of(caster);
        var definition = new SpellDataLoader(getClass().getClassLoader(), BuiltInSpellProperties.createRegistry())
            .load(new File("build/no-ring-overrides"))
            .require(SpellIds.ICE_SHARD);
        ArtefactEventHandler.burstIceShards(owner, victim, 1, definition);
        assertEquals(8, world.spawned.size());
        for (Entity entity : world.spawned) {
            assertTrue(entity instanceof EntityIceShard);
            assertEquals(caster.getUniqueID(), ((EntityIceShard) entity).getSpellOwnerId());
            assertTrue(Math.abs(entity.posX - victim.posX) >= victim.width);
            assertTrue(Math.abs(entity.posZ - victim.posZ) >= victim.width);
            assertTrue(entity.motionX * (entity.posX - victim.posX) >= 0);
            NBTTagCompound nbt = new NBTTagCompound();
            entity.writeToNBT(nbt);
            assertEquals(6, nbt.getFloat("damage"), 0);
            assertEquals(200, nbt.getInteger("effectDuration"));
        }
        world.spawned.clear();
        ArtefactEventHandler.burstIceShards(owner, victim, 2, definition);
        assertEquals(16, world.spawned.size());
        EntitySpellExplosion.explode(owner, world, victim.posX, victim.posY, victim.posZ, 1.5F);
        assertEquals(16, world.spawned.size()); // Explosion ownership source is never inserted into the world.
        assertNotNull(world.explosion);
        assertEquals(1.5F, world.explosion.explosionSize, 0);
        assertFalse(world.explosion.isFlaming);
        assertFalse(world.explosion.isSmoking);
        List<Entity> affected = new ArrayList<>();
        affected.add(caster);
        affected.add(victim);
        SpellWitherSkullExplosionHandler.INSTANCE
            .onExplosionDetonate(new ExplosionEvent.Detonate(world, world.explosion, affected));
        assertFalse(affected.contains(caster));
        assertTrue(affected.contains(victim));
        world.isRemote = true;
        ArtefactEventHandler.burstIceShards(owner, victim, 1, definition);
        assertEquals(16, world.spawned.size());
    }

    private static final class RecordingPig extends EntityPig {

        int burn;

        RecordingPig(SpellTestWorld world) {
            super(world);
        }

        @Override
        public void setFire(int seconds) {
            burn = seconds;
        }
    }

    private static final class RecordingWorld extends SpellTestWorld {

        final List<Entity> spawned = new ArrayList<>();
        Explosion explosion;

        @Override
        public boolean spawnEntityInWorld(Entity entity) {
            spawned.add(entity);
            return true;
        }

        @Override
        public Explosion newExplosion(Entity source, double x, double y, double z, float size, boolean fire,
            boolean terrain) {
            explosion = new Explosion(this, source, x, y, z, size);
            explosion.isFlaming = fire;
            explosion.isSmoking = terrain;
            return explosion;
        }
    }
}
