package org.fentanylsolutions.uraltezauber.common.spell.behavior;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockOre;
import net.minecraft.block.BlockRedstoneOre;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.oredict.OreDictionary;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellBehavior;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastContext;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastOrigin;
import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.BuiltInSpellModifiers;
import org.fentanylsolutions.uraltezauber.common.network.UralteZauberNetwork;
import org.fentanylsolutions.uraltezauber.common.spell.BuiltInSpellProperties;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.fentanylsolutions.uraltezauber.config.GameplayConfig;

/** Bounded loaded-chunk scan. OreDictionary support extends the original ore whitelist to modded ores. */
public final class DivinationBehavior implements SpellBehavior {

    @Override
    public boolean supportsCast(SpellCastOrigin origin, SpellCastSource source) {
        return origin.getCaster() instanceof EntityPlayer && source != SpellCastSource.NPC;
    }

    @Override
    public boolean cast(SpellCastContext context) {
        if (!(context.getCaster() instanceof EntityPlayer player)) return false;
        double range = context.getProfile()
            .scale(BuiltInSpellProperties.RANGE, BuiltInSpellModifiers.RANGE);
        if (!Double.isFinite(range) || range <= 0 || range > 32) return false;
        double potency = context.getProfile()
            .getModifiers()
            .get(BuiltInSpellModifiers.POTENCY);
        int extent = (int) Math.ceil(range), cx = MathHelper.floor_double(player.posX),
            cy = MathHelper.floor_double(player.boundingBox.minY), cz = MathHelper.floor_double(player.posZ);
        double best = Double.NEGATIVE_INFINITY, tx = 0, ty = 0, tz = 0;
        var world = context.getWorld();
        Map<Integer, Boolean> oreCache = new HashMap<>();
        for (int dx = -extent; dx <= extent; dx++)
            for (int dy = -extent; dy <= extent; dy++) for (int dz = -extent; dz <= extent; dz++) {
                if (dx * dx + dy * dy + dz * dz > range * range) continue;
                int x = cx + dx, y = cy + dy, z = cz + dz;
                if (!world.blockExists(x, y, z)) continue;
                Block block = world.getBlock(x, y, z);
                int metadata = world.getBlockMetadata(x, y, z);
                int stateKey = Block.getIdFromBlock(block) * 16 + metadata;
                if (!oreCache.computeIfAbsent(stateKey, ignored -> isOre(block, metadata))) continue;
                float xp = block.getExpDrop(world, metadata, 0);
                if (xp == 0 && Item.getItemFromBlock(block) != null) {
                    var result = FurnaceRecipes.smelting()
                        .getSmeltingResult(new ItemStack(block, 1, metadata));
                    if (result != null) xp = 4 * FurnaceRecipes.smelting()
                        .func_151398_b(result);
                }
                double distance = Math.sqrt(player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5));
                double weight = 1 - distance / range + 0.2 * (potency - 1) * xp;
                if (weight > best) {
                    best = weight;
                    tx = x + 0.5;
                    ty = y + 0.5;
                    tz = z + 0.5;
                }
            }
        int strength = strength(best);
        ForgeDirection direction = dominant(
            tx - player.posX,
            ty - player.boundingBox.minY - player.getEyeHeight(),
            tz - player.posZ);
        String[] names = { "nothing", "weak", "moderate", "strong", "very_strong" };
        player.addChatMessage(
            new ChatComponentTranslation(
                "spell.uraltezauber.divination." + names[strength],
                new ChatComponentTranslation(
                    "spell.uraltezauber.divination." + relative(direction, player.rotationYaw))));
        if (strength >= 2) UralteZauberNetwork.sendSpellAreaEffect(
            SpellIds.DIVINATION,
            world,
            player.posX + direction.offsetX * 2,
            player.boundingBox.minY + 1.5 + direction.offsetY * 2,
            player.posZ + direction.offsetZ * 2,
            strength == 2 ? 0.3 : strength == 3 ? 0.8 : 1.2);
        if (strength == 4) {
            player.addVelocity(direction.offsetX * 0.2, direction.offsetY * 0.2, direction.offsetZ * 0.2);
            EvadeBehavior.syncVelocity(player);
        }
        return true;
    }

    static boolean isOre(Block block, int metadata) {
        if (block instanceof BlockOre || block instanceof BlockRedstoneOre) return true;
        String name = String.valueOf(Block.blockRegistry.getNameForObject(block));
        if (Arrays.asList(GameplayConfig.divinationOreWhitelist)
            .contains(name)
            || Arrays.asList(GameplayConfig.divinationOreWhitelist)
                .contains(name + ":" + metadata))
            return true;
        if (Item.getItemFromBlock(block) == null) return false;
        for (int id : OreDictionary.getOreIDs(new ItemStack(block, 1, metadata))) if (OreDictionary.getOreName(id)
            .startsWith("ore")) return true;
        return false;
    }

    static int strength(double weight) {
        return weight > 0.75 ? 4 : weight > 0.5 ? 3 : weight > 0.25 ? 2 : weight > 0 ? 1 : 0;
    }

    static ForgeDirection dominant(double x, double y, double z) {
        if (Math.abs(y) >= Math.max(Math.abs(x), Math.abs(z))) return y > 0 ? ForgeDirection.UP : ForgeDirection.DOWN;
        return Math.abs(x) > Math.abs(z) ? (x > 0 ? ForgeDirection.EAST : ForgeDirection.WEST)
            : (z > 0 ? ForgeDirection.SOUTH : ForgeDirection.NORTH);
    }

    static String relative(ForgeDirection direction, float yaw) {
        if (direction == ForgeDirection.UP) return "above";
        if (direction == ForgeDirection.DOWN) return "below";
        double angle = Math.toRadians(yaw),
            forward = -Math.sin(angle) * direction.offsetX + Math.cos(angle) * direction.offsetZ;
        if (Math.abs(forward) > 0.707) return forward > 0 ? "ahead" : "behind";
        return Math.cos(angle) * direction.offsetX + Math.sin(angle) * direction.offsetZ > 0 ? "left" : "right";
    }
}
