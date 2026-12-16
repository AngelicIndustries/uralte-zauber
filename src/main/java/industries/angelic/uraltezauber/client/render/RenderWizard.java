package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.ResourceLocation;

import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.entity.EntityWizard;

public final class RenderWizard extends RenderBiped {

    public RenderWizard() {
        super(new ModelBiped(), .5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLiving entity) {
        return new ResourceLocation(UralteZauber.MODID, "textures/entity/" + ((EntityWizard) entity).skin() + ".png");
    }
}
