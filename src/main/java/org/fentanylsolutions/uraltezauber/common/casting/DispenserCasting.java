package org.fentanylsolutions.uraltezauber.common.casting;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.BehaviorDefaultDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.dispenser.IPosition;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollData;
import org.fentanylsolutions.uraltezauber.api.scroll.SpellScrollItem;
import org.fentanylsolutions.uraltezauber.api.spell.casting.ContinuousSpellSessionStart;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastResult;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.entity.EntityFirebomb;
import org.fentanylsolutions.uraltezauber.common.entity.EntityPoisonBomb;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySparkBomb;
import org.fentanylsolutions.uraltezauber.common.item.ItemSpellScroll;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.FirebombStats;
import org.fentanylsolutions.uraltezauber.common.spell.PoisonBombStats;
import org.fentanylsolutions.uraltezauber.common.spell.SparkBombStats;
import org.fentanylsolutions.uraltezauber.common.spell.SpellDataManager;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.mixininterfaces.ISpellOwnedDispenser;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Vanilla dispenser ownership and spell-scroll behavior.
 */
public final class DispenserCasting {

    public static final DispenserCasting INSTANCE = new DispenserCasting();
    static final int CONTINUOUS_SCROLL_TICKS = ItemSpellScroll.CASTING_TIME;

    enum ContinuousSessionState {
        READY,
        PAUSED,
        STOPPED
    }

