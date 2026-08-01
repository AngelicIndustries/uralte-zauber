package org.fentanylsolutions.uraltezauber.api.metamorphosis;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/**
 * Ordered, add-on-extensible registry of circular Metamorphosis forms.
 * Add-ons register during pre-initialization; the registry freezes in init.
 */
public final class MetamorphosisRegistry {

    private static final Map<ResourceLocation, List<MetamorphosisForm>> CYCLES = new LinkedHashMap<>();

    private static boolean frozen;

    public static synchronized void registerCycle(ResourceLocation id, MetamorphosisForm... forms) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(forms, "forms");
        if (frozen) {
            throw new IllegalStateException("Metamorphosis registry is frozen");
        }
        if (forms.length < 2) {
            throw new IllegalArgumentException("A Metamorphosis cycle requires at least two forms: " + id);
        }
        List<MetamorphosisForm> cycle = new ArrayList<>(forms.length);
        for (MetamorphosisForm form : forms) {
            cycle.add(Objects.requireNonNull(form, "form"));
        }
        if (CYCLES.putIfAbsent(id, Collections.unmodifiableList(cycle)) != null) {
            throw new IllegalArgumentException("Duplicate Metamorphosis cycle ID: " + id);
        }
    }

    @SafeVarargs
    public static synchronized void registerClassCycle(ResourceLocation id,
        Class<? extends EntityLivingBase>... entityTypes) {
        Objects.requireNonNull(entityTypes, "entityTypes");
        MetamorphosisForm[] forms = Arrays.stream(entityTypes)
            .map(MetamorphosisForm::forClass)
            .toArray(MetamorphosisForm[]::new);
        registerCycle(id, forms);
    }

    /**
     * Resolves the next or previous form. Overlapping cycles fail loudly rather
     * than making load order silently change gameplay.
     */
    public static synchronized MetamorphosisForm resolve(EntityLivingBase entity, boolean reverse) {
        Objects.requireNonNull(entity, "entity");
        MetamorphosisForm result = null;
        ResourceLocation matchedCycle = null;
        for (Map.Entry<ResourceLocation, List<MetamorphosisForm>> entry : CYCLES.entrySet()) {
            List<MetamorphosisForm> forms = entry.getValue();
            int matchedIndex = -1;
            for (int index = 0; index < forms.size(); index++) {
                if (!forms.get(index)
                    .matches(entity)) {
                    continue;
                }
                if (matchedIndex >= 0) {
                    throw new IllegalStateException(
                        "Multiple forms in Metamorphosis cycle " + entry.getKey()
                            + " match "
                            + entity.getClass()
                                .getName());
                }
                matchedIndex = index;
            }
            if (matchedIndex < 0) {
                continue;
            }
            if (result != null) {
                throw new IllegalStateException(
                    "Metamorphosis cycles " + matchedCycle
                        + " and "
                        + entry.getKey()
                        + " both match "
                        + entity.getClass()
                            .getName());
            }
            int offset = reverse ? forms.size() - 1 : 1;
            result = forms.get((matchedIndex + offset) % forms.size());
            matchedCycle = entry.getKey();
        }
        return result;
    }

    public static synchronized void freeze() {
        frozen = true;
    }

    public static synchronized boolean isFrozen() {
        return frozen;
    }

    private MetamorphosisRegistry() {}
}
