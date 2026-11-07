package org.fentanylsolutions.uraltezauber.gametest;

import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.carried;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.revived;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.wand;
import static org.fentanylsolutions.uraltezauber.gametest.AmuletGameTests.withoutLimbo;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import org.fentanylsolutions.uraltezauber.api.artefact.ArtefactAccess;
import org.fentanylsolutions.uraltezauber.common.block.ModBlocks;
import org.fentanylsolutions.uraltezauber.common.item.AmuletResurrection;
import org.fentanylsolutions.uraltezauber.common.item.ModItems;
import org.fentanylsolutions.uraltezauber.common.spell.Resurrection;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;

import openblocks.common.tileentity.TileEntityGrave;

/**
 * In-world tests of the OpenBlocks grave integration, run with {@code /uztest openblocks}. Registered only when
 * OpenBlocks is loaded.
 */
public final class OpenBlocksGameTests {

    private OpenBlocksGameTests() {}

    @GameTest(timeout = 400, description = "A revived player gets their grave back, slot for slot, where it stood")
    public static void revivalRestoresTheGrave(TestContext t) {
        withoutLimbo(t);
        TestPlayer player = immortal(t);
        EntityPlayerMP dead = player.entity();
        Resurrection.Grave[] grave = new Resurrection.Grave[1];
        EntityPlayerMP[] alive = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> dead.attackEntityFrom(DamageSource.generic, 1000))
            .waitUntil("the grave is placed", () -> graveOf(t, dead) != null, 20)
            .waitTicks(205)
            .then(() -> {
                grave[0] = graveOf(t, dead);
                AmuletResurrection.request(dead);
                alive[0] = revived(t, dead);
                t.check(alive[0] != null, "the player should be revived");
                t.adopt(alive[0]);
                checkRestored(t, alive[0], grave[0]);
            })
            .succeed();
    }

    @GameTest(timeout = 400, description = "Revived on a grave placed in the air, you stand on a spectral block")
    public static void revivalOnFloatingGraveStandsOnSpectralBlock(TestContext t) {
        withoutLimbo(t);
        TestPlayer player = immortal(t);
        EntityPlayerMP dead = player.entity();
        Resurrection.Grave[] grave = new Resurrection.Grave[1];
        EntityPlayerMP[] alive = new EntityPlayerMP[1];
        t.sequence()
            .waitTicks(2)
            .then(() -> {
                // Well beyond the grave search range above the floor, so OpenBlocks gives the grave a dirt base.
                player.teleport(t.x(0), t.y(60), t.z(0));
                dead.attackEntityFrom(DamageSource.generic, 1000);
            })
            .waitUntil("the grave is placed", () -> graveOf(t, dead) != null, 20)
            .then(() -> {
                grave[0] = graveOf(t, dead);
                Resurrection.Grave g = grave[0];
                t.cleanup(() -> {
                    t.world()
                        .setBlockToAir(g.x(), g.y(), g.z());
                    t.world()
                        .setBlockToAir(g.x(), g.y() - 1, g.z());
                });
                t.check(g.overAir(), "the grave should have been placed in the air");
                t.check(
                    t.world()
                        .getBlock(g.x(), g.y() - 1, g.z()) == Blocks.dirt,
                    "OpenBlocks should put the grave on a block of dirt");
            })
            .waitTicks(205)
            .then(() -> {
                AmuletResurrection.request(dead);
                alive[0] = revived(t, dead);
                t.check(alive[0] != null, "the player should be revived");
                t.adopt(alive[0]);
                checkRestored(t, alive[0], grave[0]);
                t.check(
                    t.world()
                        .getBlock(grave[0].x(), grave[0].y() - 1, grave[0].z()) == ModBlocks.SPECTRAL_BLOCK,
                    "the dirt under the grave should have become a spectral block");
            })
            .waitTicks(20)
            .then(() -> t.checkNear(grave[0].y(), alive[0].boundingBox.minY, "height after standing for a second"))
            .succeed();
    }

    /** An Immortal wearer with a charged Resurrection wand, a hat and some dirt, on the server's player list. */
    private static TestPlayer immortal(TestContext t) {
        return t.player("Immortal", 0, 0)
            .list()
            .carry(1, wand(ModItems.MASTER_WAND, SpellIds.RESURRECTION))
            .carry(5, new ItemStack(Blocks.dirt))
            .wear(3, new ItemStack(ModItems.WIZARD_HAT))
            .equip(ModItems.AMULET_RESURRECTION);
    }

    private static Resurrection.Grave graveOf(TestContext t, EntityPlayerMP dead) {
        Resurrection.Death death = Resurrection.deathOf(dead);
        Resurrection.Grave grave = death == null ? null : death.grave();
        return grave != null && t.world()
            .getTileEntity(grave.x(), grave.y(), grave.z()) instanceof TileEntityGrave ? grave : null;
    }

    private static void checkRestored(TestContext t, EntityPlayerMP alive, Resurrection.Grave grave) {
        t.check(
            Math.abs(alive.posX - (grave.x() + .5)) < .5 && Math.abs(alive.posZ - (grave.z() + .5)) < .5
                && Math.abs(alive.boundingBox.minY - grave.y()) < .5,
            "the player should stand where the grave stood");
        t.check(
            !(t.world()
                .getTileEntity(grave.x(), grave.y(), grave.z()) instanceof TileEntityGrave),
            "the emptied grave should be gone");
        ItemStack dirt = alive.inventory.mainInventory[5];
        t.check(
            dirt != null && dirt.getItem() == Item.getItemFromBlock(Blocks.dirt),
            "the dirt should be back in its slot");
        ItemStack hat = alive.inventory.armorInventory[3];
        t.check(hat != null && hat.getItem() == ModItems.WIZARD_HAT, "the hat should be worn again");
        t.check(ArtefactAccess.isActive(alive, ModItems.AMULET_RESURRECTION), "the amulet should be worn again");
        t.check(carried(alive, ModItems.MASTER_WAND).size() == 1, "exactly one wand should come back");
    }
}
