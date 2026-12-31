package industries.angelic.uraltezauber.common.tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spellbook.SpellBookItem;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.api.workbench.WandSpellBinding;
import industries.angelic.uraltezauber.common.block.BlockLectern;
import industries.angelic.uraltezauber.common.casting.ItemsInUse;
import industries.angelic.uraltezauber.common.entity.EntityWizard;
import industries.angelic.uraltezauber.common.item.ItemArcaneJournal;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.ChannelProfile;
import industries.angelic.uraltezauber.common.magic.ChanneledCasting;
import industries.angelic.uraltezauber.common.magic.ChanneledSpells;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.compat.roguelike.WizardTrial;
import industries.angelic.uraltezauber.config.MagicKnobsConfig;

public final class TileEntityLectern extends TileEntityRitualItem {

    public static final int BIND_TICKS = 30;
    private static final double REFUSAL_MANA = 2, REFUSAL_STAMINA = 2;
    private static final int FLICKER_START = 11;
    // Two uneven flashes, then the circle goes out while the book settles.
    private static final float[] FLICKER = { 1, .1F, .28F, .94F, .7F, .04F, .06F, .58F, .22F, 0 };
    private static final int REFUSE_TICKS = FLICKER_START + FLICKER.length - 1;
    private int page;
    private UUID bookOwner;
    private NBTTagCompound trial;

    public NBTTagCompound trial() {
        return trial;
    }

    public void setTrial(NBTTagCompound data) {
        trial = data;
        changed();
    }

    public SpellDefinition trialSpell() {
        ResourceLocation id = hasSpell() ? ((SpellBookItem) stack.getItem()).getSpellId(stack) : null;
        return id == null ? null
            : SpellDataManager.current()
                .get(id);
    }

    // A binding belongs to one uninterrupted use of one wand.
    private EntityPlayer reader;
    private ItemStack wand;
    private int slot;
    private int ticks;
    private boolean refusing;
    private int readerId = -1;
    private float hover, previousHover;
    private boolean aimed;
    private ResourceLocation bindingSpell;
    private int rustleDelay, rustleLength, rustle;
    private float flutter;
    private float lift, previousLift;

    public boolean hasBook() {
        return stack != null;
    }

    public boolean hasSpell() {
        return hasBook() && stack.getItem() instanceof SpellBookItem;
    }

    public boolean hasJournal() {
        return hasBook() && stack.getItem() == ModItems.ARCANE_JOURNAL;
    }

    public static boolean accepts(ItemStack book) {
        return book != null && book.stackSize > 0
            && (book.getItem() instanceof SpellBookItem || book.getItem() == ModItems.ARCANE_JOURNAL
                || book.getItem() == Items.written_book
                || book.getItem() == Items.writable_book);
    }

    @Override
    public void setStack(ItemStack book) {
        if (book != null && !accepts(book)) return;
        cancelBinding();
        page = 0;
        bookOwner = null;
        super.setStack(book);
    }

    public void claimBook(EntityWizard owner) {
        if (!hasBook()) return;
        bookOwner = owner.getUniqueID();
        markDirty();
    }

