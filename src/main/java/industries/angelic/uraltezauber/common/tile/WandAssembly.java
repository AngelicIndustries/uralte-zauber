package industries.angelic.uraltezauber.common.tile;

import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.ItemsInUse;
import industries.angelic.uraltezauber.common.magic.MagicChanneling;
import industries.angelic.uraltezauber.common.magic.MagicStats;
import industries.angelic.uraltezauber.common.network.UralteZauberNetwork;
import industries.angelic.uraltezauber.common.player.PlayerSpellData;
import industries.angelic.uraltezauber.common.wand.WandMaterial;
import industries.angelic.uraltezauber.common.wand.WandParts;

/** The tabletop is separate from the dormant workbench inventory. A hold is never resumed from disk. */
public final class WandAssembly {

    public static final int RESULT = 3, SETTLE = 10;
    public static final float ROD_SCALE = .50F, ROD_CENTRE = -.015F;
    private final TileEntityArcaneWorkbench tile;
    private final ItemStack[] items = new ItemStack[4];
    private int facing;
    private EntityPlayer mage;
    private ItemStack wand;
    private int selected;
    private int caster = -1, paid, total, flux, settle;
    private WandParts recipe;
    private final WandLift motion = new WandLift();

    public float lift(float partial) {
        return motion.height(partial);
    }

    public float gather(float partial) {
        return motion.gather(partial);
    }

    WandAssembly(TileEntityArcaneWorkbench tile) {
        this.tile = tile;
    }

    public ItemStack item(int slot) {
        return items[slot];
    }

    public int facing() {
        return facing;
    }

    public boolean working() {
        return caster != -1;
    }

    public int caster() {
        return caster;
    }

    public float progress(float partial) {
        return working() && total > 0 ? Math.min(1, (paid + partial * flux) / total) : 0;
    }

    public float settling(float partial) {
        return Math.max(0, (settle - partial) / SETTLE);
    }

    public boolean empty() {
        return items[0] == null && items[1] == null && items[2] == null && items[3] == null;
    }

    public WandParts parts() {
        return WandParts.assemble(items[0], items[1], items[2]);
    }

    /** Leave an unfinished wand on a newly generated bench. The visitor supplies the crystal. */
    public void layOut(int facing, WandMaterial pommel, WandMaterial rod) {
        if (!empty() || pommel.slot != 0 || rod.slot != 1) return;
        this.facing = facing & 3;
        items[0] = pommel.stack(SpellElement.MAGIC);
        items[1] = rod.stack(SpellElement.MAGIC);
        tile.markChanged();
    }

    public void use(EntityPlayer player, float x, float z) {
        if (tile.getWorldObj().isRemote || working() || settle > 0 || !tile.canPlayerUse(player)) return;
        ItemStack held = player.getHeldItem();
        if (held == null) {
            int slot = items[RESULT] != null ? RESULT : nearest(x - .5, z - .5);
            if (slot < 0) return;
            player.inventory.setInventorySlotContents(player.inventory.currentItem, items[slot]);
            items[slot] = null;
        } else if (held.getItem() instanceof WandItem item) {
            begin(player, held, item);
            return;
        } else {
            WandMaterial material = WandMaterial.of(held);
            if (material == null || items[RESULT] != null || items[material.slot] != null) return;
            // The first piece fixes the diagonal, also when someone else places the next piece.
            if (empty()) facing = MathHelper.floor_double(player.rotationYaw / 90 + .5) & 3;
            ItemStack part = held.copy();
            part.stackSize = 1;
            items[material.slot] = part;
            if (!player.capabilities.isCreativeMode && --held.stackSize == 0)
                player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        player.inventory.markDirty();
        sound("random.pop", .28F, 1.35F);
        tile.markChanged();
    }

    private int nearest(double x, double z) {
        // Project onto the bench diagonal. The rod occupies the middle 14 pixels of its sprite.
        double along = (x * right() + z * forward()) * .5;
        if (items[1] != null && Math.abs(along - ROD_CENTRE) <= ROD_SCALE * 7 / 16) return 1;
        int nearest = -1;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < 3; ++i) {
            if (items[i] == null) continue;
            double d = (i - 1) * .32;
            double dx = x - right() * d, dz = z - forward() * d;
            double distance = dx * dx + dz * dz;
            if (distance < best) {
                nearest = i;
                best = distance;
            }
        }
        return nearest;
    }

    public int right() {
        return facing < 2 ? -1 : 1;
    }

    public int forward() {
        return facing == 0 || facing == 3 ? 1 : -1;
    }

    private void begin(EntityPlayer player, ItemStack held, WandItem item) {
        if (player.isUsingItem() || player.isSneaking() || !aimed(player)) return;
        WandParts plan = parts();
        String failure = refusal(player, held, plan);
        if (failure != null) {
            if (player instanceof EntityPlayerMP mp) UralteZauberNetwork.sendStatusMessage(mp, failure);
            return;
        }
        player.setItemInUse(held, held.getMaxItemUseDuration());
        if (ItemsInUse.of(player) != held) return;
        mage = player;
        caster = player.getEntityId();
        wand = held;
        selected = WandData.getSelectedSlot(held, item.getSpellSlotCount(held));
        recipe = plan;
        paid = 0;
        total = plan.mana();
        flux = plan.flux();
        tile.markChanged();
    }

