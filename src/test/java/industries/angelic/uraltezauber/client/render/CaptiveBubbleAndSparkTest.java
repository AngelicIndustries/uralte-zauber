package industries.angelic.uraltezauber.client.render;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.world.World;

import org.junit.Test;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;
import industries.angelic.uraltezauber.common.entity.EntityBubble;

public class CaptiveBubbleAndSparkTest {

    @Test
    public void bubbleFitsItsCaptiveWhileEntrapmentHasAFixedDiameter() {
        EntityZombie captive = new EntityZombie((World) null);
        captive.height = 4;
        OwnerIdentity owner = OwnerIdentity.of(new EntityZombie((World) null));
        EntityBubble water = new EntityBubble(null, owner, 100, captive);
        EntityBubble dark = new EntityBubble(null, owner, 100, captive, 10, 1);
        water.ticksExisted = dark.ticksExisted = 20;
        assertEquals(5.35, RenderBubble.diameter(water, 0, true), 0.0001);
        assertEquals(3, RenderBubble.diameter(dark, 0, true), 0);
        dark.ticksExisted = 4;
        float growing = RenderBubble.diameter(dark, 0.5F, true);
        assertEquals(3 * Math.pow(0.45, 0.4), growing, 0.0001);
        dark.ticksExisted = 95;
        assertEquals(growing, RenderBubble.diameter(dark, 0.5F, true), 0.0001);
        dark.ticksExisted = 100;
        assertEquals(0, RenderBubble.diameter(dark, 0, true), 0);
    }

    @Test
    public void sphereEnclosesCornersWithoutEnlargingTheOriginalSprite() {
        EntityZombie captive = new EntityZombie((World) null);
        captive.width = 0.9F;
        captive.height = 1.4F;
        EntityBubble bubble = new EntityBubble(null, OwnerIdentity.of(new EntityZombie((World) null)), 100, captive);
        bubble.ticksExisted = 10;
        assertEquals(2, RenderBubble.diameter(bubble, 0, false), 0.0001);
        assertEquals(Math.sqrt(2 * 0.9 * 0.9 + 1.4 * 1.4) + 0.75, RenderBubble.diameter(bubble, 0, true), 0.0001);
    }

    @Test
    public void transparentSurfacesKeepSceneDepthAndHaveBothShaderStages() {
        assertFalse(new RenderBubble().writesDepth());
        assertFalse(new RenderHomingSpark().writesDepth());
        for (String file : new String[] { "homing_spark.frag", "spell_billboard.vert", "captive_bubble.frag",
            "time_bubble.vert" }) {
            assertNotNull(file, getClass().getResource("/assets/uraltezauber/shaders/" + file));
        }
    }
}
