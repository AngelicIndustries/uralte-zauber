package industries.angelic.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.client.render.ProjectileScale;
import industries.angelic.uraltezauber.common.entity.EntityFirebolt;

/** Official animated magic-fire trail and lava-pop impact burst. */
@SideOnly(Side.CLIENT)
public final class FireboltEffects {

    private static final int PARTICLE_LIFETIME = 14;

    public static void spawnTrail(EntityFirebolt firebolt) {
        World world = firebolt.worldObj;
        IIcon[] firstAnimation = world == null ? null : FlameRayEffects.randomFlameAnimation(world);
        if (firstAnimation == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getMinecraft();
        float scale = ProjectileScale.of(firebolt);
        addFlame(
            minecraft,
            world,
            scale,
            firebolt.posX,
            firebolt.posY + firebolt.height / 2,
            firebolt.posZ,
            firstAnimation);
        if (firebolt.ticksExisted > 1) {
            addFlame(
                minecraft,
                world,
                scale,
                firebolt.posX - firebolt.motionX / 2 + world.rand.nextDouble() * 0.2 - 0.1,
                firebolt.posY + firebolt.height / 2 - firebolt.motionY / 2 + world.rand.nextDouble() * 0.2 - 0.1,
                firebolt.posZ - firebolt.motionZ / 2 + world.rand.nextDouble() * 0.2 - 0.1,
                FlameRayEffects.randomFlameAnimation(world));
        }
    }

    public static void spawnImpact(EntityFirebolt firebolt) {
        World world = firebolt.worldObj;
        if (world == null) {
            return;
        }
        for (int particle = 0; particle < 8 * ProjectileScale.of(firebolt); particle++) {
            world.spawnParticle(
                "lava",
                firebolt.posX + world.rand.nextDouble() - 0.5,
                firebolt.posY + firebolt.height / 2 + world.rand.nextDouble() - 0.5,
                firebolt.posZ + world.rand.nextDouble() - 0.5,
                0,
                0,
                0);
        }
    }

    private static void addFlame(Minecraft minecraft, World world, float scale, double x, double y, double z,
        IIcon[] animation) {
        if (animation != null) {
            minecraft.effectRenderer
                .addEffect(new EntityMagicFlameFX(world, x, y, z, 0, 0, 0, animation, PARTICLE_LIFETIME, scale, false));
        }
    }

    private FireboltEffects() {}
}
