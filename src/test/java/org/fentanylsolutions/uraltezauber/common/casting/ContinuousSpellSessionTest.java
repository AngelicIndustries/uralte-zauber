package org.fentanylsolutions.uraltezauber.common.casting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.spell.casting.SpellCastSource;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifierKey;
import org.fentanylsolutions.uraltezauber.api.spell.modifier.SpellModifiers;
import org.fentanylsolutions.uraltezauber.common.spell.SpellIds;
import org.junit.Test;

public class ContinuousSpellSessionTest {

    private static final SpellModifierKey POTENCY = new SpellModifierKey(
        new ResourceLocation("uraltezauber", "potency"));

    @Test
    public void roundTripsAllPersistentState() {
        UUID sessionId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        SpellModifiers modifiers = SpellModifiers.builder()
            .multiply(POTENCY, 2.5)
            .build();
        ContinuousSpellSession original = new ContinuousSpellSession(
            sessionId,
            ownerId,
            SpellIds.FLAME_RAY,
            SpellCastSource.COMMAND,
            1.25,
            64.5,
            -8.75,
            0,
            0,
            -4,
            ForgeDirection.NORTH,
            200,
            37,
            modifiers);

        ContinuousSpellSession restored = ContinuousSpellSession.fromNBT(original.toNBT());

        assertEquals(sessionId, restored.getId());
        assertEquals(ownerId, restored.getOwnerId());
        assertEquals(SpellIds.FLAME_RAY, restored.getSpellId());
        assertEquals(SpellCastSource.COMMAND, restored.getSource());
        assertEquals(1.25, restored.getX(), 0);
        assertEquals(64.5, restored.getY(), 0);
        assertEquals(-8.75, restored.getZ(), 0);
        assertEquals(-1, restored.getDirectionZ(), 0);
        assertEquals(ForgeDirection.NORTH, restored.getCardinalDirection());
        assertEquals(200, restored.getDurationTicks());
        assertEquals(37, restored.getCastingTick());
        assertEquals(163, restored.getRemainingTicks());
        assertEquals(
            2.5,
            restored.getModifiers()
                .get(POTENCY),
            0);
    }

    @Test
    public void preservesArbitraryNormalizedDirection() {
        ContinuousSpellSession original = new ContinuousSpellSession(
            UUID.randomUUID(),
            UUID.randomUUID(),
            SpellIds.FLAME_RAY,
            SpellCastSource.OTHER,
            0,
            0,
            0,
            3,
            4,
            0,
            null,
            2,
            0,
            SpellModifiers.empty());

        ContinuousSpellSession restored = ContinuousSpellSession.fromNBT(original.toNBT());

        assertEquals(0.6, restored.getDirectionX(), 0.000001);
        assertEquals(0.8, restored.getDirectionY(), 0.000001);
        assertNull(restored.getCardinalDirection());
    }

    @Test
    public void rejectsCompletedAndEntityBoundRecords() {
        assertThrows(
            IllegalArgumentException.class,
            () -> session(SpellCastSource.COMMAND, 20, 20, SpellModifiers.empty()));
        assertThrows(
            IllegalArgumentException.class,
            () -> session(SpellCastSource.WAND, 20, 0, SpellModifiers.empty()));
        assertThrows(IllegalArgumentException.class, () -> session(SpellCastSource.NPC, 20, 0, SpellModifiers.empty()));
    }

    @Test
    public void rejectsMalformedPersistentModifierValues() {
        ContinuousSpellSession valid = session(SpellCastSource.COMMAND, 20, 0, SpellModifiers.empty());
        NBTTagCompound tag = valid.toNBT();
        NBTTagCompound modifier = new NBTTagCompound();
        modifier.setString("id", "uraltezauber:potency");
        modifier.setDouble("value", Double.NaN);
        net.minecraft.nbt.NBTTagList modifiers = new net.minecraft.nbt.NBTTagList();
        modifiers.appendTag(modifier);
        tag.setTag("modifiers", modifiers);

        assertThrows(IllegalArgumentException.class, () -> ContinuousSpellSession.fromNBT(tag));
    }

    @Test
    public void roundTripsDispenserAnchorAndExtendsByExactScrollDuration() {
        ContinuousSpellSession original = session(SpellCastSource.DISPENSER, 120, 119, SpellModifiers.empty());
        NBTTagCompound tag = original.toNBT();
        NBTTagCompound dispenser = new NBTTagCompound();
        dispenser.setInteger("x", 15);
        dispenser.setInteger("y", 70);
        dispenser.setInteger("z", -32);
        tag.setTag("dispenser", dispenser);

        ContinuousSpellSession restored = ContinuousSpellSession.fromNBT(tag);
        restored.advance();

        assertEquals(15, restored.getDispenserX());
        assertEquals(70, restored.getDispenserY());
        assertEquals(-32, restored.getDispenserZ());
        assertEquals(0, restored.getRemainingTicks());
        assertTrue(restored.canExtend(120));
        assertTrue(restored.extend(120));
        assertEquals(240, restored.getDurationTicks());
        assertEquals(120, restored.getRemainingTicks());
    }

    @Test
    public void rejectsDispenserAnchorOnAnotherSource() {
        NBTTagCompound tag = session(SpellCastSource.COMMAND, 120, 0, SpellModifiers.empty()).toNBT();
        NBTTagCompound dispenser = new NBTTagCompound();
        dispenser.setInteger("x", 0);
        dispenser.setInteger("y", 64);
        dispenser.setInteger("z", 0);
        tag.setTag("dispenser", dispenser);

        assertThrows(IllegalArgumentException.class, () -> ContinuousSpellSession.fromNBT(tag));
    }

    private static ContinuousSpellSession session(SpellCastSource source, int duration, int tick,
        SpellModifiers modifiers) {
        return new ContinuousSpellSession(
            UUID.randomUUID(),
            UUID.randomUUID(),
            SpellIds.FLAME_RAY,
            source,
            0,
            64,
            0,
            0,
            0,
            1,
            ForgeDirection.SOUTH,
            duration,
            tick,
            modifiers);
    }
}