    /** Only the original study book belongs to the resident. Binding never removes it. */
    public void onBookRemoved(EntityPlayer player) {
        if (worldObj.isRemote || bookOwner == null) return;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1)
            .expand(16, 16, 16);
        for (Object entity : worldObj.getEntitiesWithinAABB(EntityWizard.class, area)) {
            EntityWizard wizard = (EntityWizard) entity;
            if (bookOwner.equals(wizard.getUniqueID())) {
                wizard.bookTaken(player);
                return;
            }
        }
    }

    public void takeBook(EntityPlayer player) {
        if (!hasBook() || worldObj.isRemote) return;
        onBookRemoved(player);
        ItemStack book = stack;
        setStack(null);
        // Creative inventory insertion can silently consume a stack when every slot is full.
        if (player.capabilities.isCreativeMode && player.inventory.getFirstEmptyStack() < 0
            || !player.inventory.addItemStackToInventory(book)) player.dropPlayerItemWithRandomChoice(book, false);
        player.inventory.markDirty();
        // The use packet's normal reconciliation can suppress updates to slots other than the held one.
        if (player instanceof EntityPlayerMP serverPlayer)
            serverPlayer.sendContainerToPlayer(player.inventoryContainer);
    }

    public int pages() {
        return stack != null && stack.hasTagCompound() ? Math.max(
            1,
            stack.getTagCompound()
                .getTagList("pages", 8)
                .tagCount())
            : 1;
    }

    public int page() {
        return page;
    }

    public int signal() {
        if (!hasBook()) return 0;
        int count = pages();
        return count == 1 ? 15 : 1 + 14 * page / (count - 1);
    }

    public void turn(int direction) {
        int next = Math.max(0, Math.min(page + direction, pages() - 1));
        if (next == page || worldObj.isRemote) return;
        page = next;
        changed();
        BlockLectern.pulse(worldObj, xCoord, yCoord, zCoord);
    }

    public ResourceLocation journalSpell(EntityPlayer player) {
        return hasJournal() ? ItemArcaneJournal.preview(stack, player) : null;
    }

    private ResourceLocation sourceSpell(EntityPlayer player) {
        return hasSpell() ? ((SpellBookItem) stack.getItem()).getSpellId(stack) : journalSpell(player);
    }

    public boolean canBind(EntityPlayer player, ItemStack held) {
        ResourceLocation spell = sourceSpell(player);
        if (spell == null || held == null || !(held.getItem() instanceof WandItem item)) return false;
        int count = item.getSpellSlotCount(held);
        return count > 0 && held.getMaxItemUseDuration() >= BIND_TICKS
            && !WandData.getSelectedSpell(held, count)
                .equals(spell);
    }

    public void beginBinding(EntityPlayer player, ItemStack held) {
        if (worldObj.isRemote || reader != null || player.isUsingItem() || !canBind(player, held)) return;
        int count = ((WandItem) held.getItem()).getSpellSlotCount(held);
        int selected = WandData.getSelectedSlot(held, count);
        player.setItemInUse(held, held.getMaxItemUseDuration());
        if (ItemsInUse.of(player) != held) return;
        reader = player;
        bindingSpell = sourceSpell(player);
        wand = held;
        slot = selected;
        ticks = 0;
        // Only the wand must conduct the weakest form. Today's reserve, outflux and dial are irrelevant.
        ChannelProfile profile = ChanneledSpells.get(bindingSpell);
        SpellDefinition spell = SpellDataManager.current()
            .get(bindingSpell);
        refusing = profile != null && spell != null
            && !ChanneledCasting.conducts(wand, MagicStats.getOrCreate(reader), profile, 0, spell.getElement());
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    private boolean stillReading() {
        if (!reader.isEntityAlive() || reader.worldObj != worldObj
            || reader.getHeldItem() != wand
            || ItemsInUse.of(reader) != wand
            || reader.getDistanceSq(xCoord + .5, yCoord + .5, zCoord + .5) > 36) return false;
        int count = ((WandItem) wand.getItem()).getSpellSlotCount(wand);
        if (count <= 0 || WandData.getSelectedSlot(wand, count) != slot) return false;
        return lookingAtBook(reader);
    }

    /** The raised book can sit above the block picked by vanilla. Keep a clear line of sight to either. */
    public boolean lookingAtBook(EntityPlayer player) {
        double eyeHeight = player.getEyeHeight() - (worldObj.isRemote ? player.getDefaultEyeHeight() : 0);
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + eyeHeight, player.posZ);
        Vec3 look = player.getLookVec();
        Vec3 end = eye.addVector(look.xCoord * 6, look.yCoord * 6, look.zCoord * 6);
        // 1.7 moves the start vector as it steps through the world. Keep the eye for the page intersection.
        MovingObjectPosition hit = worldObj
            .rayTraceBlocks(Vec3.createVectorHelper(eye.xCoord, eye.yCoord, eye.zCoord), end);
        if (hit != null && hit.blockX == xCoord && hit.blockY == yCoord && hit.blockZ == zCoord) return true;
        AxisAlignedBB pages = AxisAlignedBB
            .getBoundingBox(xCoord, yCoord + 1, zCoord, xCoord + 1, yCoord + 1.55, zCoord + 1);
        return pages.calculateIntercept(eye, hit == null ? end : hit.hitVec) != null;
    }

    private void cancelBinding() {
        if (reader == null) return;
        if (ItemsInUse.of(reader) == wand) reader.clearItemInUse();
        reader = null;
        refusing = false;
        bindingSpell = null;
        wand = null;
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    @Override
    public void onChunkUnload() {
        cancelBinding();
        if (trial != null) WizardTrial.forget(this);
        super.onChunkUnload();
    }

    @Override
    public void updateEntity() {
        if (trial != null) WizardTrial.tick(this, trial);
        if (worldObj.isRemote) {
            if (refusing && ticks < REFUSE_TICKS) ticks++;
            previousLift = lift;
            previousHover = hover;
            hover = aimed && hasBook() ? Math.min(1, hover + .14F) : Math.max(0, hover - .14F);
            if (rustle > 0) rustle--;
            if (aimed && hasBook() && --rustleDelay <= 0) {
                rustleLength = rustle = 9 + worldObj.rand.nextInt(7);
                flutter = (worldObj.rand.nextBoolean() ? 1 : -1) * (3 + worldObj.rand.nextFloat() * 4);
                rustleDelay = rustle + 12 + worldObj.rand.nextInt(42);
            }
            lift = readerId != -1 ? Math.min(1, lift + 1F / 13) : Math.max(0, lift - .1F);
            return;
        }
        if (reader == null) return;
        if (!bindingSpell.equals(sourceSpell(reader)) || !stillReading()) {
            cancelBinding();
            return;
        }
        if (++ticks < (refusing ? REFUSE_TICKS : BIND_TICKS)) return;
        if (refusing) {
            PlayerSpellData.getOrCreate(reader)
                .noteBindingRefusal();
            // The failed binding costs a little effort but never trains the mage or draws on health.
            if (!reader.capabilities.isCreativeMode) {
                MagicStats stats = MagicStats.getOrCreate(reader);
                stats.setReserve(stats.getReserve() - REFUSAL_MANA);
                stats.drainStamina(REFUSAL_STAMINA * MagicKnobsConfig.staminaCost);
                stats.pauseRegen();
                stats.syncNow();
            }
            if (reader instanceof EntityPlayerMP caster) {
                // The binding pose holds the tip to the right of the sight line, clear of the book.
                double yaw = Math.toRadians(caster.rotationYaw);
                Vec3 tip = ChanneledCasting.wandTip(caster)
                    .addVector(-.53 * Math.cos(yaw), .14, -.53 * Math.sin(yaw));
                ChanneledCasting.wandHiss(caster, tip);
            }
            cancelBinding();
            return;
        }
        int count = ((WandItem) wand.getItem()).getSpellSlotCount(wand);
        ArrayList<ItemStack> sockets = new ArrayList<>(Collections.nCopies(count, null));
        sockets.set(slot, hasJournal() ? ModItems.SPELL_BOOK.createStack(bindingSpell) : stack);
        if (WandSpellBinding.apply(wand, sockets, SpellDataManager.current())
            .isSuccess()) {
            reader.inventory.markDirty();
            reader.inventoryContainer.detectAndSendChanges();
            worldObj.playSoundEffect(
                xCoord + .5,
                yCoord + 1,
                zCoord + .5,
                "uraltezauber:block.arcane_workbench.bind_spell",
                1,
                1);
        }
        cancelBinding();
    }

    public float lift(float partialTicks) {
        return smooth(previousLift + (lift - previousLift) * partialTicks);
    }

    public float runeAlpha(float partialTicks) {
        float alpha = lift(partialTicks);
        if (!refusing) return alpha;
        float age = Math.max(0, ticks - 1 + partialTicks - FLICKER_START);
        int i = (int) age;
        if (i >= FLICKER.length - 1) return 0;
        return alpha * (FLICKER[i] + (FLICKER[i + 1] - FLICKER[i]) * (age - i));
    }

    public float hover(float partialTicks) {
        return smooth(previousHover + (hover - previousHover) * partialTicks);
    }

    /** A signed angle. Only the loose leaf on one side rises at a time. */
    public float flutter(float partialTicks) {
        // The summons stirs alternating leaves even when the reader looks away. Use the
        // shared start tick so later lectern updates cannot replay the motion.
        if (trial != null && trial.hasKey("started") && worldObj != null) {
            double age = worldObj.getTotalWorldTime() - trial.getLong("started") + partialTicks;
            if (age >= 0 && age < 18) {
                double wave = Math.sin(Math.PI * age / 6);
                return (float) (16 * (1 - age / 18) * wave * Math.abs(wave));
            }
        }
        if (rustle <= 0) return 0;
        double phase = Math.PI * (rustle - partialTicks) / rustleLength;
        double amount = Math.sin(phase);
        return (float) (flutter * amount * amount) * hover(partialTicks);
    }

    public void aimed(boolean value) {
        if (value && !aimed && rustle == 0) rustleDelay = 2;
        aimed = value;
    }

    private static float smooth(float t) {
        return t * t * t * (t * (6 * t - 15) + 10);
    }

    public boolean isBinding(EntityPlayer player) {
        return worldObj.isRemote ? player.getEntityId() == readerId : player == reader;
    }

    public boolean busy() {
        return worldObj.isRemote ? readerId != -1 : reader != null;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (trial != null) tag.setTag("WizardTrial", trial.copy());
        if (bookOwner != null) {
            tag.setLong("BookOwnerMost", bookOwner.getMostSignificantBits());
            tag.setLong("BookOwnerLeast", bookOwner.getLeastSignificantBits());
        }
        tag.setInteger("Page", page);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        trial = tag.hasKey("WizardTrial", 10) ? tag.getCompoundTag("WizardTrial") : null;
        bookOwner = tag.hasKey("BookOwnerMost") ? new UUID(tag.getLong("BookOwnerMost"), tag.getLong("BookOwnerLeast"))
            : null;
        page = Math.max(0, Math.min(tag.getInteger("Page"), pages() - 1));
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        if (refusing) tag.setInteger("RefusalTicks", ticks);
        tag.setInteger("Reader", reader == null ? -1 : reader.getEntityId());
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        super.onDataPacket(manager, packet);
        NBTTagCompound tag = packet.func_148857_g();
        boolean wasBinding = busy();
        readerId = tag.getInteger("Reader");
        if (busy()) {
            refusing = tag.hasKey("RefusalTicks");
            ticks = tag.getInteger("RefusalTicks");
            if (!wasBinding) UralteZauber.proxy.playLecternBinding(this);
        } else if (refusing) {
            // Releasing early is an ordinary cancellation. Never relight a circle that has gone out.
            refusing = ticks >= FLICKER_START;
            ticks = REFUSE_TICKS + 1;
        }
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB
            .getBoundingBox(xCoord - .25, yCoord, zCoord - .25, xCoord + 1.25, yCoord + 1.9, zCoord + 1.25);
    }
}
