package org.fentanylsolutions.uraltezauber.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.util.IIcon;

import org.fentanylsolutions.uraltezauber.common.entity.EntityFlamecatcherArrow;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class FlamecatcherEffects {

    public static void trail(EntityFlamecatcherArrow arrow) {
        if (arrow.worldObj == null) return;
        for (int i = 0; i < 2; i++) {
            IIcon[] animation = FlameRayEffects.randomFlameAnimation(arrow.worldObj);
            if (animation == null) return;
            Minecraft.getMinecraft().effectRenderer.addEffect(
                new EntityMagicFlameFX(
                    arrow.worldObj,
                    arrow.posX - arrow.motionX * i / 2,
                    arrow.posY - arrow.motionY * i / 2,
                    arrow.posZ - arrow.motionZ * i / 2,
                    0,
                    0,
                    0,
                    animation,
                    14,
                    1,
                    false));
        }
    }

    private FlamecatcherEffects() {}
}
