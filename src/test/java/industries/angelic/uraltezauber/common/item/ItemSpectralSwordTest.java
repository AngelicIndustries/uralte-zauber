package industries.angelic.uraltezauber.common.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import java.util.Collection;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.junit.Test;

import com.google.common.collect.Multimap;

import industries.angelic.uraltezauber.api.item.ConjuredItemData;

public class ItemSpectralSwordTest {

    @Test
    public void usesResolvedLifetimeAndDamageGrownWithPotency() {
        ItemSpectralSword sword = new ItemSpectralSword();
        ItemStack stack = new ItemStack(sword);
        ConjuredItemData.initialize(stack, 100, 2400, 1.5);

        assertEquals(2400, sword.getMaxDamage(stack));
        Multimap<String, AttributeModifier> modifiers = sword.getAttributeModifiers(stack);
        Collection<AttributeModifier> attack = modifiers
            .get(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName());
        // One plain modifier: an iron sword's 6, grown half again
        assertEquals(1, attack.size());
        AttributeModifier damage = attack.iterator()
            .next();
        assertNotNull(damage);
        assertEquals(ItemSpectralSword.DEFAULT_DAMAGE * 1.5, damage.getAmount(), 1.0E-9);
        assertEquals(0, damage.getOperation());
    }

    @Test
    public void cannotBeRepairedBookEnchantedOrDropped() {
        ItemSpectralSword sword = new ItemSpectralSword();
        ItemStack stack = new ItemStack(sword);

        assertEquals(0, sword.getItemEnchantability());
        assertFalse(sword.getIsRepairable(stack, new ItemStack(new Item())));
        assertFalse(sword.isBookEnchantable(stack, new ItemStack(new Item())));
        assertFalse(sword.onDroppedByPlayer(stack, null));
    }
}