    private String refusal(EntityPlayer player, ItemStack held, WandParts plan) {
        if (plan == null) return "message.uraltezauber.fusion.parts";
        if (player.capabilities.isCreativeMode) return null;
        if (!PlayerSpellData.getOrCreate(player)
            .isAwakened()) return "message.uraltezauber.wand.dormant";
        if (MagicChanneling.wandConductivity(held) < plan.flux()) return "message.uraltezauber.fusion.wand";
        MagicStats stats = MagicStats.getOrCreate(player);
        if (stats.outflux(plan.element()) < plan.flux()) return "message.uraltezauber.cast.insufficient_outflux";
        if (stats.getReserve() + 1e-9 < plan.mana()) return "message.uraltezauber.cast.insufficient_reserve";
        if (stats.getStamina() + 1e-9 < stats.assemblyDraw(plan.element(), plan.mana())
            .staminaDrain()) return "message.uraltezauber.fusion.tired";
        return null;
    }

    public boolean aimed(EntityPlayer player) {
        double eyeHeight = player.getEyeHeight() - (tile.getWorldObj().isRemote ? player.getDefaultEyeHeight() : 0);
        Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + eyeHeight, player.posZ);
        Vec3 look = player.getLookVec();
        MovingObjectPosition hit = player.worldObj
            .rayTraceBlocks(eye, eye.addVector(look.xCoord * 6, look.yCoord * 6, look.zCoord * 6));
        return hit != null && hit.blockX == tile.xCoord && hit.blockY == tile.yCoord && hit.blockZ == tile.zCoord;
    }

    private boolean holding() {
        if (!mage.isEntityAlive() || mage.worldObj != tile.getWorldObj()
            || mage.isSneaking()
            || mage.getHeldItem() != wand
            || ItemsInUse.of(mage) != wand
            || !aimed(mage)
            || !tile.canPlayerUse(mage)) return false;
        WandItem item = (WandItem) wand.getItem();
        return WandData.getSelectedSlot(wand, item.getSpellSlotCount(wand)) == selected;
    }

    void tick() {
        if (settle > 0) settle--;
        if (tile.getWorldObj() == null) return;
        if (tile.getWorldObj().isRemote) {
            if (working()) {
                paid = Math.min(total, paid + flux);
                UralteZauber.proxy.wandFusionTick(tile);
            }
            motion.tick(working(), progress(0));
            return;
        }
        if (!working()) return;
        int draw = Math.min(flux, total - paid);
        if (!holding() || !mage.capabilities.isCreativeMode && (MagicChanneling.wandConductivity(wand) < flux
            || MagicStats.getOrCreate(mage)
                .outflux(recipe.element()) < flux
            || !MagicStats.getOrCreate(mage)
                .feedAssembly(recipe.element(), draw))) {
            stop();
            tile.markChanged();
            return;
        }
        paid += draw;
        if (paid >= total) {
            Arrays.fill(items, null);
            items[RESULT] = recipe.fused();
            settle = SETTLE;
            stop();
            sound("uraltezauber:item.wand.levelup", .65F, 1.25F);
            tile.markChanged();
        }
    }

    private void sound(String key, float volume, float pitch) {
        tile.getWorldObj()
            .playSoundEffect(tile.xCoord + .5, tile.yCoord + .85, tile.zCoord + .5, key, volume, pitch);
    }

    void stop() {
        if (mage != null && ItemsInUse.of(mage) == wand) mage.clearItemInUse();
        caster = -1;
        mage = null;
        wand = null;
        recipe = null;
        paid = total = flux = 0;
    }

    void save(NBTTagCompound tag) {
        if (empty()) return;
        NBTTagCompound top = new NBTTagCompound();
        top.setInteger("facing", facing);
        for (int i = 0; i < items.length; i++)
            if (items[i] != null) top.setTag("slot" + i, items[i].writeToNBT(new NBTTagCompound()));
        tag.setTag("assembly", top);
    }

    void sync(NBTTagCompound tag) {
        if (working()) {
            tag.setInteger("smith", caster);
            tag.setInteger("paid", paid);
            tag.setInteger("mana", total);
            tag.setInteger("flux", flux);
        }
        tag.setInteger("settle", settle);
    }

    void load(NBTTagCompound tag) {
        stop();
        NBTTagCompound top = tag.getCompoundTag("assembly");
        facing = top.getInteger("facing") & 3;
        for (int i = 0; i < items.length; i++)
            items[i] = top.hasKey("slot" + i) ? ItemStack.loadItemStackFromNBT(top.getCompoundTag("slot" + i)) : null;
        settle = tag.getInteger("settle");
        if (tile.getWorldObj() != null && tile.getWorldObj().isRemote && tag.hasKey("smith")) {
            caster = tag.getInteger("smith");
            paid = tag.getInteger("paid");
            total = tag.getInteger("mana");
            flux = tag.getInteger("flux");
        }
    }
}