    public static void init() {
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.SPELL_SCROLL, new SpellScrollDispenseBehavior());
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.FIREBOMB, new FirebombItemDispenseBehavior());
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.POISON_BOMB, new PoisonBombItemDispenseBehavior());
        BlockDispenser.dispenseBehaviorRegistry.putObject(ModItems.SPARK_BOMB, new SparkBombItemDispenseBehavior());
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

    static ContinuousSessionState continuousSessionState(World world, ContinuousSpellSession session) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(session, "session");
        if (!session.hasDispenserAnchor()) {
            throw new IllegalArgumentException("Continuous spell session has no dispenser anchor");
        }
        Chunk chunk = loadedChunk(world, session.getDispenserX() >> 4, session.getDispenserZ() >> 4);
        if (chunk == null) {
            return ContinuousSessionState.PAUSED;
        }

        TileEntity tile = world
            .getTileEntity(session.getDispenserX(), session.getDispenserY(), session.getDispenserZ());
        if (!(tile instanceof TileEntityDispenser dispenser)) {
            return ContinuousSessionState.STOPPED;
        }
        OwnerIdentity owner = getOwner(dispenser);
        ForgeDirection currentDirection = ForgeDirection.getOrientation(
            BlockDispenser.func_149937_b(world.getBlockMetadata(tile.xCoord, tile.yCoord, tile.zCoord))
                .ordinal());
        if (owner == null || !session.getOwnerId()
            .equals(owner.getId()) || currentDirection != session.getCardinalDirection()) {
            return ContinuousSessionState.STOPPED;
        }
        boolean powered = world.isBlockIndirectlyGettingPowered(tile.xCoord, tile.yCoord, tile.zCoord)
            || world.isBlockIndirectlyGettingPowered(tile.xCoord, tile.yCoord + 1, tile.zCoord);
        return powered ? ContinuousSessionState.READY : ContinuousSessionState.STOPPED;
    }

    static boolean consumeRenewalScroll(World world, ContinuousSpellSession session) {
        if (continuousSessionState(world, session) != ContinuousSessionState.READY) {
            return false;
        }
        TileEntityDispenser dispenser = (TileEntityDispenser) world
            .getTileEntity(session.getDispenserX(), session.getDispenserY(), session.getDispenserZ());
        List<Integer> slots = matchingScrollSlots(dispenser, session.getSpellId());
        if (slots.isEmpty()) {
            return false;
        }
        int slot = slots.get(world.rand.nextInt(slots.size()));
        dispenser.decrStackSize(slot, 1);
        dispenser.markDirty();
        return true;
    }

    static List<Integer> matchingScrollSlots(TileEntityDispenser dispenser, ResourceLocation spellId) {
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < dispenser.getSizeInventory(); slot++) {
            ItemStack candidate = dispenser.getStackInSlot(slot);
            if (candidate != null && candidate.stackSize > 0
                && candidate.getItem() instanceof SpellScrollItem scroll
                && spellId.equals(scroll.getSpellId(candidate))) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private static Chunk loadedChunk(World world, int chunkX, int chunkZ) {
        if (!world.getChunkProvider()
            .chunkExists(chunkX, chunkZ)) {
            return null;
        }
        Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
        return chunk.isChunkLoaded ? chunk : null;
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
            boolean continuous = SpellCasting.isContinuousSpell(spellId);
            boolean supported = continuous
                ? SpellCasting.supportsContinuousOrigin(origin, spellId, SpellCastSource.DISPENSER)
                : SpellCasting.supportsCast(origin, spellId, SpellCastSource.DISPENSER);
            if (!supported) {
                return super.dispenseStack(source, stack);
            }

            if (source.getWorld()
                .isSideSolid(
                    source.getXInt() + direction.offsetX,
                    source.getYInt() + direction.offsetY,
                    source.getZInt() + direction.offsetZ,
                    direction.getOpposite())) {
                return stack;
            }

            boolean succeeded;
            if (continuous) {
                ContinuousSpellSessionStart start = ContinuousSpellSessions.startDispenser(
                    origin,
                    spellId,
                    SpellModifiers.empty(),
                    CONTINUOUS_SCROLL_TICKS,
                    source.getXInt(),
                    source.getYInt(),
                    source.getZInt());
                succeeded = start.getResult()
                    .isSuccess();
            } else {
                SpellCastResult result = SpellCasting.castDispenser(
                    source.getWorld(),
                    source.getXInt(),
                    source.getYInt(),
                    source.getZInt(),
                    direction,
                    owner,
                    spellId,
                    SpellModifiers.empty());
                succeeded = result.isSuccess();
            }
            if (succeeded) {
                stack.stackSize--;
            }
            return stack;
        }
    }

    private static final class FirebombItemDispenseBehavior extends BehaviorDefaultDispenseItem {

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            if (!(source.getBlockTileEntity() instanceof TileEntityDispenser dispenser)) {
                return super.dispenseStack(source, stack);
            }
            OwnerIdentity owner = getOwner(dispenser);
            if (owner == null) {
                return super.dispenseStack(source, stack);
            }
            FirebombStats stats = FirebombStats.base(
                SpellDataManager.current()
                    .require(SpellIds.FIREBOMB));
            if (!stats.isSupported()) {
                return stack;
            }

            IPosition position = BlockDispenser.func_149939_a(source);
            EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
            EntityFirebomb firebomb = new EntityFirebomb(
                source.getWorld(),
                owner,
                position.getX(),
                position.getY(),
                position.getZ(),
                stats);
            firebomb.setThrowableHeading(
                facing.getFrontOffsetX(),
                facing.getFrontOffsetY() + 0.1F,
                facing.getFrontOffsetZ(),
                1.1F,
                6);
            if (source.getWorld()
                .spawnEntityInWorld(firebomb)) {
                stack.splitStack(1);
            }
            return stack;
        }
    }

    private static final class PoisonBombItemDispenseBehavior extends BehaviorDefaultDispenseItem {

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            if (!(source.getBlockTileEntity() instanceof TileEntityDispenser dispenser)) {
                return super.dispenseStack(source, stack);
            }
            OwnerIdentity owner = getOwner(dispenser);
            if (owner == null) {
                return super.dispenseStack(source, stack);
            }
            PoisonBombStats stats = PoisonBombStats.base(
                SpellDataManager.current()
                    .require(SpellIds.POISON_BOMB));
            if (!stats.isSupported()) {
                return stack;
            }

            IPosition position = BlockDispenser.func_149939_a(source);
            EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
            EntityPoisonBomb bomb = new EntityPoisonBomb(
                source.getWorld(),
                owner,
                position.getX(),
                position.getY(),
                position.getZ(),
                stats);
            bomb.setThrowableHeading(
                facing.getFrontOffsetX(),
                facing.getFrontOffsetY() + 0.1F,
                facing.getFrontOffsetZ(),
                1.1F,
                6);
            if (source.getWorld()
                .spawnEntityInWorld(bomb)) {
                stack.splitStack(1);
            }
            return stack;
        }
    }

    private static final class SparkBombItemDispenseBehavior extends BehaviorDefaultDispenseItem {

        @Override
        protected ItemStack dispenseStack(IBlockSource source, ItemStack stack) {
            if (!(source.getBlockTileEntity() instanceof TileEntityDispenser dispenser)) {
                return super.dispenseStack(source, stack);
            }
            OwnerIdentity owner = getOwner(dispenser);
            if (owner == null) {
                return super.dispenseStack(source, stack);
            }
            SparkBombStats stats = SparkBombStats.base(
                SpellDataManager.current()
                    .require(SpellIds.SPARK_BOMB));
            if (!stats.isSupported()) {
                return stack;
            }

            IPosition position = BlockDispenser.func_149939_a(source);
            EnumFacing facing = BlockDispenser.func_149937_b(source.getBlockMetadata());
            EntitySparkBomb bomb = new EntitySparkBomb(
                source.getWorld(),
                owner,
                position.getX(),
                position.getY(),
                position.getZ(),
                stats);
            bomb.setThrowableHeading(
                facing.getFrontOffsetX(),
                facing.getFrontOffsetY() + 0.1F,
                facing.getFrontOffsetZ(),
                1.1F,
                6);
            if (source.getWorld()
                .spawnEntityInWorld(bomb)) {
                stack.splitStack(1);
            }
            return stack;
        }
    }

    private DispenserCasting() {}
}
