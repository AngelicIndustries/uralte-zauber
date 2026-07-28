package org.fentanylsolutions.uraltezauber.api.spell.property;

import java.math.BigDecimal;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class SpellPropertyCodecs {

    public static final SpellPropertyCodec<Integer> INTEGER = new SpellPropertyCodec<Integer>() {

        @Override
        public Integer read(JsonElement element) {
            if (element == null || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive()
                    .isNumber()) {
                throw new IllegalArgumentException("Expected an integer");
            }
            try {
                BigDecimal value = element.getAsBigDecimal();
                return value.intValueExact();
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException("Expected a 32-bit integer", exception);
            }
        }

        @Override
        public JsonElement write(Integer value) {
            return new JsonPrimitive(value);
        }
    };

    public static final SpellPropertyCodec<Double> DOUBLE = new SpellPropertyCodec<Double>() {

        @Override
        public Double read(JsonElement element) {
            if (element == null || !element.isJsonPrimitive()
                || !element.getAsJsonPrimitive()
                    .isNumber()) {
                throw new IllegalArgumentException("Expected a number");
            }
            double value = element.getAsDouble();
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Expected a finite number");
            }
            return value;
        }

        @Override
        public JsonElement write(Double value) {
            if (value == null || Double.isNaN(value) || Double.isInfinite(value)) {
                throw new IllegalArgumentException("Expected a finite number");
            }
            return new JsonPrimitive(value);
        }
    };

    private SpellPropertyCodecs() {}
}
