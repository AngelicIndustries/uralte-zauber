package industries.angelic.uraltezauber.common.item;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.BuiltInWandUpgrades;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.api.wand.WandUpgradeData;
import industries.angelic.uraltezauber.client.render.WandSprites;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.clairvoyance.ClairvoyanceTargeting;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.entity.EntityMagicConstruct;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.SpellDiscovery;
import industries.angelic.uraltezauber.common.spell.SpellIds;
import industries.angelic.uraltezauber.common.spell.SpellTranslations;
import industries.angelic.uraltezauber.common.wand.WandParts;
import industries.angelic.uraltezauber.common.wand.WandProgression;
import industries.angelic.uraltezauber.common.wand.WandUpgradeEffects;
import industries.angelic.uraltezauber.common.world.SpellGlyphData;
import industries.angelic.uraltezauber.config.GameplayConfig;

abstract class ItemWizardWand extends Item implements WandItem {

    private final SpellElement element;

    ItemWizardWand(String name) {
        this(name, null);
    }

    ItemWizardWand(String name, SpellElement element) {
        this.element = element;
        setMaxStackSize(1);
        setFull3D();
        setCreativeTab(CreativeTabs.tabTools);
        setUnlocalizedName("uraltezauber." + name + "_wand");
        setTextureName("uraltezauber:wand_" + name);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconIndex(ItemStack stack) {
        return WandSprites.wand(stack, super.getIconIndex(stack));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack stack, int pass) {
        return getIconIndex(stack);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        int slots = getSpellSlotCount(stack);
        if (slots > 0
            && industries.angelic.uraltezauber.common.magic.ChanneledSpells
                .isChanneled(WandData.getSelectedSpell(stack, slots))
            && !SpellCasting.isContinuousSpell(WandData.getSelectedSpell(stack, slots))) {
            // Channelled spells are tapped and charged by the client's own controls, which send the shape, and which
            // keep clicks at the air from reaching here at all. Nothing is used: being in use, or a copy, would make
            // Backhand replay the wand's equip animation. A held one is used, as any held spell is, while held
            return stack;
        }
        boolean usesLifecycle = SpellCasting.usesHeldWandLifecycle(stack);
        if (world.isRemote) {
            int slotCount = getSpellSlotCount(stack);
            int remainingCooldown = slotCount > 0 ? WandData.getSelectedCooldown(stack, slotCount) : 0;
            if (!shouldBeginClientUse(player.capabilities.isCreativeMode, remainingCooldown)) {
                // The cooldown is already synchronized on the wand. Do not
                // briefly enter item-use state while waiting for the server to
                // reject a cast, otherwise the first-person wand pose bobs on
                // every press (and repeatedly while use is held). Returning an
                // equivalent copy here would also make Backhand reset its
                // equipped progress, producing a different bob of its own.
                return stack;
            }
            // Official 1.12 sets the wand active after every successful cast,
            // including instant spells. Starting immediately on the client
            // gives those spells their casting pose without network latency.
            player.setItemInUse(stack, getMaxItemUseDuration(stack));
            UralteZauberNetwork.requestHeldWandCast(PlayerHandCompat.findHand(player, stack), player.moveStrafing);
        }
        // Backhand treats an unchanged instant-use stack as PASS and would try
        // the other hand too. An equivalent copy supplies the missing SUCCESS
        // result without mutating persistent wand data.
        return !usesLifecycle ? PlayerHandCompat.markClientInteraction(stack, world.isRemote) : stack;
    }

    static boolean shouldBeginClientUse(boolean creativeMode, int remainingCooldown) {
        return creativeMode || remainingCooldown <= 0;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hitX, float hitY, float hitZ) {
        if (player.isSneaking()
            && SpellIds.CLAIRVOYANCE.equals(WandData.getSelectedSpell(stack, getSpellSlotCount(stack)))) {
            return ClairvoyanceTargeting.remember(player, world, x, y, z, side);
        }
        return player.isSneaking() && EntityMagicConstruct.dispelOwnedAt(player, world, x + hitX, y + hitY, z + hitZ);
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (!player.worldObj.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.tickHeldWandCast(serverPlayer, stack);
        }
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) {
        if (!world.isRemote && player instanceof EntityPlayerMP serverPlayer) {
            SpellCasting.stopHeldWandCast(serverPlayer);
        }
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return SpellIds.SHIELD.equals(WandData.getSelectedSpell(stack, getSpellSlotCount(stack))) ? EnumAction.block
            : EnumAction.none;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72_000;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean isHeld) {
        if (!GameplayConfig.wandsMustBeHeldToDecrementCooldown || isHeld
            || entity instanceof EntityPlayer player && PlayerHandCompat.isHeld(player, stack)) {
            WandData.decrementCooldowns(stack, getManaCapacity(stack), getSpellSlotCount(stack));
        }
        WandUpgradeEffects.tickCondenser(world, stack);
    }

    @Override
    public int getSpellSlotCount(ItemStack stack) {
        return GameplayConfig.baseWandSpellSlots + WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.ATTUNEMENT);
    }

