package org.fentanylsolutions.uraltezauber.common.world;

import net.minecraft.init.Blocks;
import net.minecraftforge.event.entity.player.BonemealEvent;

import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.config.WorldgenConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public final class CrystalFlowerBonemealHandler {

    public static final CrystalFlowerBonemealHandler INSTANCE = new CrystalFlowerBonemealHandler();

    @SubscribeEvent
    public void onBonemeal(BonemealEvent event) {
        if (event.world.isRemote || !WorldgenConfig.bonemealGrowsCrystalFlowers || event.block != Blocks.grass) {
            return;
        }

        int x = event.x + event.world.rand.nextInt(8) - event.world.rand.nextInt(8);
        int y = event.y + event.world.rand.nextInt(4) - event.world.rand.nextInt(4);
        int z = event.z + event.world.rand.nextInt(8) - event.world.rand.nextInt(8);
        if (CrystalFlowerGenerationRules
            .allowsFlowers(event.world.provider.dimensionId, event.world.getBiomeGenForCoords(x, z))
            && event.world.isAirBlock(x, y, z)
            && (!event.world.provider.isHellWorld || y < 127)
            && ModBlocks.CRYSTAL_FLOWER.canBlockStay(event.world, x, y, z)) {
            event.world.setBlock(x, y, z, ModBlocks.CRYSTAL_FLOWER, 0, 2);
        }
    }

    private CrystalFlowerBonemealHandler() {}
}
