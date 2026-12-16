package industries.angelic.uraltezauber.client.render;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.UralteZauber;
import industries.angelic.uraltezauber.common.statue.FrozenEntityState;
import industries.angelic.uraltezauber.common.statue.MultipartEntitySupport;
import industries.angelic.uraltezauber.common.statue.StatueMaterial;

/** The skins statues and the flesh potions take on, and the material a living entity is drawn in now. */
@SideOnly(Side.CLIENT)
public final class StatueSkins {

    public static final ResourceLocation ICE = new ResourceLocation(
        UralteZauber.MODID,
        "textures/entity/ice_statue_skin.png");
    public static final ResourceLocation STONE = new ResourceLocation("textures/blocks/stone.png");
    public static final ResourceLocation OAK = new ResourceLocation("textures/blocks/log_oak.png");
    public static final ResourceLocation IRON = new ResourceLocation("textures/blocks/iron_block.png");
    public static final ResourceLocation DIAMOND = new ResourceLocation("minecraft:textures/blocks/diamond_block.png");
    /** Pale blue at 0.76 alpha. */
    public static final int ICE_TINT = 0xC2B8E0FF;

    /** The statue material of {@code entity}, or of the mob it is a part of. */
    public static StatueMaterial material(EntityLivingBase entity) {
        EntityLivingBase owner = MultipartEntitySupport.resolveLivingOwner(entity);
        return FrozenEntityState.material(owner == null ? entity : owner);
    }

    public static ResourceLocation pattern(StatueMaterial material) {
        return material == StatueMaterial.ICE ? ICE : material == StatueMaterial.STONE ? STONE : null;
    }

    public static int tint(StatueMaterial material) {
        return material == StatueMaterial.ICE ? ICE_TINT : SkinTextureCache.OPAQUE_WHITE;
    }

    /** The texture width the model's UVs assume, or 0 for a model drawn without its own boxes, as GeckoLib's. */
    public static int textureWidth(ModelBase model) {
        if (model == null || model.boxList == null || model.boxList.isEmpty()) return 0;
        ModelRenderer firstPart = model.boxList.get(0);
        return firstPart == null ? 0 : (int) firstPart.textureWidth;
    }

    private StatueSkins() {}
}
