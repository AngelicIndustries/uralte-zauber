package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;
import industries.angelic.uraltezauber.common.entity.EntityDart;
import industries.angelic.uraltezauber.common.entity.EntityFirebolt;
import industries.angelic.uraltezauber.common.entity.EntityForceArrow;
import industries.angelic.uraltezauber.common.entity.EntityForceOrb;
import industries.angelic.uraltezauber.common.entity.EntityHomingSpark;
import industries.angelic.uraltezauber.common.entity.EntityIceLance;
import industries.angelic.uraltezauber.common.entity.EntityIceShard;
import industries.angelic.uraltezauber.common.entity.EntityIceball;
import industries.angelic.uraltezauber.common.entity.EntityLargeMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMagicMissile;
import industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet;
import industries.angelic.uraltezauber.common.entity.EntityThunderbolt;
import industries.angelic.uraltezauber.common.magic.FireballChannel;

/** The body and trail use the same damage carried by the projectile, even after its caster puts the wand away. */
public final class ProjectileScale {

    private ProjectileScale() {}

    public static float of(Entity entity) {
        if (entity instanceof EntityLargeMagicFireball large) return charged(large.getSpellDamage(), 6);
        if (entity instanceof EntityMagicFireball fireball)
            return (float) FireballChannel.sizeFor(fireball.getSpellDamage());
        if (entity instanceof EntityFirebolt bolt) return charged(bolt.getSpellDamage(), 5);
        if (entity instanceof EntityMagicMissile missile) return charged(missile.getSpellDamage(), 3);
        if (entity instanceof EntityLightningDisc disc) return charged(disc.getSpellDamage(), 12);
        if (entity instanceof EntityDarknessOrb orb) return charged(orb.getSpellDamage(), 8);
        if (entity instanceof EntityForceOrb orb) return charged(orb.getDamage(), 4);
        if (entity instanceof EntityIceShard shard) return charged(shard.getSpellDamage(), 6);
        if (entity instanceof EntityIceLance lance) return charged(lance.getSpellDamage(), 10);
        if (entity instanceof EntityDart dart) return charged(dart.getSpellDamage(), 4);
        if (entity instanceof EntityThunderbolt shot) return charged(shot.getSpellDamage(), 3);
        if (entity instanceof EntityHomingSpark shot) return charged(shot.getSpellDamage(), 6);
        if (entity instanceof EntityIceball shot) return charged(shot.getSpellDamage(), 5);
        if (entity instanceof EntityLightningArrow shot) return charged(shot.getSpellDamage(), 7);
        if (entity instanceof EntityForceArrow shot) return charged(shot.getSpellDamage(), 7);
        if (entity instanceof EntitySpellShulkerBullet shot) return charged(shot.getPower(), 4);
        return 1;
    }

    /** Let the projectile clear the crosshair before opening up to full size. */
    public static float visible(Entity shot) {
        Minecraft client = Minecraft.getMinecraft();
        float scale = of(shot);
        if (client.gameSettings.thirdPersonView != 0 || client.renderViewEntity == null) return scale;
        return atDistance(scale, client.renderViewEntity.getDistanceToEntity(shot));
    }

    static float atDistance(float scale, float distance) {
        float t = Math.min(1, Math.max(0, (distance - 1) / 3));
        return 1 + (scale - 1) * t * t * (3 - 2 * t);
    }

    // Two damage per doubling on most projectiles. Keep a readable silhouette even on the largest spells.
    static float charged(float damage, float original) {
        return Math.max(1, Math.min(3, 1 + .3F * (damage - original)));
    }
}
