package industries.angelic.uraltezauber.client.render;

import net.minecraft.entity.Entity;

import industries.angelic.uraltezauber.common.entity.EntityDarknessOrb;
import industries.angelic.uraltezauber.common.entity.EntityDart;
import industries.angelic.uraltezauber.common.entity.EntityFirebolt;
import industries.angelic.uraltezauber.common.entity.EntityForceOrb;
import industries.angelic.uraltezauber.common.entity.EntityIceLance;
import industries.angelic.uraltezauber.common.entity.EntityIceShard;
import industries.angelic.uraltezauber.common.entity.EntityLargeMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityLightningDisc;
import industries.angelic.uraltezauber.common.entity.EntityMagicFireball;
import industries.angelic.uraltezauber.common.entity.EntityMagicMissile;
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
        return 1;
    }

    // Two damage per doubling on most projectiles. Keep a readable silhouette even on the largest spells.
    static float charged(float damage, float original) {
        return Math.max(1, Math.min(3, 1 + .3F * (damage - original)));
    }
}
