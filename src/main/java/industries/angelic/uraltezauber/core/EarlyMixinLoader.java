package industries.angelic.uraltezauber.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;
import industries.angelic.angellib.core.AngelEarlyMixinLoader;
import industries.angelic.uraltezauber.UralteZauber;

@SuppressWarnings("unused")
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class EarlyMixinLoader extends AngelEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + UralteZauber.MODID + ".early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        List<String> mixins = new ArrayList<>();
        mixins.add("MixinChunk");
        mixins.add("MixinEntityPossession");
        mixins.add("MixinPossessionProjectile");
        mixins.add("MixinHorsePossessionInventory");
        mixins.add("MixinPossessionChunkView");
        mixins.add("MixinPossessionTrackingView");
        mixins.add("MixinPossessionTracker");
        mixins.add("MixinPossessionWorld");
        mixins.add("MixinPossessionNearbyPackets");
        mixins.add("MixinPossessionAroundPoint");
        mixins.add("MixinEntityLivingBasePossession");
        mixins.add("MixinEntityLivingBaseBulletLevitation");
        mixins.add("MixinEntityLivingBaseSustainedEffects");
        mixins.add("MixinEndermanPossession");
        mixins.add("MixinNetHandlerPossession");
        mixins.add("MixinWorldTimeDilation");
        mixins.add("MixinNetHandlerTimeDilation");
        mixins.add("MixinEntityArrow");
        mixins.add("MixinEntityFrozenCollision");
        mixins.add("MixinWorldFrozenUpdate");
        mixins.add("MixinEntityFirstUpdateAccessor");
        mixins.add("MixinWorldStatuePartCollision");
        mixins.add("MixinWorldWizardSeals");
        mixins.add("MixinMaterialBuoyancy");
        mixins.add("MixinEntityOrientedBounds");
        mixins.add("MixinEntityLivingBaseFrozenInterpolation");
        mixins.add("MixinEntityLivingBaseWizardArmour");
        mixins.add("MixinEntityPlayerWizardArmour");
        mixins.add("MixinEntityLivingParalysis");
        mixins.add("MixinMindControlMelee");
        mixins.add("MixinAmuletPotionImmunity");
        mixins.add("MixinFoodStatsEnfeeblement");
        mixins.add("MixinFoodStatsAccessor");
        mixins.add("MixinEntityPlayerItemInUseAccessor");
        mixins.add("MixinTileEntityArcaneLock");
        mixins.add("MixinBlockArcaneLock");
        mixins.add("MixinBlockSilkDrop");
        mixins.add("MixinEntityIronGolem");
        mixins.add("MixinEntityPlayerInteraction");
        mixins.add("MixinEntityPlayerMPMobileArcaneLock");
        mixins.add("MixinEntityMinecartMobileArcaneLockDamage");
        mixins.add("MixinEntityMinecartContainerMobileArcaneLock");
        mixins.add("MixinEntitySnowman");
        mixins.add("MixinPotion");
        mixins.add("MixinPotionEffect");
        mixins.add("MixinSlot");
        mixins.add("MixinTileEntityDispenser");
        if (FMLLaunchHandler.side()
            .isClient()) {
            mixins.add("MixinTileEntityChestArcaneSeal");
            mixins.add("MixinRenderMinecartArcaneSeal");
            mixins.add("MixinRenderManagerTimeDilation");
            mixins.add("MixinRenderManagerDispelPreview");
            mixins.add("MixinRenderManagerStatueMaterial");
            mixins.add("MixinRendererLivingEntityModelAccessor");
            mixins.add("MixinTessellatorGreyPulse");
            mixins.add("MixinTextureManagerGreyPulse");
            mixins.add("MixinPossessionCamera");
            mixins.add("MixinHammerImpactCamera");
            mixins.add("MixinPossessionPlayerInput");
            mixins.add("MixinPossessionMovement");
            mixins.add("MixinPossessionAnimation");
            mixins.add("MixinPossessionVelocity");
            mixins.add("MixinPossessionSound");
            mixins.add("MixinLivingTimeInterpolation");
            mixins.add("MixinClientTimeInterpolation");
            mixins.add("MixinEntityParalysisLook");
            mixins.add("MixinMovementInputParalysis");
            mixins.add("MixinCastingMoveSpeed");
            mixins.add("MixinItemRenderer");
            mixins.add("MixinLecternUse");
            mixins.add("MixinCrystalFlower");
            mixins.add("MixinGuiIngameWandHighlight");
            mixins.add("MixinModelBipedCastingPose");
            mixins.add("MixinTextureManagerLivingMaterial");
            mixins.add("MixinRenderItem");
            mixins.add("MixinRenderMirageShadow");
            mixins.add("MixinModelBoxMirage");
            mixins.add("MixinModelRendererMirage");
            mixins.add("MixinRenderGlobalMirageBounds");
            mixins.add("MixinRendererLivingEntity");
            mixins.add("MixinThreadDownloadImageDataAccessor");
        }
        return mixins;
    }
}
