package industries.angelic.uraltezauber.api.spell.casting;

import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import industries.angelic.uraltezauber.api.ownership.OwnerIdentity;

/**
 * Immutable, server-side origin and ownership information for a spell cast.
 *
 * <p>
 * Entity origins retain the living caster while positional origins represent
 * dispensers, command blocks, spell emitters, and other non-entity sources.
 * Every origin has an explicit owner so damage and block changes can be checked
 * against protection integrations without inventing a fake identity.
 * </p>
 */
public final class SpellCastOrigin {

    private final World world;
    private final EntityLivingBase caster;
    private final OwnerIdentity owner;
    private final double x;
    private final double y;
    private final double z;
    private final double directionX;
    private final double directionY;
    private final double directionZ;
    private final ForgeDirection cardinalDirection;

    private SpellCastOrigin(World world, EntityLivingBase caster, OwnerIdentity owner, double x, double y, double z,
        double directionX, double directionY, double directionZ, ForgeDirection cardinalDirection) {
        this(world, caster, owner, x, y, z, directionX, directionY, directionZ, cardinalDirection, false);
    }

    private SpellCastOrigin(World world, EntityLivingBase caster, OwnerIdentity owner, double x, double y, double z,
        double directionX, double directionY, double directionZ, ForgeDirection cardinalDirection, boolean eitherSide) {
        this.world = eitherSide ? Objects.requireNonNull(world, "world") : requireServerWorld(world);
        this.caster = caster;
        this.owner = Objects.requireNonNull(owner, "owner");
        this.x = requireFinite(x, "x");
        this.y = requireFinite(y, "y");
        this.z = requireFinite(z, "z");
        double length = Math.sqrt(
            requireFinite(directionX, "directionX") * directionX + requireFinite(directionY, "directionY") * directionY
                + requireFinite(directionZ, "directionZ") * directionZ);
        if (!Double.isFinite(length) || length <= 0) {
            throw new IllegalArgumentException("Spell cast direction must have a finite, non-zero length");
        }
        this.directionX = directionX / length;
        this.directionY = directionY / length;
        this.directionZ = directionZ / length;
        this.cardinalDirection = cardinalDirection;
        if (caster != null && caster.worldObj != world) {
            throw new IllegalArgumentException("Spell caster must belong to the origin world");
        }
    }

    /**
     * Creates an origin at an entity's eyes, aimed along its current look
     * vector.
     */
    public static SpellCastOrigin entity(EntityLivingBase caster, OwnerIdentity owner) {
        Objects.requireNonNull(caster, "caster");
        Vec3 direction = Objects.requireNonNull(caster.getLookVec(), "caster look vector");
        return new SpellCastOrigin(
            caster.worldObj,
            caster,
            owner,
            caster.posX,
            caster.posY + caster.getEyeHeight(),
            caster.posZ,
            direction.xCoord,
            direction.yCoord,
            direction.zCoord,
            null);
    }

    /**
     * An origin at a player's eyes for looking ahead at what a cast would do, on either side: the HUD and the marker
     * use it on the client. The client's own player stands at its eyes, the server's at its feet. The player stands
     * {@code partial} of the way through the tick, as the camera does on the client: 1 where it is now. Nothing may be
     * cast from it on a client world.
     */
    public static SpellCastOrigin lookAhead(EntityPlayer caster, OwnerIdentity owner, float partial) {
        Objects.requireNonNull(caster, "caster");
        Vec3 direction = Objects.requireNonNull(caster.getLook(partial), "caster look vector");
        double eye = caster.getEyeHeight() - (caster.worldObj.isRemote ? caster.getDefaultEyeHeight() : 0);
        return new SpellCastOrigin(
            caster.worldObj,
            caster,
            owner,
            caster.lastTickPosX + (caster.posX - caster.lastTickPosX) * partial,
            caster.lastTickPosY + (caster.posY - caster.lastTickPosY) * partial + eye,
            caster.lastTickPosZ + (caster.posZ - caster.lastTickPosZ) * partial,
            direction.xCoord,
            direction.yCoord,
            direction.zCoord,
            null,
            true);
    }

    /**
     * Creates a position-based origin aimed in a cardinal block direction.
     */
    public static SpellCastOrigin position(World world, double x, double y, double z, ForgeDirection direction,
        OwnerIdentity owner) {
        Objects.requireNonNull(direction, "direction");
        if (direction == ForgeDirection.UNKNOWN) {
            throw new IllegalArgumentException("Position-based cardinal direction cannot be UNKNOWN");
        }
        return new SpellCastOrigin(
            world,
            null,
            owner,
            x,
            y,
            z,
            direction.offsetX,
            direction.offsetY,
            direction.offsetZ,
            direction);
    }

    /**
     * Creates an origin at the mouth of a dispenser block, matching Wizardry's
     * 1.12 launch position. Horizontal mouths are lowered by one eighth of a
     * block to line up with the dispenser texture.
     */
    public static SpellCastOrigin dispenser(World world, int blockX, int blockY, int blockZ, ForgeDirection direction,
        OwnerIdentity owner) {
        Objects.requireNonNull(direction, "direction");
        double x = blockX + 0.5 + direction.offsetX * 0.7;
        double y = blockY + 0.5 + direction.offsetY * 0.7;
        double z = blockZ + 0.5 + direction.offsetZ * 0.7;
        if (direction.offsetY == 0) {
            y -= 0.125;
        }
        return position(world, x, y, z, direction, owner);
    }

    /**
     * Creates a position-based origin with an arbitrary aim vector.
     */
    public static SpellCastOrigin position(World world, double x, double y, double z, double directionX,
        double directionY, double directionZ, OwnerIdentity owner) {
        return new SpellCastOrigin(world, null, owner, x, y, z, directionX, directionY, directionZ, null);
    }

    public World getWorld() {
        return world;
    }

    public boolean hasCaster() {
        return caster != null;
    }

    /**
     * Returns the living caster, or {@code null} for a position-based origin.
     */
    public EntityLivingBase getCaster() {
        return caster;
    }

    public EntityLivingBase requireCaster() {
        if (caster == null) {
            throw new IllegalStateException("This spell cast has no entity caster");
        }
        return caster;
    }

    public OwnerIdentity getOwner() {
        return owner;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getDirectionX() {
        return directionX;
    }

    public double getDirectionY() {
        return directionY;
    }

    public double getDirectionZ() {
        return directionZ;
    }

    public Vec3 getDirection() {
        return Vec3.createVectorHelper(directionX, directionY, directionZ);
    }

    /**
     * Returns the cardinal direction supplied by a block source, or
     * {@code null} for entity and arbitrarily aimed origins.
     */
    public ForgeDirection getCardinalDirection() {
        return cardinalDirection;
    }

    private static World requireServerWorld(World world) {
        Objects.requireNonNull(world, "world");
        if (world.isRemote) {
            throw new IllegalArgumentException("Spell behaviors can only run in a server world");
        }
        return world;
    }

    private static double requireFinite(double value, String name) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(name + " must be finite");
        }
        return value;
    }
}
