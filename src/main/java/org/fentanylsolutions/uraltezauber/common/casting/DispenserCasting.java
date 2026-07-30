package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollData;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.mixininterfaces.ISpellOwnedDispenser;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Vanilla dispenser ownership and spell-scroll behavior.
 */
public final class DispenserCasting {

    public static final DispenserCasting INSTANCE = new DispenserCasting();

    public static void init() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.SPELL_SCROLL, new SpellScrollDispenseBehavior());
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void captureOwner(BlockEvent.PlaceEvent event) {
        if (event.isCanceled() || event.world.isRemote) {
            return;
        }
        TileEntity tile = event.world.getTileEntity(event.x, event.y, event.z);
        if (!(tile instanceof TileEntityDispenser dispenser) || !(tile instanceof ISpellOwnedDispenser owned)) {
            return;
        }
        owned.uraltezauber$setSpellOwnerId(event.player.getUniqueID());
        dispenser.markDirty();
    }

    static OwnerIdentity getOwner(TileEntityDispenser dispenser) {
        Objects.requireNonNull(dispenser, "dispenser");
        if (!(dispenser instanceof ISpellOwnedDispenser owned)) {
            throw new IllegalStateException("Dispenser owner mixin was not applied");
        }
        UUID ownerId = owned.uraltezauber$getSpellOwnerId();
        if (ownerId == null) {
            return null;
        }
        EntityPlayer loadedOwner = dispenser.getWorldObj()
            .func_152378_a(ownerId);
        return loadedOwner == null ? OwnerIdentity.of(ownerId) : OwnerIdentity.of(ownerId, loadedOwner);
    }

    private static ForgeDirection direction(IBlockSource source) {
        EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
        return ForgeDirection.getOrientation(facing.ordinal());
    }

    private static final class SpellScrollDispenseBehavior extends BehaviorDefaultDispenseItem {

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            ResourceLocation spellId = SpellScrollData.getSpellId(stack);
            if (spellId == null || !(source.getBlockTileEntity() instanceof TileEntityDispenser dispenser)) {
                return super.dispenseStack(source, stack);
            }

            OwnerIdentity owner = getOwner(dispenser);
            if (owner == null) {
                return stack;
            }

            ForgeDirection direction = direction(source);
            SpellCastOrigin origin = SpellCastOrigin
                .dispenser(source.getWorld(), source.getXInt(), source.getYInt(), source.getZInt(), direction, owner);
            if (!SpellCasting.supportsOrigin(origin, spellId)) {
                return super.dispenseStack(source, stack);
            }

            SpellCastResult result = SpellCasting.castDispenser(
                source.getWorld(),
                source.getXInt(),
                source.getYInt(),
                source.getZInt(),
                direction,
                owner,
                spellId,
                SpellModifiers.empty());
            if (result.isSuccess()) {
                stack.stackSize--;
            }
            return stack;
        }
    }

    private DispenserCasting() {}
}
