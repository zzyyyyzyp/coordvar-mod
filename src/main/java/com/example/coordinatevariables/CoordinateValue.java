package com.example.coordinatevariables;

import net.minecraft.world.phys.Vec3;

/**
 * An immutable, finite three-dimensional coordinate.
 */
public record CoordinateValue(double x, double y, double z) {
    public CoordinateValue {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            throw new IllegalArgumentException("Coordinate values must be finite numbers");
        }
    }

    public Vec3 toVec3() {
        return new Vec3(x, y, z);
    }

    public String display() {
        return format(x) + ", " + format(y) + ", " + format(z);
    }

    private static String format(double value) {
        if (value == 0.0) {
            return "0";
        }
        if (value == Math.rint(value) && Math.abs(value) < 1.0E15) {
            return Long.toString((long) value);
        }
        return Double.toString(value);
    }
}
