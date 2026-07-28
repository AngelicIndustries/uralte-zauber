package org.fentanylsolutions.uraltezauber.api.spell.property;

import com.google.gson.JsonElement;

public interface SpellPropertyCodec<T> {

    T read(JsonElement element);

    JsonElement write(T value);
}
