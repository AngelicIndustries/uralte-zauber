package org.fentanylsolutions.uraltezauber.api.spell.modifier;

/**
 * Explicit rounding policy for discrete spell properties.
 */
public enum SpellRounding {

    FLOOR {

        @Override
        public double apply(double value) {
            return Math.floor(value);
        }
    },
    NEAREST {

        @Override
        public double apply(double value) {
            return Math.floor(value + 0.5);
        }
    },
    CEILING {

        @Override
        public double apply(double value) {
            return Math.ceil(value);
        }
    };

    public abstract double apply(double value);
}
