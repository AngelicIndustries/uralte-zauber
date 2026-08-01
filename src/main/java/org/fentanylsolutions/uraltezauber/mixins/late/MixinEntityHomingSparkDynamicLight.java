package org.fentanylsolutions.uraltezauber.mixins.late;

import net.minecraft.entity.Entity;

import org.fentanylsolutions.uraltezauber.common.entity.EntityHomingSpark;
import org.fentanylsolutions.uraltezauber.config.ClientConfig;
import org.spongepowered.asm.mixin.Mixin;

import com.gtnewhorizons.angelica.api.BlockLightProvider;
import com.gtnewhorizons.angelica.dynamiclights.IDynamicLightSource;

/** Gives Homing Spark a moving cyan light when Angelica dynamic lights are available. */
@Mixin(EntityHomingSpark.class)
public abstract class MixinEntityHomingSparkDynamicLight implements IDynamicLightSource {

    @Override
    public int angelica$getLuminance() {
        return ClientConfig.enableDynamicLights ? 15 : 0;
    }

    @Override
    public int angelica$getLuminanceRGB() {
        return ClientConfig.enableDynamicLights ? BlockLightProvider.packRGB(4, 14, 15) : 0;
    }

    @Override
    public double angelica$getDynamicLightY() {
        Entity spark = (Entity) (Object) this;
        return spark.posY + spark.height * 0.5;
    }
}
