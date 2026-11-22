package org.fentanylsolutions.uraltezauber.common.magic;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Vec3;

import org.fentanylsolutions.uraltezauber.UralteZauber;
import org.fentanylsolutions.uraltezauber.api.spell.ChannelDefinition;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

/**
 * What a backfire does to its caster, by the {@code "kind"} its spell's data names:
 * <ul>
 * <li>{@code hurt}: a share of the spell's damage or healing ({@code "from"} names another property) as magic damage,
 * or {@code "amount"} of it;</li>
 * <li>{@code status}: the {@code "potion"} for {@code "seconds"}, or for as long as the {@code "seconds_from"} property
 * lasts, at {@code "amplifier"};</li>
 * <li>{@code burn}: a share of the {@code "from"} property's seconds of burning;</li>
 * <li>{@code push}: flung {@code "forward"} along the caster's look (backwards when negative) and {@code "up"}, each
 * times the {@code "scale_from"} property where one is named;</li>
 * <li>{@code crush}: {@code "amount"} of damage, as from inside a block;</li>
 * <li>{@code hostile_zombie}: a zombie rises beside the caster and turns on them.</li>
 * </ul>
 */
final class ChannelBackfires {

    static void apply(EntityPlayerMP caster, ChannelDefinition.Backfire backfire, DataChannel spell, int notch) {
        switch (backfire.getKind()) {
            case "hurt" -> {
                ResourceLocation from = property(backfire, "from", spell.harm());
                double amount = backfire.number("amount", -1);
                if (amount < 0) amount = from == null ? 0 : spell.read(from, notch) * spell.backfireShare();
                if (amount > 0) caster.attackEntityFrom(DamageSource.magic, (float) amount);
            }
            case "status" -> {
                Potion potion = potion(backfire.string("potion"));
                if (potion == null) return;
                ResourceLocation from = property(backfire, "seconds_from", null);
                double seconds = from != null ? spell.read(from, notch) : backfire.number("seconds", 5);
                caster.addPotionEffect(
                    new PotionEffect(
                        potion.id,
                        (int) Math.round(seconds * 20),
                        (int) Math.round(backfire.number("amplifier", 0))));
            }
            case "burn" -> {
                ResourceLocation from = property(backfire, "from", null);
                double seconds = from != null ? spell.read(from, notch) * spell.backfireShare()
                    : backfire.number("seconds", 3);
                caster.setFire(Math.max(1, (int) Math.round(seconds)));
            }
            case "push" -> {
                ResourceLocation from = property(backfire, "scale_from", null);
                double scale = from != null ? spell.read(from, notch) : 1;
                push(caster, backfire.number("forward", 0) * scale, backfire.number("up", 0) * scale);
            }
            case "crush" -> caster.attackEntityFrom(DamageSource.inWall, (float) backfire.number("amount", 2));
            case "hostile_zombie" -> hostileZombie(caster);
            default -> UralteZauber.LOG.warn(
                "Unknown backfire kind {} for {}",
                backfire.getKind(),
                spell.definition()
                    .getId());
        }
    }

    private static ResourceLocation property(ChannelDefinition.Backfire backfire, String key,
        ResourceLocation fallback) {
        String name = backfire.string(key);
        return name == null ? fallback : SpellIds.parse(name);
    }

    /**
     * A status by its name: Minecraft's own as its potion names it, such as {@code moveSlowdown}, or one of this mod's
     * by its short name, such as {@code frost}; null for none.
     */
    static Potion potion(String name) {
        if (name == null) return null;
        for (Potion potion : Potion.potionTypes) {
            if (potion == null) continue;
            String own = potion.getName();
            if (own.equals(name) || own.equals("potion." + name) || own.equals("potion.uraltezauber." + name))
                return potion;
        }
        return null;
    }

    /** Pushes the caster along where they look, {@code forward} of it (backwards when negative), and up. */
    private static void push(EntityPlayerMP caster, double forward, double up) {
        Vec3 look = caster.getLookVec();
        double length = Math.max(1.0E-6, Math.sqrt(look.xCoord * look.xCoord + look.zCoord * look.zCoord));
        caster.motionX = look.xCoord / length * forward;
        caster.motionZ = look.zCoord / length * forward;
        caster.motionY = Math.max(caster.motionY, up);
        caster.velocityChanged = true;
    }

    /** The summoned dead rise as their own, and turn on their summoner. */
    private static void hostileZombie(EntityPlayerMP caster) {
        EntityZombie zombie = new EntityZombie(caster.worldObj);
        Vec3 look = caster.getLookVec();
        zombie.setLocationAndAngles(caster.posX + look.xCoord * 2, caster.posY, caster.posZ + look.zCoord * 2, 0, 0);
        caster.worldObj.spawnEntityInWorld(zombie);
        zombie.setAttackTarget(caster);
    }

    private ChannelBackfires() {}
}
