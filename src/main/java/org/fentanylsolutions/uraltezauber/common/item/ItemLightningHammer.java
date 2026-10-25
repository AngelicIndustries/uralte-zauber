package org.fentanylsolutions.uraltezauber.common.item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.fentanylsolutions.uraltezauber.api.damage.SpellDamageType;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItem;
import org.fentanylsolutions.uraltezauber.api.item.ConjuredItemData;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellRayTrace;
import org.fentanylsolutions.uraltezauber.common.compat.hand.PlayerHandCompat;
import org.fentanylsolutions.uraltezauber.common.damage.SpellDamage;
import org.fentanylsolutions.uraltezauber.common.entity.EntityLightningHammer;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import com.google.common.collect.Multimap;

/** Carrying a picked-up hammer preserves its original stats and absolute remaining lifetime. */
public final class ItemLightningHammer extends Item implements ConjuredItem {

    private static final UUID WEIGHT = UUID.fromString("27b23ee3-850c-4d59-a0f6-dbf55139d2e0");

    ItemLightningHammer() {
        setMaxStackSize(1);
        setMaxDamage(600);
        setNoRepair();
        setUnlocalizedName("uraltezauber.lightning_hammer");
        setTextureName("uraltezauber:lightning_hammer");
        setFull3D();
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return ConjuredItemData.getDuration(stack, 600);
    }

    private static NBTTagCompound state(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound()
            .getCompoundTag("hammer") : new NBTTagCompound();
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (world.isRemote) return PlayerHandCompat.markClientInteraction(stack, true);
        int remaining = ConjuredItemData.getRemainingLifetime(stack, world.getTotalWorldTime(), 600);
        if (!ConjuredItemData.isInitialized(stack) || remaining <= 0) return stack;
        NBTTagCompound data = state(stack);
        double radius = data.getDouble("radius");
        float power = data.getFloat("power"), direct = data.getFloat("healing");
        if (!(radius > 0 && radius <= 64) || !Float.isFinite(power)
            || power < 0
            || !Float.isFinite(direct)
            || direct < 0) return stack;
        Vec3 look = player.getLookVec();
        var hammer = new EntityLightningHammer(world);
        hammer.initialize(
            OwnerIdentity.of(player),
            player.posX,
            player.boundingBox.minY,
            player.posZ,
            remaining,
            radius,
            power,
            direct);
        hammer.setAttacks(
            Math.max(1, data.getInteger("interval")),
            Math.max(0, Math.min(128, data.getInteger("maxTargets"))));
        if (!hammer.positionForThrow(player, look)) return stack;
        hammer.startThrow(look, player.rotationYawHead, player.rotationPitch);
        if (world.spawnEntityInWorld(hammer)) {
            var hand = PlayerHandCompat.findHand(player, stack);
            if (PlayerHandCompat.getItem(player, hand) == stack) PlayerHandCompat.setItem(player, hand, null);
            // 1.7's item-use manager dereferences the result, even for an empty hand.
            // Keep the returned stack's size/damage unchanged so its early-return path
            // preserves our cleared slot instead of restoring the item in Creative.
            // Expire the detached stack too: stale references must never throw twice.
            ConjuredItemData.addUsage(stack, ConjuredItemData.getDuration(stack, 600));
            player.inventory.markDirty();
            player.playSound("uraltezauber:entity.hammer.throw", 1, .8F);
        }
        return stack;
    }

    @Override
    public Multimap<String, AttributeModifier> getAttributeModifiers(ItemStack stack) {
        Multimap<String, AttributeModifier> result = super.getAttributeModifiers(stack);
        float damage = state(stack).getFloat("healing");
        if (Float.isFinite(damage) && damage > 0) result.put(
            SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(),
            new AttributeModifier(field_111210_e, "Hammer damage", damage, 0));
        result.put(
            SharedMonsterAttributes.movementSpeed.getAttributeUnlocalizedName(),
            new AttributeModifier(WEIGHT, "Hammer weight", -.25, 1));
        return result;
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase struck, EntityLivingBase attacker) {
        if (attacker.worldObj.isRemote || !(attacker instanceof EntityPlayer player)
            || !SpellDamage.canAffect(player, struck)) return true;
        var candidates = new ArrayList<EntityLivingBase>();
        for (Object value : attacker.worldObj
            .getEntitiesWithinAABB(EntityLivingBase.class, struck.boundingBox.expand(4, 4, 4))) {
            EntityLivingBase target = (EntityLivingBase) value;
            if (target != struck && target.isEntityAlive()
                && target.getDistanceSqToEntity(struck) <= 16
                && SpellDamage.canAffect(player, target)) candidates.add(target);
        }
        candidates.sort(Comparator.comparingDouble(struck::getDistanceSqToEntity));
        NBTTagCompound data = state(stack);
        double base = SpellDataManager.current()
            .require(SpellIds.LIGHTNING_HAMMER)
            .getBaseProperties()
            .require(BuiltInSpellProperties.SPLASH_DAMAGE);
        float damage = base > 0 ? (float) (4 * data.getFloat("power") / base) : 4;
        for (int i = 0; i < Math.min(candidates.size(), data.getInteger("maxTargets") / 2); i++) {
            EntityLivingBase target = candidates.get(i);
            if (!SpellDamage
                .attackDirect(SpellIds.LIGHTNING_HAMMER, player, target, damage, SpellDamageType.SHOCK, true)) continue;
            Vec3 start = Vec3.createVectorHelper(struck.posX, struck.boundingBox.minY + struck.height / 2, struck.posZ);
            Vec3 end = Vec3.createVectorHelper(target.posX, target.boundingBox.minY + target.height / 2, target.posZ);
            Vec3 delta = start.subtract(end);
            if (delta.lengthVector() > .001) UralteZauberNetwork.sendSpellRayEffect(
                SpellIds.CHAIN_LIGHTNING,
                new SpellRayTrace(start, delta.normalize(), new MovingObjectPosition(target), delta.lengthVector()),
                player.dimension);
        }
        return true;
    }

    @Override
    public boolean onDroppedByPlayer(ItemStack stack, EntityPlayer player) {
        return false;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        return false;
    }

    @Override
    public net.minecraft.item.EnumRarity getRarity(ItemStack stack) {
        return net.minecraft.item.EnumRarity.epic;
    }
}
