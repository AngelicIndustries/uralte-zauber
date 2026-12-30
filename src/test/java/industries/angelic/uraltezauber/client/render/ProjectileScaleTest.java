package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;

import net.minecraft.entity.passive.EntityPig;
import net.minecraft.util.Vec3;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.entity.EntityForceArrow;
import industries.angelic.uraltezauber.common.entity.EntityIceball;
import industries.angelic.uraltezauber.common.entity.EntityLightningArrow;
import industries.angelic.uraltezauber.common.entity.EntitySpellShulkerBullet;
import industries.angelic.uraltezauber.common.entity.EntityThunderbolt;
import industries.angelic.uraltezauber.testutil.SpellTestWorld;
import io.netty.buffer.Unpooled;

public class ProjectileScaleTest {

    @Test
    public void growthOpensUpOutsideTheFirstBlock() {
        assertEquals(1, ProjectileScale.atDistance(3, .25F), 0);
        assertEquals(2, ProjectileScale.atDistance(3, 2.5F), 0);
        assertEquals(3, ProjectileScale.atDistance(3, 4), 0);
        assertEquals(3, ProjectileScale.atDistance(3, 40), 0);
        assertEquals(1, ProjectileScale.atDistance(1, 40), 0);
    }

    @Test
    public void eachProjectileGrowsFromItsOwnBaseDamage() {
        var world = new SpellTestWorld();
        var owner = OwnerIdentity.of(new EntityPig(world));
        for (int extra : new int[] { 0, 2, 24 }) {
            float expected = extra == 0 ? 1 : extra == 2 ? 1.6F : 3;
            assertEquals(expected, ProjectileScale.of(new EntityForceArrow(world, owner, 7 + extra)), .001);
            assertEquals(expected, ProjectileScale.of(new EntityLightningArrow(world, owner, 7 + extra)), .001);
            assertEquals(
                expected,
                ProjectileScale.of(new EntityThunderbolt(world, owner, 1, 64, 3, 3 + extra, 0)),
                .001);
            var bullet = new EntitySpellShulkerBullet(world);
            bullet.initialize(owner, 1, 64, 3, 600, .15625, 4 + extra, 0);
            assertEquals(expected, ProjectileScale.of(bullet), .001);
            assertEquals(.3125, bullet.width, 0);
        }
    }

    @Test
    public void iceballKeepsItsVisualPowerInTransitWithoutChangingCollisionSize() {
        var world = new SpellTestWorld();
        var ball = new EntityIceball(world, OwnerIdentity.of(new EntityPig(world)), 1, 64, 3);
        ball.configure(10, 100, 0, Vec3.createVectorHelper(0, 0, 1), 20);
        var bytes = Unpooled.buffer();
        ball.writeSpawnData(bytes);
        var copy = new EntityIceball(world);
        copy.readSpawnData(bytes);
        assertEquals(2.5F, ProjectileScale.of(copy), .001);
        assertEquals(.5F, copy.width, 0);
    }
}
