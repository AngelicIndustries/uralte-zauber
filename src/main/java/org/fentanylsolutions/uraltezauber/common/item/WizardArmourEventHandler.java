package org.fentanylsolutions.uraltezauber.common.item;

import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;

import org.fentanylsolutions.uraltezauber.api.spell.SpellElement;
import org.fentanylsolutions.uraltezauber.api.spell.event.SpellCastEvent;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.effect.ModPotions;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class WizardArmourEventHandler {

    public static final WizardArmourEventHandler INSTANCE = new WizardArmourEventHandler();
    static final UUID WARLOCK_SPEED_ID = UUID.fromString("b69418bd-0c25-46b5-a8df-2eca9555824f");

    @SubscribeEvent
    public void onSpellPre(SpellCastEvent.Pre event) {
        // Pre is snapshotted for charged and continuous casts. Applying this again in Tick
        // would double-discount channels; equipment changes take effect on the next cast.
        event.combineModifiers(
            modifiersFor(
                event.getCaster(),
                event.getDefinition()
                    .getElement()));
    }

    /** Also used by client readiness previews; never post authoritative cast events from rendering. */
    public static SpellModifiers modifiersFor(EntityLivingBase caster, SpellElement element) {
        double multiplier = manaCostMultiplier(caster, element);
        double cooldown = cooldownMultiplier(caster);
        return multiplier == 1 && cooldown == 1 ? SpellModifiers.empty()
            : SpellModifiers.builder()
                .multiply(BuiltInSpellModifiers.MANA_COST, multiplier)
                .multiply(BuiltInSpellModifiers.COOLDOWN, cooldown)
                .build();
    }

    public static double cooldownMultiplier(EntityLivingBase caster) {
        if (caster == null) return 1;
        double reduction = 0;
        for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour piece = chargedArmour(caster, slot);
            if (piece != null) reduction += piece.getArmourClass()
                .cooldownReduction();
        }
        return Math.max(0, 1 - reduction);
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase wearer = event.entityLiving;
        if (wearer.worldObj.isRemote) return;
        updateWarlockSpeed(wearer);
        // Same 20-tick refresh / 219-tick Ward I as the original set. No per-tick potion allocations.
        if (wearer.isDead || wearer.ticksExisted % 20 != 0
            || ModPotions.ward == null
            || !GameplayConfig.battlemageArmourWard
            || !hasChargedSet(wearer, WizardArmourClass.BATTLEMAGE)) return;
        PotionEffect existing = wearer.getActivePotionEffect(ModPotions.ward);
        // 1.7 can extend a stronger effect with a weaker one: never alter an independently cast stronger/longer Ward.
        if (existing != null && (existing.getAmplifier() > 0 || existing.getDuration() >= 219)) return;
        wearer.addPotionEffect(new PotionEffect(ModPotions.ward.id, 219, 0, true));
        // PotionSynchronizedMagic broadcasts fresh effects and refreshes to already-tracked mobs.
    }

    private static void updateWarlockSpeed(EntityLivingBase wearer) {
        IAttributeInstance speed = wearer.getEntityAttribute(SharedMonsterAttributes.movementSpeed);
        if (speed == null) return;
        AttributeModifier existing = speed.getModifier(WARLOCK_SPEED_ID);
        double bonus = wearer.isEntityAlive() && GameplayConfig.warlockArmourSetSpeedBoost > 0
            && hasChargedSet(wearer, WizardArmourClass.WARLOCK) ? GameplayConfig.warlockArmourSetSpeedBoost : 0;
        // Only dirty the watched vanilla attribute when the set/config changes, not every tick.
        if (existing != null
            && (bonus <= 0 || existing.getAmount() != bonus || existing.getOperation() != 1 || existing.isSaved())) {
            speed.removeModifier(existing);
            existing = null;
        }
        if (bonus > 0 && existing == null)
            speed.applyModifier(new AttributeModifier(WARLOCK_SPEED_ID, "Warlock set bonus", bonus, 1).setSaved(false));
        // Transient, server-authoritative and synced by vanilla. Recomputed after login/load;
        // removing/depleting a piece never strips Speed potions or other mods' modifiers.
    }

    public static double manaCostMultiplier(EntityLivingBase caster, SpellElement element) {
        if (caster == null || element == null) return 1;
        double reduction = 0;
        for (int slot = 0; slot < 4; slot++) {
            ItemWizardArmour armour = chargedArmour(caster, slot);
            if (armour != null && armour.getElement() == element) reduction += armour.getArmourClass()
                .costReduction();
        }
        ItemWizardArmour head = chargedArmour(caster, 0);
        if (head != null && head.getArmourClass() == WizardArmourClass.SAGE
            && head.getElement() != element
            && hasChargedSet(caster, WizardArmourClass.SAGE)) {
            reduction += GameplayConfig.sageArmourSetCostReduction;
        }
        // Pieces add together before composing with independent spell modifiers.
        return Math.max(0, 1 - reduction);
    }

    /** Full-set bonuses require the same class AND element in every correctly equipped, charged slot. */
    public static boolean hasChargedSet(EntityLivingBase caster, WizardArmourClass armourClass) {
        if (caster == null) return false;
        ItemWizardArmour head = chargedArmour(caster, 0);
        if (head == null || head.getArmourClass() != armourClass) return false;
        for (int slot = 1; slot < 4; slot++) {
            ItemWizardArmour piece = chargedArmour(caster, slot);
            if (piece == null || piece.getArmourClass() != armourClass || piece.getElement() != head.getElement())
                return false;
        }
        return true;
    }

    /** Preserve vanilla/other modifiers while removing only wizard clothing's visibility contribution. */
    public static float withoutWizardArmourVisibility(float original, ItemStack[] equipment) {
        if (equipment == null || equipment.length == 0) return original;
        int wizardPieces = 0;
        for (ItemStack stack : equipment) {
            if (stack != null && stack.getItem() instanceof ItemWizardArmour) wizardPieces++;
        }
        return Math.max(0, original - (float) wizardPieces / equipment.length);
    }

    private static ItemWizardArmour chargedArmour(EntityLivingBase caster, int slot) {
        // Living equipment indexes are held/feet/legs/chest/head, unlike ItemArmor's order.
        ItemStack stack = caster.getEquipmentInSlot(4 - slot);
        return stack != null && stack.stackSize > 0
            && stack.getItem() instanceof ItemWizardArmour armour
            && armour.armorType == slot
            && armour.getMana(stack) > 0 ? armour : null;
    }

    private WizardArmourEventHandler() {}
}
