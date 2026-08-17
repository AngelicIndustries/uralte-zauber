package org.fentanylsolutions.uraltezauber.common.entity;

import java.util.Objects;
import java.util.UUID;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.init.Blocks;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.fentanylsolutions.uraltezauber.api.ownership.ISpellOwned;
import org.fentanylsolutions.uraltezauber.api.ownership.OwnerIdentity;
import org.fentanylsolutions.uraltezauber.common.protection.SpellBlockPlacement;

/**
 * Vanilla lightning carrying the spell owner and resolved damage on the
 * server. Clients receive the ordinary global-lightning packet and therefore
 * retain the exact vanilla bolt renderer and thunder behavior.
 */
public final class EntitySpellLightningBolt extends EntityLightningBolt implements ISpellOwned {

    private static final String FIRE_TICK_RULE = "doFireTick";

    private final UUID ownerId;
    private Entity ownerEntity;
    private final float damage;

    private EntitySpellLightningBolt(World world, OwnerIdentity owner, double x, double y, double z, float damage) {
        super(world, x, y, z);
        ownerId = owner.getId();
        ownerEntity = owner.getEntity();
        this.damage = damage;
    }

    /**
     * Constructs the bolt without letting vanilla bypass spell block policy,
     * then reproduces its initial fire attempts through the protected placement
     * path.
     */
    public static EntitySpellLightningBolt create(World world, OwnerIdentity owner, double x, double y, double z,
        float damage) {
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(owner, "owner");
        if (!Float.isFinite(damage) || damage < 0) {
            throw new IllegalArgumentException("Lightning spell damage must be a non-negative finite number");
        }

        GameRules rules = world.getGameRules();
        String originalFireTick = rules.getGameRuleStringValue(FIRE_TICK_RULE);
        boolean fireTickEnabled = rules.getGameRuleBooleanValue(FIRE_TICK_RULE);
        if (fireTickEnabled) {
            rules.setOrCreateGameRule(FIRE_TICK_RULE, "false");
        }
        EntitySpellLightningBolt lightning;
        try {
            lightning = new EntitySpellLightningBolt(world, owner, x, y, z, damage);
        } finally {
            if (fireTickEnabled) {
                rules.setOrCreateGameRule(FIRE_TICK_RULE, originalFireTick);
            }
        }
        lightning.placeInitialFires(fireTickEnabled);
        return lightning;
    }

    @Override
    public UUID getSpellOwnerId() {
        return ownerId;
    }

    @Override
    public Entity getSpellOwnerEntity() {
        if (ownerEntity != null && !ownerEntity.isDead && ownerId.equals(ownerEntity.getUniqueID())) {
            return ownerEntity;
        }
        Entity player = worldObj.func_152378_a(ownerId);
        if (player != null) {
            ownerEntity = player;
            return player;
        }
        for (Object loaded : worldObj.loadedEntityList) {
            if (loaded instanceof Entity entity && ownerId.equals(entity.getUniqueID())) {
                ownerEntity = entity;
                return entity;
            }
        }
        return null;
    }

    public OwnerIdentity getOwnerIdentity() {
        return OwnerIdentity.of(ownerId, getSpellOwnerEntity());
    }

    public float getSpellDamage() {
        return damage;
    }

    @Override
    public void onUpdate() {
        if (!couldPlaceRecurringFire()) {
            super.onUpdate();
            return;
        }

        GameRules rules = worldObj.getGameRules();
        String originalFireTick = rules.getGameRuleStringValue(FIRE_TICK_RULE);
        long previousVertex = boltVertex;
        rules.setOrCreateGameRule(FIRE_TICK_RULE, "false");
        try {
            super.onUpdate();
        } finally {
            rules.setOrCreateGameRule(FIRE_TICK_RULE, originalFireTick);
        }
        if (boltVertex != previousVertex) {
            tryPlaceFire(MathHelper.floor_double(posX), MathHelper.floor_double(posY), MathHelper.floor_double(posZ));
        }
    }

    private void placeInitialFires(boolean fireTickEnabled) {
        if (worldObj.isRemote || !fireTickEnabled
            || worldObj.difficultySetting != EnumDifficulty.NORMAL && worldObj.difficultySetting != EnumDifficulty.HARD
            || !worldObj.doChunksNearChunkExist(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                10)) {
            return;
        }

        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        tryPlaceFire(x, y, z);
        for (int attempt = 0; attempt < 4; attempt++) {
            tryPlaceFire(x + rand.nextInt(3) - 1, y + rand.nextInt(3) - 1, z + rand.nextInt(3) - 1);
        }
    }

    private void tryPlaceFire(int x, int y, int z) {
        if (worldObj.getBlock(x, y, z)
            .getMaterial() != Material.air || !Blocks.fire.canPlaceBlockAt(worldObj, x, y, z)) {
            return;
        }
        Entity owner = getSpellOwnerEntity();
        EntityLivingBase caster = owner instanceof EntityLivingBase ? (EntityLivingBase) owner : null;
        SpellBlockPlacement
            .place(caster, getOwnerIdentity(), worldObj, x, y, z, ForgeDirection.UP.ordinal(), Blocks.fire, 0);
    }

    private boolean couldPlaceRecurringFire() {
        int x = MathHelper.floor_double(posX);
        int y = MathHelper.floor_double(posY);
        int z = MathHelper.floor_double(posZ);
        return !worldObj.isRemote && worldObj.getGameRules()
            .getGameRuleBooleanValue(FIRE_TICK_RULE)
            && worldObj.doChunksNearChunkExist(x, y, z, 10)
            && worldObj.getBlock(x, y, z)
                .getMaterial() == Material.air
            && Blocks.fire.canPlaceBlockAt(worldObj, x, y, z);
    }
}
