package org.fentanylsolutions.uraltezauber.common.spell;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemStack;

/** Shared draw timing; only the server turns a completed release into a projectile. */
public final class PossessionBow {

    public static boolean supports(EntityLivingBase body) {
        return body instanceof EntitySkeleton && body.getHeldItem() != null
            && body.getHeldItem()
                .getItem() instanceof ItemBow;
    }

    public static float power(float ticks) {
        float t = Math.max(0, ticks) / 20F;
        return Math.min(1, (t * t + t * 2) / 3F);
    }

    public static final class Draw {

        private long started = Long.MIN_VALUE;
        private ItemStack bow;

        public void cancel() {
            started = Long.MIN_VALUE;
            bow = null;
        }

        public float ticks(long now, float partial) {
            return started == Long.MIN_VALUE ? 0 : Math.max(0, now - started + partial);
        }

        public boolean active() {
            return started != Long.MIN_VALUE;
        }

        /** -1 means no shot; releasing before the vanilla minimum draw also produces no shot. */
        public float update(ItemStack held, boolean pressed, boolean canceled, long now) {
            if (canceled || held == null || !(held.getItem() instanceof ItemBow)) {
                cancel();
                return -1;
            }
            if (active() && held != bow) {
                cancel();
                return -1;
            }
            if (pressed) {
                if (!active()) {
                    bow = held;
                    started = now;
                }
                return -1;
            }
            float strength = power(ticks(now, 0));
            boolean wasActive = active();
            cancel();
            return wasActive && strength >= .1F ? strength : -1;
        }
    }

    private PossessionBow() {}
}
