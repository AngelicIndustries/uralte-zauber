package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.audio.CrystalTapSound;
import industries.angelic.uraltezauber.client.render.WandCastingAnimations;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.magic.CrystalTap;

@SideOnly(Side.CLIENT)
public final class CrystalFlowerEffects {

    public static void spawn(World world, double x, double y, double z, float red, float green, float blue,
        int lifetime) {
        Minecraft.getMinecraft().effectRenderer.addEffect(sparkle(world, x, y, z, red, green, blue, lifetime));
    }

    private static EntityMagicSparkleFX sparkle(World world, double x, double y, double z, float red, float green,
        float blue, int lifetime) {
        return new EntityMagicSparkleFX(
            world,
            x,
            y,
            z,
            0,
            .01,
            0,
            lifetime,
            MagicMissileEffects.sparkleIcons(),
            red,
            green,
            blue,
            red,
            green,
            blue);
    }

    /** Only a successful transfer sends motes from the contacted face to the wand. */
    public static void draw(int entityId, double x, double y, double z) {
        Minecraft mc = Minecraft.getMinecraft();
        World world = mc.theWorld;
        if (!(world.getEntityByID(entityId) instanceof EntityPlayer mage)) return;
        CrystalTapSound.pulse(mage, x, y, z);
        mc.effectRenderer.addEffect(
            sparkle(
                world,
                x + world.rand.nextGaussian() * .07,
                y + world.rand.nextGaussian() * .07,
                z + world.rand.nextGaussian() * .07,
                .5F + world.rand.nextFloat() / 2,
                .5F + world.rand.nextFloat() / 2,
                .5F + world.rand.nextFloat() / 2,
                20 + world.rand.nextInt(10)).towards(() -> tip(mc, mage)));
    }

    private static Vec3 tip(Minecraft mc, EntityPlayer mage) {
        Vec3 rendered = WandCastingDiagnostics.latestRenderedTip(mage, CrystalTap.EFFECT, CastingHand.MAIN_HAND);
        if (rendered != null) return rendered;
        return mage == mc.thePlayer && mc.gameSettings.thirdPersonView == 0
            ? WandCastingAnimations.firstPersonRayOrigin(mage, CastingHand.MAIN_HAND, 1)
            : RayCasting.visualOrigin(mage);
    }

    private CrystalFlowerEffects() {}
}
