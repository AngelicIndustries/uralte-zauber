package org.fentanylsolutions.uraltezauber.common.item;

import static org.junit.Assert.*;

import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Random;

import javax.imageio.ImageIO;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactType;
import org.fentanylsolutions.uraltezauber.api.wand.WandItem;
import org.fentanylsolutions.uraltezauber.common.spell.SpellHealing;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;
import org.junit.Test;

public class AmuletEffectsTest {

    @Test
    public void allTwentyHaveLoadableTexturesAndIndependentToggles() throws Exception {
        String[][] entries = { { "arcane_defence", "enableAmuletOfArcaneDefense" },
            { "warding", "enableAmuletOfWarding" }, { "wisdom", "enableAmuletOfWisdom" },
            { "fire_protection", "enableFlamefastAmulet" }, { "fire_cloaking", "enableAmuletOfCloakingFlame" },
            { "ice_immunity", "enablePermafrostAmulet" }, { "ice_protection", "enableFrostboundAmulet" },
            { "frost_warding", "enableAmuletOfEsundor" }, { "potential", "enableAmuletOfPotential" },
            { "channeling", "enableAmuletOfChanneling" }, { "lich", "enableAmuletOfTheLich" },
            { "wither_immunity", "enableWitherPearlAmulet" }, { "glide", "enableWindfeatherAmulet" },
            { "banishing", "enableEnderboundAmulet" }, { "anchoring", "enableAmuletOfAnchoring" },
            { "recovery", "enableAmuletOfRecovery" }, { "transience", "enableAmuletOfTransience" },
            { "resurrection", "enableAmuletOfTheImmortal" }, { "auto_shield", "enableHyelethsAmulet" },
            { "absorption", "enableAmuletOfVitality" } };
        assertEquals(20, entries.length);
        for (String[] entry : entries) {
            ItemArtefact amulet = (ItemArtefact) ModItems.class.getField("AMULET_" + entry[0].toUpperCase(Locale.ROOT))
                .get(null);
            var flag = GameplayConfig.class.getField(entry[1]);
            boolean previous = flag.getBoolean(null);
            try {
                flag.setBoolean(null, true);
                assertEquals(ArtefactType.AMULET, amulet.getArtefactType());
                assertTrue(amulet.canEquip(new ItemStack(amulet), null));
                assertEquals("item.uraltezauber.amulet_" + entry[0], amulet.getUnlocalizedName());
                var url = getClass().getResource("/assets/uraltezauber/textures/items/amulet_" + entry[0] + ".png");
                assertNotNull(entry[0], url);
                BufferedImage image = ImageIO.read(url);
                var sprite = new TextureAtlasSprite("uraltezauber:amulet_" + entry[0]) {};
                sprite.loadSprite(new BufferedImage[] { image }, null, false);
                assertEquals(16, sprite.getIconWidth());
                assertEquals(16, sprite.getIconHeight());
                flag.setBoolean(null, false);
                assertFalse(amulet.isArtefactEnabled());
                assertFalse(amulet.canEquip(new ItemStack(amulet), null));
                assertTrue(amulet.canUnequip(new ItemStack(amulet), null));
            } finally {
                flag.setBoolean(null, previous);
            }
        }
    }

    @Test
    public void armourRechargeCapsAndRecoveryPaysExactlyOrNotAtAll() {
        ItemWizardArmour armour = new ItemWizardArmour(0, "test_hat");
        ItemStack first = new ItemStack(armour), second = new ItemStack(armour);
        ItemStack[] equipped = { first, second, null, new ItemStack(Items.leather_boots) };
        armour.setMana(first, armour.getManaCapacity(first) - 1);
        assertTrue(AmuletEffects.rechargeArmour(equipped));
        assertEquals(armour.getManaCapacity(first), armour.getMana(first));
        assertFalse(AmuletEffects.rechargeArmour(equipped));
        armour.setMana(first, 1);
        armour.setMana(second, 0);
        assertFalse(AmuletEffects.consumeArmourMana(equipped, 2, new Random(1)));
        assertEquals(1, armour.getMana(first));
        armour.setMana(second, 1);
        assertTrue(AmuletEffects.consumeArmourMana(equipped, 2, new Random(1)));
        assertEquals(0, armour.getMana(first));
        assertEquals(0, armour.getMana(second));
        assertFalse(AmuletEffects.consumeArmourMana(equipped, 2, new Random(1)));
    }

    @Test
    public void barrierAndProjectileDirectionAndOverhealDoNotOverApply() {
        assertTrue(AmuletEffects.behindBarrier(0, -1, 0, 1));
        assertFalse(AmuletEffects.behindBarrier(0, 1, 0, 1));
        Vec3 look = Vec3.createVectorHelper(0, 0, 1);
        Vec3 front = Vec3.createVectorHelper(0, 0, 3);
        Vec3 approaching = Vec3.createVectorHelper(0, 0, -1);
        assertTrue(AmuletCasting.isIncoming(look, front, approaching));
        assertFalse(AmuletCasting.isIncoming(look, front, look));
        assertFalse(AmuletCasting.isIncoming(look, Vec3.createVectorHelper(0, 0, -3), look));
        assertFalse(AmuletCasting.isIncoming(look, Vec3.createVectorHelper(0, 0, 6), approaching));
        assertFalse(AmuletCasting.isIncoming(look, front, Vec3.createVectorHelper(0, 0, 0)));
        assertEquals(4, SpellHealing.absorptionAfter(18, 20, 6, 0), 0);
        assertEquals(8, SpellHealing.absorptionAfter(18, 20, 6, 8), 0);
        assertEquals(0, SpellHealing.absorptionAfter(10, 20, 6, 0), 0);
    }

    @Test
    public void resurrectionEscrowRetainsNbtAndCanOnlyBeTakenOnce() throws Exception {
        // As in ImbuementAltarTest: populate only the serialization map without a Forge game boot.
        if (Item.itemRegistry.getNameForObject(ModItems.MASTER_WAND) == null) {
            var add = Item.itemRegistry.getClass()
                .getDeclaredMethod("addObjectRaw", int.class, String.class, Object.class);
            add.setAccessible(true);
            add.invoke(Item.itemRegistry, 31010, "uraltezauber:escrow_test_wand", ModItems.MASTER_WAND);
        }
        WandItem wand = (WandItem) ModItems.MASTER_WAND;
        ItemStack stack = new ItemStack(ModItems.MASTER_WAND);
        stack.setStackDisplayName("Escrow test");
        wand.setMana(stack, 42);
        NBTTagCompound escrow = new NBTTagCompound();
        escrow.setTag("wand", stack.writeToNBT(new NBTTagCompound()));
        ItemStack recovered = AmuletResurrection.takeWand(escrow);
        assertNotNull(recovered);
        assertEquals(ModItems.MASTER_WAND, recovered.getItem());
        assertEquals("Escrow test", recovered.getDisplayName());
        assertEquals(42, wand.getMana(recovered));
        assertFalse(escrow.hasKey("wand"));
        assertNull(AmuletResurrection.takeWand(escrow));
    }
}
