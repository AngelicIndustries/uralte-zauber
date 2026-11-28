package industries.angelic.uraltezauber.client.render;

import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.api.artefact.ArtefactAccess;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.block.ModBlocks;
import industries.angelic.uraltezauber.common.compat.hand.PlayerHandCompat;
import industries.angelic.uraltezauber.common.item.ModItems;

@SideOnly(Side.CLIENT)
public final class MagicLightHighlights {

    public static final MagicLightHighlights INSTANCE = new MagicLightHighlights();

    public static void init() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent
    public void onDrawBlockHighlight(DrawBlockHighlightEvent event) {
        MovingObjectPosition target = event.target;
        if (target == null || target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
            || event.player.worldObj.getBlock(target.blockX, target.blockY, target.blockZ) != ModBlocks.MAGIC_LIGHT) {
            return;
        }
        ItemStack held = PlayerHandCompat.getPreferredWand(event.player);
        if (held == null || !(held.getItem() instanceof WandItem)
            || !ArtefactAccess.isActive(event.player, ModItems.CHARM_LIGHT)) {
            event.setCanceled(true);
        }
    }

    private MagicLightHighlights() {}
}