    @Override
    public final int getManaCapacity(ItemStack stack) {
        int storageLevel = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.STORAGE);
        double capacity = getBaseManaCapacity() * (1 + storageLevel * GameplayConfig.storageIncreasePerLevel);
        return capacity >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(1, (int) (capacity + 0.5));
    }

    protected abstract int getBaseManaCapacity();

    @Override
    public abstract SpellTier getTier(ItemStack stack);

    @Override
    public final SpellElement getElement(ItemStack stack) {
        return element;
    }

    @Override
    public ItemStack createTierUpgradeStack(ItemStack stack, SpellTier targetTier) {
        if (WandParts.read(stack) != null) return null;
        Item target = ModItems.getWand(targetTier, element);
        return target == null ? null : new ItemStack(target);
    }

    @Override
    public SpellModifiers getSpellModifiers(ItemStack stack) {
        int range = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.RANGE);
        int duration = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.DURATION);
        int cooldown = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.COOLDOWN);
        int blast = WandUpgradeData.getLevel(stack, BuiltInWandUpgrades.BLAST);
        return SpellModifiers.builder()
            .multiply(BuiltInSpellModifiers.RANGE, 1 + range * GameplayConfig.rangeIncreasePerLevel)
            .multiply(BuiltInSpellModifiers.DURATION, 1 + duration * GameplayConfig.durationIncreasePerLevel)
            .multiply(BuiltInSpellModifiers.MINION_LIFETIME, 1 + duration * GameplayConfig.durationIncreasePerLevel)
            .multiply(
                BuiltInSpellModifiers.COOLDOWN,
                Math.max(0, 1 - cooldown * GameplayConfig.cooldownReductionPerLevel))
            .multiply(BuiltInSpellModifiers.BLAST_RADIUS, 1 + blast * GameplayConfig.blastIncreasePerLevel)
            .build();
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return WandData.getMana(stack, getManaCapacity(stack)) < getManaCapacity(stack);
    }

    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        int capacity = getManaCapacity(stack);
        return 1 - (double) WandData.getMana(stack, capacity) / capacity;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack stack, int pass) {
        return WandProgression.isReadyToUpgrade(stack, this);
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        if (element == null && getTier(stack) == SpellTier.NOVICE && WandParts.read(stack) != null)
            return StatCollector.translateToLocal("item.uraltezauber.wand.crystal");
        String name = super.getItemStackDisplayName(stack);
        return element == null ? name : SpellTranslations.elementFormatting(element) + name;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
        WandParts parts = WandParts.read(stack);
        if (parts != null) parts.describe(tooltip);
        int capacity = getManaCapacity(stack);
        int slotCount = getSpellSlotCount(stack);
        if (parts == null && element != null) {
            int potencyBonus = (int) Math
                .round((getTier(stack).ordinal() + 1) * GameplayConfig.elementalWandPotencyIncreasePerTier * 100);
            tooltip.add(
                EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.wand.elemental_potency",
                    potencyBonus,
                    StatCollector.translateToLocal("element.uraltezauber." + element.getSerializedName())));
        }
        if (parts == null) tooltip.add(
            StatCollector
                .translateToLocalFormatted("item.uraltezauber.wand.mana", WandData.getMana(stack, capacity), capacity));
        net.minecraft.util.ResourceLocation selectedSpell = WandData.getSelectedSpell(stack, slotCount);
        if (selectedSpell != null) tooltip.add(
            StatCollector.translateToLocalFormatted(
                "item.uraltezauber.wand.spell",
                SpellDiscovery.isVisibleTo(player, selectedSpell) ? SpellTranslations.displayName(selectedSpell)
                    : SpellGlyphData.getClientName(selectedSpell)));
        if (advanced && parts == null) {
            tooltip.add(
                EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                    "item.uraltezauber.wand.progression",
                    WandData.getProgression(stack),
                    WandProgression.requirementForNextTier(getTier(stack))));
        }
    }

}
