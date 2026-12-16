package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.audio.CrystalTapSound;
import industries.angelic.uraltezauber.client.render.WandCastingAnimations;
import industries.angelic.uraltezauber.client.render.WandCastingDiagnostics;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.casting.RayCasting;
import industries.angelic.uraltezauber.common.compat.hand.CastingHand;
import industries.angelic.uraltezauber.common.magic.CrystalTap;
import industries.angelic.uraltezauber.common.tile.TileEntityRawCrystal;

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
        // Keep the hum continuous even when a wilting flower only gives off an occasional mote.
        int bx = MathHelper.floor_double(x), by = MathHelper.floor_double(y), bz = MathHelper.floor_double(z);
        if (world.getBlock(bx, by, bz) == ModBlocks.CRYSTAL_FLOWER
            && world.getTileEntity(bx, by, bz) instanceof TileEntityRawCrystal flower
            && world.rand.nextDouble() >= flower.fraction()) return;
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

    /** A fast expanding shell, with the same palette and animation as the wild flower. */
    public static void burst(World world, double x, double y, double z, double power) {
        if (world == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        for (int i = 0; i < 24 + 28 * power; i++) {
            Vec3 unit = Vec3
                .createVectorHelper(world.rand.nextGaussian(), world.rand.nextGaussian(), world.rand.nextGaussian())
                .normalize();
            double speed = (.12 + .1 * power) * (.55 + .45 * world.rand.nextFloat());
            EntityMagicSparkleFX mote = sparkle(
                world,
                x,
                y,
                z,
                .5F + world.rand.nextFloat() / 2,
                .5F + world.rand.nextFloat() / 2,
                .5F + world.rand.nextFloat() / 2,
                20 + world.rand.nextInt(10));
            mote.motionX = speed * unit.xCoord;
            mote.motionY = speed * unit.yCoord;
            mote.motionZ = speed * unit.zCoord;
            mc.effectRenderer.addEffect(mote);
        }
    }

    private CrystalFlowerEffects() {}
}
