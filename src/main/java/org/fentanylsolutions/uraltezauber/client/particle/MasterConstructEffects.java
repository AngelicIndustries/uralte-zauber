package org.fentanylsolutions.uraltezauber.client.particle;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;

import org.fentanylsolutions.uraltezauber.client.audio.TimedConstructSound;
import org.fentanylsolutions.uraltezauber.common.entity.EntitySpellBoulder;
import org.fentanylsolutions.uraltezauber.common.entity.EntityTimedArea;
import org.fentanylsolutions.uraltezauber.common.entity.EntityZombiePortal;

public final class MasterConstructEffects {

    private static final Set<EntityTimedArea> LOOPS = Collections.newSetFromMap(new WeakHashMap<>());

    public static void portal(EntityZombiePortal portal) {
        if (LOOPS.add(portal)) Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new TimedConstructSound(portal, "uraltezauber:entity.zombie_spawner.ambient", .65F));
    }

    public static void boulder(EntitySpellBoulder rock, int count) {
        if (rock.onGround && LOOPS.add(rock)) Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(new TimedConstructSound(rock, "uraltezauber:entity.boulder.roll", .8F));
        if (count <= 0) return;
        var world = rock.worldObj;
        int x = MathHelper.floor_double(rock.posX), y = MathHelper.floor_double(rock.boundingBox.minY - .05),
            z = MathHelper.floor_double(rock.posZ);
        Block floor = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (floor.isAir(world, x, y, z)) {
            floor = Blocks.dirt;
            meta = 0;
        }
        String particle = "blockcrack_" + Block.getIdFromBlock(floor) + "_" + meta;
        boolean burst = count > 20;
        for (int i = 0; i < Math.min(80, count); i++) {
            double dx = (world.rand.nextDouble() - .5) * rock.width, dz = (world.rand.nextDouble() - .5) * rock.width;
            double dy = burst ? world.rand.nextDouble() * rock.height : .05;
            world.spawnParticle(
                particle,
                rock.posX + dx,
                rock.boundingBox.minY + dy,
                rock.posZ + dz,
                burst ? dx * .12 : 0,
                burst ? (dy - rock.height / 2) * .12 : .15,
                burst ? dz * .12 : 0);
        }
    }

    private MasterConstructEffects() {}
}
