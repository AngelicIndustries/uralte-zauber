package industries.angelic.uraltezauber.client.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class EntityHealBuffFX extends Entity {

    public static final int LIFETIME = 15;
    public static final float DEFAULT_RADIUS = 0.6F;
    public static final float DEFAULT_HALF_HEIGHT = 0.42F;
    private static final int FULL_BRIGHTNESS = 0xF000F0;
    private static final double DEFAULT_RISE_SPEED = 0.162;
    private static final float MAX_RADIUS = 4;
    private static final float MAX_HALF_HEIGHT = 1.25F;

    private final EntityLivingBase target;
    private final boolean mirrored;
    private final int customColor;
    private final float radius;
    private final float halfHeight;
    private final double riseSpeed;

    public EntityHealBuffFX(World world, EntityLivingBase target) {
        this(world, target, -1);
    }

    public EntityHealBuffFX(World world, EntityLivingBase target, int customColor) {
        this(world, target, customColor, 1);
    }

    public EntityHealBuffFX(World world, EntityLivingBase target, int customColor, float spread) {
        super(world);
        this.target = target;
        this.customColor = customColor;
        mirrored = rand.nextBoolean();
        double targetWidth = Math.max(target.boundingBox.maxX - target.boundingBox.minX, target.width);
        double targetHeight = Math.max(target.boundingBox.maxY - target.boundingBox.minY, target.height);
        radius = (float) Math.min(MAX_RADIUS, spread * Math.max(DEFAULT_RADIUS, targetWidth * 0.65));
        halfHeight = (float) Math.max(DEFAULT_HALF_HEIGHT, Math.min(MAX_HALF_HEIGHT, targetHeight * 0.22));
        riseSpeed = Math.max(DEFAULT_RISE_SPEED, (targetHeight + halfHeight) / LIFETIME);
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(target.posX, target.boundingBox.minY, target.posZ);
    }

    public EntityHealBuffFX(World world, double x, double y, double z, int customColor) {
        super(world);
        target = null;
        this.customColor = customColor;
        mirrored = rand.nextBoolean();
        radius = DEFAULT_RADIUS;
        halfHeight = DEFAULT_HALF_HEIGHT;
        riseSpeed = DEFAULT_RISE_SPEED;
        ignoreFrustumCheck = true;
        setSize(0, 0);
        setPosition(x, y, z);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (ticksExisted >= LIFETIME) {
            setDead();
            return;
        }
        if (target != null && target.isEntityAlive()) {
            setPosition(target.posX, target.boundingBox.minY + ticksExisted * riseSpeed, target.posZ);
        } else {
            setPosition(posX, posY + riseSpeed, posZ);
        }
    }

    public boolean isMirrored() {
        return mirrored;
    }

    public int getCustomColor() {
        return customColor;
    }

    public float getRadius() {
        return radius;
    }

    public float getHalfHeight() {
        return halfHeight;
    }

    @Override
    public boolean isInRangeToRenderDist(double distance) {
        return true;
    }

    @Override
    public int getBrightnessForRender(float partialTicks) {
        return FULL_BRIGHTNESS;
    }

    @Override
    protected void entityInit() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound compound) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound compound) {}
}
