package industries.angelic.uraltezauber.common.entity;

import java.util.Random;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.IRangedAttackMob;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIArrowAttack;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIOpenDoor;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;

import industries.angelic.uraltezauber.api.spell.SpellDefinition;
import industries.angelic.uraltezauber.api.spell.SpellElement;
import industries.angelic.uraltezauber.api.spell.SpellTier;
import industries.angelic.uraltezauber.api.spell.modifier.SpellModifiers;
import industries.angelic.uraltezauber.api.wand.WandData;
import industries.angelic.uraltezauber.api.wand.WandItem;
import industries.angelic.uraltezauber.common.casting.SpellCasting;
import industries.angelic.uraltezauber.common.item.ModItems;
import industries.angelic.uraltezauber.common.magic.MagicElement;
import industries.angelic.uraltezauber.common.spell.SpellDataManager;
import industries.angelic.uraltezauber.common.spell.SpellIds;

/** A resident human mage. Equipment and the name use vanilla living-entity tracking. */
public class EntityWizard extends EntityCreature implements IRangedAttackMob, IMerchant {

    private static final int SKIN = 20;
    private static final String[] SKINS = { "0", "1", "2", "3", "4", "5", "7", "8", "female_0", "female_1",
        "female_2" };
    private static final String[] NAMES = { "Aldwin", "Bertram", "Caspar", "Eberhard", "Falk", "Gregor", "Hagen", "Ivo",
        "Konrad", "Levin", "Matthias", "Oswin", "Raban", "Severin", "Wolfram" };
    private static final String[] WOMEN = { "Ada", "Alma", "Bruna", "Clara", "Edith", "Frieda", "Hilda", "Ida", "Maren",
        "Ottilie" };
    private static final SpellElement[] SCHOOLS = { SpellElement.FIRE, SpellElement.LIGHTNING, SpellElement.ICE,
        SpellElement.EARTH, SpellElement.SORCERY, SpellElement.MAGIC, SpellElement.HEALING };
    private static final int CAPACITY = 60;
    private SpellElement school = SpellElement.MAGIC;
    private int reserve = CAPACITY, cooldown, healDelay;
    private EntityPlayer customer;
    private MerchantRecipeList offers;

