package industries.angelic.uraltezauber.client.particle;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import industries.angelic.uraltezauber.common.item.ItemSpectralArmour;

/** The Light Sword's sparkles, left where a moving wearer's Light Armour just was. */
@SideOnly(Side.CLIENT)
public final class LightArmourTrailEffects {

    private static final LightArmourTrailEffects INSTANCE = new LightArmourTrailEffects();
    /** How far a piece must have moved since last time to leave a sparkle, as the sword's blade must. */
    private static final double MINIMUM_STEP = 0.035, MAXIMUM_STEP = 1.5;
    private static final double RANGE = 32;
    /** Where each piece sits on its wearer, from the boots up: half its width across, and its height above the feet. */
    private static final double[][] PIECES = { { 0.12, 0.12 }, { 0.12, 0.6 }, { 0.25, 1.1 }, { 0.2, 1.65 } };
    private static final int HELMET = 3;
    private static final Map<EntityPlayer, double[][]> LAST = new WeakHashMap<>();

    public static void init() {
        FMLCommonHandler.instance()
            .bus()
            .register(INSTANCE);
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END || minecraft.theWorld == null
            || minecraft.thePlayer == null
            || minecraft.isGamePaused()) return;
        for (Object entity : minecraft.theWorld.playerEntities) {
            EntityPlayer player = (EntityPlayer) entity;
            if (player.getDistanceSqToEntity(minecraft.thePlayer) <= RANGE * RANGE) trail(minecraft, player);
        }
    }

    private static void trail(Minecraft minecraft, EntityPlayer player) {
        // Every other tick, as the sword leaves its sparkles
        if (player.ticksExisted % 2 != 0) return;
        double[][] now = new double[PIECES.length][];
        boolean worn = false;
        for (int slot = 0; slot < PIECES.length; slot++) {
            ItemStack stack = player.getEquipmentInSlot(slot + 1);
            if (stack == null || !(stack.getItem() instanceof ItemSpectralArmour)) continue;
            now[slot] = new double[] { player.posX, player.boundingBox.minY + PIECES[slot][1], player.posZ };
            worn = true;
        }
        double[][] last = worn ? LAST.put(player, now) : LAST.remove(player);
        if (last == null) return;
        World world = player.worldObj;
        // One sparkle at a time, from a piece that moved, as the sword leaves one from a point of its blade
        int first = world.rand.nextInt(PIECES.length);
        for (int offset = 0; offset < PIECES.length; offset++) {
            int slot = (first + offset) % PIECES.length;
            if (now[slot] == null || last[slot] == null) continue;
            // Not before the eyes of the one wearing the helmet
            if (slot == HELMET && player == minecraft.thePlayer && minecraft.gameSettings.thirdPersonView == 0)
                continue;
            double dx = now[slot][0] - last[slot][0], dy = now[slot][1] - last[slot][1],
                dz = now[slot][2] - last[slot][2], distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (distance < MINIMUM_STEP || distance > MAXIMUM_STEP) continue;
            double progress = 0.25 + world.rand.nextDouble() * 0.5;
            double yaw = Math.toRadians(player.renderYawOffset),
                across = (world.rand.nextDouble() * 2 - 1) * PIECES[slot][0];
            SpectralSwordTrailEffects.spawn(
                world,
                Vec3.createVectorHelper(
                    last[slot][0] + dx * progress + Math.cos(yaw) * across,
                    last[slot][1] + dy * progress + (world.rand.nextDouble() - 0.5) * 0.3,
                    last[slot][2] + dz * progress + Math.sin(yaw) * across));
            return;
        }
    }

    private LightArmourTrailEffects() {}
}
