package org.fentanylsolutions.uraltezauber.common.tile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.ItemWizardArmour;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.recipe.ImbuementRecipes;
import org.fentanylsolutions.uraltezauber.testutil.BlockSpellTestWorld;
import org.junit.BeforeClass;
import org.junit.Test;

import cpw.mods.fml.common.registry.GameRegistry;

public class ImbuementAltarTest {

    private static final SpellElement[] FIRE = { SpellElement.FIRE, SpellElement.FIRE, SpellElement.FIRE,
        SpellElement.FIRE };

    @BeforeClass
    public static void registerSerializationNames() throws Exception {
        // Populate only the serialization map, without booting Forge's LaunchClassLoader in JUnit.
        var add = Item.itemRegistry.getClass()
            .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
        add.setAccessible(true);
        Item[] items = { ModItems.WIZARD_HAT, ModItems.getWizardArmour(0, SpellElement.FIRE), ModItems.SPECTRAL_DUST };
        for (int i = 0; i < items.length; i++) if (Item.itemRegistry.getNameForObject(items[i]) == null) {
            add.invoke(Item.itemRegistry, 31000 + i, "uraltezauber:ritual_test_" + i, items[i]);
        }
        GameRegistry.registerTileEntity(TileEntityImbuementAltar.class, "uraltezauber:test_imbuement_altar");
        GameRegistry.registerTileEntity(TileEntityReceptacle.class, "uraltezauber:test_receptacle");
    }

    @Test
    public void armourRecipePreservesChargeAndIndependentNbtAndRejectsWrongIngredients() {
        ItemStack input = new ItemStack(ModItems.WIZARD_HAT);
        ModItems.WIZARD_HAT.setMana(input, 37);
        input.setStackDisplayName("My enchanted hat");
        input.getTagCompound()
            .setInteger("AddonData", 42);
        ItemStack output = ImbuementRecipes.preview(input, FIRE);
        assertSame(ModItems.getWizardArmour(0, SpellElement.FIRE), output.getItem());
        assertEquals(37, ((ItemWizardArmour) output.getItem()).getMana(output));
        assertEquals(input.getTagCompound(), output.getTagCompound());
        assertNotSame(input.getTagCompound(), output.getTagCompound());
        assertNull(ImbuementRecipes.preview(output, FIRE));
        SpellElement[] mixed = FIRE.clone();
        mixed[1] = SpellElement.ICE;
        assertNull(ImbuementRecipes.preview(input, mixed));
        assertNotNull(ImbuementRecipes.preview(new ItemStack(ModItems.RUINED_SPELL_BOOK), mixed));
        mixed[2] = null;
        assertNull(ImbuementRecipes.preview(new ItemStack(ModItems.RUINED_SPELL_BOOK), mixed));
        assertEquals(
            1,
            ImbuementRecipes.preview(ModItems.MAGIC_CRYSTAL.createStack(SpellElement.MAGIC), FIRE)
                .getItemDamage());
    }

    @Test
    public void completesOnceAndConsumesAllFourDustsWithoutChangingTheSourceStack() {
        TileEntityImbuementAltar altar = fixture();
        ItemStack source = new ItemStack(ModItems.WIZARD_HAT);
        altar.setStack(source);
        altar.checkRecipe();
        for (int tick = 0; tick < TileEntityImbuementAltar.DURATION; tick++) altar.updateEntity();
        assertFalse(altar.isActive());
        assertSame(
            ModItems.WIZARD_HAT,
            altar.getStack()
                .getItem());
        UUID activator = UUID.randomUUID();
        assertTrue(altar.startRitual(activator));
        assertEquals(activator, altar.getLastUser());
        assertTrue(altar.isActive());
        assertFalse(altar.isRitualCompleted());
        long ritual = altar.getRitualId();
        altar.updateEntity();
        float progress = altar.getProgress(0);
        assertFalse(altar.startRitual(UUID.randomUUID()));
        assertEquals(ritual, altar.getRitualId());
        assertEquals(progress, altar.getProgress(0), 0);
        assertEquals(activator, altar.getLastUser());
        for (int tick = 0; tick < TileEntityImbuementAltar.DURATION; tick++) altar.updateEntity();
        assertFalse(altar.isActive());
        assertTrue(altar.isRitualCompleted());
        NBTTagCompound completed = new NBTTagCompound();
        altar.writeToNBT(completed);
        altar.readFromNBT(completed);
        assertTrue(altar.isRitualCompleted());
        assertEquals(ritual, altar.getRitualId());
        assertSame(
            ModItems.getWizardArmour(0, SpellElement.FIRE),
            altar.getStack()
                .getItem());
        assertSame(ModItems.WIZARD_HAT, source.getItem());
        for (int i = 0; i < 4; i++) assertNull(
            altar.receptacle(i)
                .getStack());
        ItemStack result = altar.getStack();
        for (int tick = 0; tick < 20; tick++) altar.updateEntity();
        assertTrue(ItemStack.areItemStacksEqual(result, altar.getStack()));
    }