    public EntityWizard(World world) {
        super(world);
        setSize(.6F, 1.8F);
        getNavigator().setBreakDoors(true);
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(1, new EntityAIOpenDoor(this, true));
        tasks.addTask(2, new EntityAIArrowAttack(this, 1, 28, 13));
        tasks.addTask(3, new EntityAIMoveTowardsRestriction(this, .9));
        tasks.addTask(4, new StudyWander());
        tasks.addTask(4, new EntityAIWander(this, .8) {

            @Override
            public boolean shouldExecute() {
                return !hasHome() && customer == null && super.shouldExecute();
            }
        });
        tasks.addTask(5, new EntityAIWatchClosest(this, EntityPlayer.class, 7));
        tasks.addTask(6, new EntityAILookIdle(this));
        targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        if (this instanceof IMob) {
            targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 5, true));
        } else {
            targetTasks.addTask(
                2,
                new EntityAINearestAttackableTarget(this, EntityLiving.class, 10, true, false, IMob.mobSelector));
        }
    }

    /** A short level walk between the shelves. Vanilla wandering would hop onto the open book. */
    private final class StudyWander extends EntityAIBase {

        private int x, z;

        StudyWander() {
            setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            if (!hasHome() || customer != null || getAttackTarget() != null || rand.nextInt(50) != 0) return false;
            ChunkCoordinates home = getHomePosition();
            int y = home.posY;
            int direction = rand.nextInt(4);
            x = MathHelper.floor_double(posX) + (direction == 0 ? 1 : direction == 1 ? -1 : 0);
            z = MathHelper.floor_double(posZ) + (direction == 2 ? 1 : direction == 3 ? -1 : 0);
            if (Math.abs(posY - y) > .1 || Math.abs(x - home.posX) > 2 || Math.abs(z - home.posZ) > 2) return false;
            return worldObj.getBlock(x, y - 1, z) == Blocks.planks && worldObj.isAirBlock(x, y, z)
                && worldObj.isAirBlock(x, y + 1, z);
        }

        @Override
        public void startExecuting() {
            getNavigator().tryMoveToXYZ(x + .5, posY, z + .5, .65);
        }

        @Override
        public boolean continueExecuting() {
            return customer == null && !getNavigator().noPath();
        }
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(SKIN, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(30);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.28);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(16);
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        equip(rand);
        return super.onSpawnWithEgg(data);
    }

    @Override
    public ItemStack getPickedResult(MovingObjectPosition target) {
        return new ItemStack(
            this instanceof IMob ? ModItems.EVIL_WIZARD_SPAWN_EGG : ModItems.WIZARD_SPAWN_EGG,
            1,
            school.ordinal() + 1);
    }

    public void equipForSpell(SpellDefinition spell) {
        equip(rand, spell);
        super.onSpawnWithEgg(null);
    }

    /** As a spawn egg of that school makes it. */
    public void equipForSchool(SpellElement school) {
        equip(rand, school, null);
        super.onSpawnWithEgg(null);
    }

    public void equip(Random random) {
        equip(random, null);
    }

    private void equip(Random random, SpellDefinition spell) {
        equip(
            random,
            spell == null ? SCHOOLS[random.nextInt(SCHOOLS.length)] : spell.getElement(),
            spell == null ? null : spell.getTier());
    }

    private void equip(Random random, SpellElement school, SpellTier spellTier) {
        int skin = random.nextInt(this instanceof IMob ? 6 : SKINS.length);
        dataWatcher.updateObject(SKIN, (byte) skin);
        String[] names = SKINS[skin].startsWith("female") ? WOMEN : NAMES;
        setCustomNameTag(names[random.nextInt(names.length)]);
        this.school = school;
        for (int slot = 0; slot < 4; slot++) {
            setCurrentItemOrArmor(4 - slot, new ItemStack(ModItems.getWizardArmour(slot, school)));
        }
        SpellTier tier = spellTier != null ? spellTier
            : school == SpellElement.SORCERY ? SpellTier.ADVANCED : SpellTier.APPRENTICE;
        ItemStack wand = new ItemStack(ModItems.getWand(tier, school));
        WandItem item = (WandItem) wand.getItem();
        ResourceLocation[] spells = { signature(), SpellIds.MAGIC_MISSILE, SpellIds.HEAL };
        for (int i = 0; i < Math.min(spells.length, item.getSpellSlotCount(wand)); i++)
            WandData.setSpell(wand, item.getManaCapacity(wand), item.getSpellSlotCount(wand), i, spells[i]);
        setCurrentItemOrArmor(0, wand);
        for (int i = 0; i < 5; i++) setEquipmentDropChance(i, 0);
    }

    public String skin() {
        int index = dataWatcher.getWatchableObjectByte(SKIN) & 255;
        return this instanceof IMob ? "evil_wizard/evil_wizard_" + index % 6
            : "wizard/wizard_" + SKINS[index % SKINS.length];
    }

    public MagicElement affinity() {
        return MagicElement.of(school);
    }

    private ResourceLocation signature() {
        return switch (school) {
            case ICE -> SpellIds.ICE_SHARD;
            case NECROMANCY -> SpellIds.DARKNESS_ORB;
            case EARTH -> SpellIds.DART;
            case LIGHTNING -> SpellIds.THUNDERBOLT;
            case FIRE -> SpellIds.FIREBOLT;
            case SORCERY -> SpellIds.FORCE_ORB;
            default -> SpellIds.FORCE_ARROW;
        };
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    public int reserve() {
        return reserve;
    }

    public double reserveFraction() {
        return (double) reserve / CAPACITY;
    }

    private boolean cast(ResourceLocation id) {
        SpellDefinition spell = SpellDataManager.current()
            .get(id);
        if (spell == null || cooldown > 0
            || reserve < spell.getManaCost()
            || getHeldItem() == null
            || !(getHeldItem().getItem() instanceof WandItem)) return false;
        if (!SpellCasting.castNpc(this, id, SpellModifiers.empty())
            .isSuccess()) return false;
        reserve -= spell.getManaCost();
        cooldown = Math.max(10, spell.getCooldownTicks());
        swingItem();
        return true;
    }

    @Override
    public void attackEntityWithRangedAttack(EntityLivingBase target, float power) {
        if (worldObj.isRemote || !target.isEntityAlive() || !canEntityBeSeen(target)) return;
        faceEntity(target, 360, 90);
        rotationYawHead = renderYawOffset = rotationYaw;
        if (rand.nextInt(4) == 0 || !cast(signature())) cast(SpellIds.MAGIC_MISSILE);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (worldObj.isRemote || !isEntityAlive()) return;
        if (cooldown > 0) cooldown--;
        if (healDelay > 0) healDelay--;
        if (ticksExisted % 20 == 0) {
            reserve = Math.min(CAPACITY, reserve + 1);
            if (healDelay == 0 && getHealth() <= getMaxHealth() - 4 && cast(SpellIds.HEAL)) healDelay = 160;
        }
        if (customer != null) {
            if (!customer.isEntityAlive() || customer.worldObj != worldObj
                || getDistanceSqToEntity(customer) > 36
                || getAttackTarget() != null) {
                customer.closeScreen();
                customer = null;
            } else {
                getNavigator().clearPathEntity();
                getLookHelper().setLookPositionWithEntity(customer, 30, 30);
            }
        }
    }

    public void bookTaken(EntityPlayer player) {
        if (player.capabilities.disableDamage || !isEntityAlive()) return;
        setRevengeTarget(player);
        setAttackTarget(player);
    }

    @Override
    public boolean interact(EntityPlayer player) {
        if (this instanceof IMob || !isEntityAlive() || getAttackTarget() != null || customer != null) return false;
        if (!worldObj.isRemote) {
            setCustomer(player);
            player.displayGUIMerchant(this, getCustomNameTag());
        }
        return true;
    }

    @Override
    public void setCustomer(EntityPlayer player) {
        customer = player;
    }

    @Override
    public EntityPlayer getCustomer() {
        return isEntityAlive() ? customer : null;
    }

    @Override
    public MerchantRecipeList getRecipes(EntityPlayer player) {
        if (offers == null) offers = WizardTrades.create(rand, affinity());
        return offers;
    }

    @Override
    public void setRecipes(MerchantRecipeList recipes) {
        offers = recipes;
    }

    @Override
    public void useRecipe(MerchantRecipe recipe) {
        recipe.incrementToolUses();
        playSound("mob.villager.yes", .8F, getSoundPitch());
    }

    @Override
    public void func_110297_a_(ItemStack output) {
        if (livingSoundTime > -getTalkInterval() + 20) {
            livingSoundTime = -getTalkInterval();
            playSound(output == null ? "mob.villager.no" : "mob.villager.yes", .8F, getSoundPitch());
        }
    }

    @Override
    protected String getLivingSound() {
        return customer == null ? "mob.villager.idle" : "mob.villager.haggle";
    }

    @Override
    protected String getHurtSound() {
        return "mob.villager.hit";
    }

    @Override
    protected String getDeathSound() {
        return "mob.villager.death";
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setByte("Skin", dataWatcher.getWatchableObjectByte(SKIN));
        tag.setString("School", school.getSerializedName());
        tag.setInteger("Reserve", reserve);
        tag.setInteger("CastDelay", cooldown);
        tag.setInteger("HealDelay", healDelay);
        if (offers != null) tag.setTag("Offers", offers.getRecipiesAsTags());
        if (hasHome()) {
            ChunkCoordinates home = getHomePosition();
            tag.setIntArray("Tower", new int[] { home.posX, home.posY, home.posZ });
        }
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataWatcher.updateObject(SKIN, tag.getByte("Skin"));
        if (tag.hasKey("School")) school = SpellElement.fromSerializedName(tag.getString("School"));
        if (tag.hasKey("Reserve")) reserve = Math.max(0, Math.min(CAPACITY, tag.getInteger("Reserve")));
        cooldown = tag.getInteger("CastDelay");
        healDelay = tag.getInteger("HealDelay");
        if (tag.hasKey("Offers")) offers = new MerchantRecipeList(tag.getCompoundTag("Offers"));
        int[] home = tag.getIntArray("Tower");
        if (home.length == 3) setHomeArea(home[0], home[1], home[2], 8);
    }
}
