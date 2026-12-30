package industries.angelic.uraltezauber.common.magic;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;

import industries.angelic.uraltezauber.api.item.ConjuredItemData;

/** The kinds of things a sustained cast can make that aren't constructs or minions: conjured items and effects. */
public final class SustainedParts {

    /** A sustained conjured item's lifetime: it lasts until let go, not this long. */
    private static final int ITEM_LIFETIME = Integer.MAX_VALUE / 4;
    private static final int DISMISS_TICKS = 8;

    /**
     * Makes a conjured item the caster just made last while the sustained cast being raised is paid for. Returns
     * whether it did.
     */
    public static boolean claimItem(EntityPlayer caster, ItemStack stack) {
        if (caster == null || SustainedCasts.raisingPlayer() != caster || !ConjuredItemData.isInitialized(stack))
            return false;
        long id = caster.worldObj.rand.nextLong();
        ConjuredItemData
            .initialize(stack, caster.worldObj.getTotalWorldTime(), ITEM_LIFETIME, ConjuredItemData.getPotency(stack));
        ConjuredItemData.markSustained(stack, id);
        return SustainedCasts.claim(caster.getUniqueID(), new ItemPart(caster, id));
    }

    /** Whether a conjured item lasts while its caster pays for it. */
    public static boolean isSustainedItem(ItemStack stack) {
        return ConjuredItemData.isSustained(stack);
    }

    /** Dismisses the player's sustained conjured items, which no cast pays for any more. */
    public static void dismissItems(EntityPlayer player) {
        long now = player.worldObj.getTotalWorldTime();
        for (ItemStack stack : player.inventory.mainInventory)
            if (isSustainedItem(stack)) ConjuredItemData.beginDismissal(stack, now, DISMISS_TICKS);
        for (ItemStack stack : player.inventory.armorInventory)
            if (isSustainedItem(stack)) ConjuredItemData.beginDismissal(stack, now, DISMISS_TICKS);
    }

    /** Claims an effect a sustained cast gives, if it is one given for as long as it is paid. */
    public static void claimEffect(EntityLivingBase target, PotionEffect effect) {
        if (target.worldObj.isRemote || effect.getDuration() < SustainedCasts.SUSTAINED_TICKS - SustainedCasts.INTERVAL)
            return;
        SustainedCasts.claimAny(new EffectPart(target, effect.getPotionID(), effect.getAmplifier()));
    }

    private static final class ItemPart implements SustainedCasts.Part {

        private final EntityPlayer caster;
        private final long id;
        /** The item while it steps aside for a cast replacing it, and where it was: carried, armour or inventory. */
        private ItemStack aside;
        private int asideSlot;
        private boolean asideCarried, asideArmour;

        private ItemPart(EntityPlayer caster, long id) {
            this.caster = caster;
            this.id = id;
        }

        private ItemStack find() {
            ItemStack carried = caster.inventory.getItemStack();
            if (matches(carried)) return carried;
            for (ItemStack stack : caster.inventory.mainInventory) if (matches(stack)) return stack;
            for (ItemStack stack : caster.inventory.armorInventory) if (matches(stack)) return stack;
            return null;
        }

        private boolean matches(ItemStack stack) {
            return ConjuredItemData.isSustained(stack) && ConjuredItemData.getSustainedId(stack) == id;
        }

        @Override
        public boolean stands() {
            ItemStack stack = find();
            return stack != null && !ConjuredItemData.isDismissing(stack);
        }

        @Override
        public void release() {
            ItemStack stack = find();
            if (stack != null) {
                ConjuredItemData.beginDismissal(stack, caster.worldObj.getTotalWorldTime(), DISMISS_TICKS);
                caster.inventory.markDirty();
            }
        }

        /**
         * Leaves the inventory while a recast replaces it, so that the new item, armour included, finds its place free;
         * let go after it, it is already gone.
         */
        @Override
        public void suspend() {
            if (matches(caster.inventory.getItemStack())) {
                aside = caster.inventory.getItemStack();
                asideCarried = true;
                caster.inventory.setItemStack(null);
                return;
            }
            ItemStack[][] places = { caster.inventory.mainInventory, caster.inventory.armorInventory };
            for (int place = 0; place < places.length; place++)
                for (int slot = 0; slot < places[place].length; slot++) if (matches(places[place][slot])) {
                    aside = places[place][slot];
                    asideSlot = slot;
                    asideArmour = place == 1;
                    places[place][slot] = null;
                    caster.inventory.markDirty();
                    return;
                }
        }

        /** Comes back where it was, after a recast that would have replaced it failed. */
        @Override
        public void resume() {
            if (aside == null) return;
            ItemStack[] places = asideArmour ? caster.inventory.armorInventory : caster.inventory.mainInventory;
            if (asideCarried) {
                if (caster.inventory.getItemStack() == null) caster.inventory.setItemStack(aside);
            } else if (places[asideSlot] == null) places[asideSlot] = aside;
            else caster.inventory.addItemStackToInventory(aside);
            aside = null;
            asideCarried = asideArmour = false;
            caster.inventory.markDirty();
        }

        @Override
        public Object subject() {
            return this;
        }
    }

    static final class EffectPart implements SustainedCasts.Part {

        private final EntityLivingBase target;
        private final int potion, amplifier;
        /** Whether it stepped aside for a cast replacing it, and the effect as it then stood, if any. */
        private boolean steppedAside;
        private PotionEffect aside;

        private EffectPart(EntityLivingBase target, int potion, int amplifier) {
            this.target = target;
            this.potion = potion;
            this.amplifier = amplifier;
        }

        @Override
        public boolean stands() {
            return target.isEntityAlive() && target.isPotionActive(potion);
        }

        @Override
        public void release() {
            // One that stepped aside for its replacement leaves that one's effect be
            if (steppedAside || !target.isPotionActive(potion)) return;
            steppedAside = true;
            withdraw();
        }

        int amplifierOn(EntityLivingBase entity, int id) {
            return !steppedAside && target == entity && potion == id ? amplifier : -1;
        }

        private void withdraw() {
            int remaining = SustainedCasts.retainedAmplifier(target, potion);
            if (remaining >= amplifier) return;
            target.removePotionEffect(potion);
            if (remaining >= 0)
                target.addPotionEffect(new PotionEffect(potion, SustainedCasts.SUSTAINED_TICKS, remaining));
        }

        @Override
        public void suspend() {
            steppedAside = true;
            PotionEffect active = target.getActivePotionEffect(net.minecraft.potion.Potion.potionTypes[potion]);
            if (active == null) return;
            aside = new PotionEffect(active);
            withdraw();
        }

        @Override
        public void resume() {
            if (aside != null && target.isEntityAlive()) target.addPotionEffect(aside);
            aside = null;
            steppedAside = false;
        }

        /** Tops the effect up, so that it never runs out while it is paid for. */
        @Override
        public void refresh() {
            PotionEffect active = target.getActivePotionEffect(net.minecraft.potion.Potion.potionTypes[potion]);
            if (active != null && active.getDuration() < SustainedCasts.SUSTAINED_TICKS / 2)
                target.addPotionEffect(new PotionEffect(potion, SustainedCasts.SUSTAINED_TICKS, amplifier));
        }

        @Override
        public Object subject() {
            return target;
        }
    }

    private SustainedParts() {}
}