    @Test
    public void removingAnIngredientCancelsWithoutConsumingTheOthers() {
        TileEntityImbuementAltar altar = fixture();
        altar.setStack(new ItemStack(ModItems.WIZARD_HAT));
        assertTrue(altar.startRitual(null));
        long ritual = altar.getRitualId();
        for (int tick = 0; tick < 60; tick++) altar.updateEntity();
        altar.receptacle(2)
            .setStack(null);
        altar.updateEntity();
        assertFalse(altar.isActive());
        assertFalse(altar.isRitualCompleted());
        assertFalse(altar.startRitual(null));
        assertSame(
            ModItems.WIZARD_HAT,
            altar.getStack()
                .getItem());
        for (int i : new int[] { 0, 1, 3 }) assertNotNull(
            altar.receptacle(i)
                .getStack());
        altar.receptacle(2)
            .setStack(ModItems.SPECTRAL_DUST.createStack(SpellElement.FIRE));
        altar.checkRecipe();
        for (int tick = 0; tick < 20; tick++) altar.updateEntity();
        assertFalse(altar.isActive());
        assertTrue(altar.startRitual(null));
        assertEquals(ritual + 1, altar.getRitualId());
        assertTrue(altar.isActive());
        assertTrue(altar.getProgress(0) < .02);
    }

    @Test
    public void savedRitualResumesAtTheSameProgressAndProducesOneResult() {
        TileEntityImbuementAltar altar = fixture();
        ItemStack hat = new ItemStack(ModItems.WIZARD_HAT);
        ModItems.WIZARD_HAT.setMana(hat, 71);
        altar.setStack(hat);
        assertTrue(altar.startRitual(null));
        long ritual = altar.getRitualId();
        for (int tick = 0; tick < 63; tick++) altar.updateEntity();
        float progress = altar.getProgress(0);
        NBTTagCompound saved = new NBTTagCompound();
        altar.writeToNBT(saved);
        altar.readFromNBT(saved);
        assertEquals(ritual, altar.getRitualId());
        assertFalse(altar.isRitualCompleted());
        assertEquals(progress, altar.getProgress(0), 0);
        for (int tick = 0; tick < 80; tick++) altar.updateEntity();
        ItemStack result = altar.getStack();
        assertSame(ModItems.getWizardArmour(0, SpellElement.FIRE), result.getItem());
        assertEquals(71, ((ItemWizardArmour) result.getItem()).getMana(result));
        for (int i = 0; i < 4; i++) assertNull(
            altar.receptacle(i)
                .getStack());
    }

    private static TileEntityImbuementAltar fixture() {
        BlockSpellTestWorld world = new BlockSpellTestWorld();
        world.setBlock(0, 64, 0, ModBlocks.IMBUEMENT_ALTAR, 0, 2);
        TileEntityImbuementAltar altar = (TileEntityImbuementAltar) world.getTileEntity(0, 64, 0);
        for (int i = 0; i < 4; i++) {
            int x = TileEntityImbuementAltar.DX[i], z = TileEntityImbuementAltar.DZ[i];
            world.setBlock(x, 63, z, BlockSpellTestWorld.STONE, 0, 2);
            world.setBlock(x, 64, z, ModBlocks.RECEPTACLE, 0, 2);
            altar.receptacle(i)
                .setStack(ModItems.SPECTRAL_DUST.createStack(SpellElement.FIRE));
        }
        return altar;
    }
}
