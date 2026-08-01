package org.fentanylsolutions.uraltezauber.api.metamorphosis;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;

/**
 * One exact form in a Metamorphosis cycle.
 *
 * <p>
 * The initializer runs after the source entity's NBT has been transferred, so
 * it can restore discriminators such as the 1.7 skeleton subtype.
 * </p>
 */
public final class MetamorphosisForm {

    private static final Consumer<EntityLivingBase> NO_INITIALIZER = entity -> {};

    private final Predicate<EntityLivingBase> matcher;
    private final Function<World, ? extends EntityLivingBase> factory;
    private final Consumer<EntityLivingBase> initializer;

    private MetamorphosisForm(Predicate<EntityLivingBase> matcher, Function<World, ? extends EntityLivingBase> factory,
        Consumer<EntityLivingBase> initializer) {
        this.matcher = Objects.requireNonNull(matcher, "matcher");
        this.factory = Objects.requireNonNull(factory, "factory");
        this.initializer = Objects.requireNonNull(initializer, "initializer");
    }

    /** Creates a form which matches exactly the supplied entity class. */
    public static MetamorphosisForm forClass(Class<? extends EntityLivingBase> entityType) {
        Objects.requireNonNull(entityType, "entityType");
        Constructor<? extends EntityLivingBase> constructor;
        try {
            constructor = entityType.getConstructor(World.class);
        } catch (NoSuchMethodException exception) {
            throw new IllegalArgumentException(
                entityType.getName() + " must have a public World constructor",
                exception);
        }
        return create(entity -> entity.getClass() == entityType, world -> instantiate(constructor, world));
    }

    /** Creates a custom form with no post-NBT initializer. */
    public static MetamorphosisForm create(Predicate<EntityLivingBase> matcher,
        Function<World, ? extends EntityLivingBase> factory) {
        return create(matcher, factory, NO_INITIALIZER);
    }

    /** Creates a custom form for entity variants or add-on-defined forms. */
    public static MetamorphosisForm create(Predicate<EntityLivingBase> matcher,
        Function<World, ? extends EntityLivingBase> factory, Consumer<EntityLivingBase> initializer) {
        return new MetamorphosisForm(matcher, factory, initializer);
    }

    public boolean matches(EntityLivingBase entity) {
        return matcher.test(Objects.requireNonNull(entity, "entity"));
    }

    public EntityLivingBase createEntity(World world) {
        EntityLivingBase entity = factory.apply(Objects.requireNonNull(world, "world"));
        if (entity == null) {
            throw new IllegalStateException("Metamorphosis form factory returned null");
        }
        if (entity.worldObj != world) {
            throw new IllegalStateException("Metamorphosis form factory returned an entity for a different world");
        }
        return entity;
    }

    public void initialize(EntityLivingBase entity) {
        initializer.accept(Objects.requireNonNull(entity, "entity"));
    }

    private static EntityLivingBase instantiate(Constructor<? extends EntityLivingBase> constructor, World world) {
        try {
            return constructor.newInstance(world);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException(
                "Could not construct Metamorphosis form " + constructor.getDeclaringClass()
                    .getName(),
                exception);
        }
    }
}
