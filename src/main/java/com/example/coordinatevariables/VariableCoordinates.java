package com.example.coordinatevariables;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/**
 * A coordinate argument that stores a variable name. The lookup is deliberately
 * lazy: it happens when the command uses the coordinates, so command functions
 * and macros observe the variable's current value and the correct server/world
 * store is always used.
 */
public final class VariableCoordinates implements Coordinates {
    private final String name;

    public VariableCoordinates(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    private CoordinateValue resolve(CommandSourceStack source) {
        CoordinateValue value = CoordinateVariableStore.get(source.getServer()).get(name);
        if (value == null) {
            CoordinateVariableExceptions.throwUnchecked(CoordinateVariableExceptions.unknown(name));
        }
        return value;
    }

    @Override
    public Vec3 getPosition(CommandSourceStack source) {
        return resolve(source).toVec3();
    }

    @Override
    public Vec2 getRotation(CommandSourceStack source) {
        CoordinateValue value = resolve(source);
        return new Vec2((float) value.x(), (float) value.y());
    }

    @Override
    public boolean isXRelative() {
        return false;
    }

    @Override
    public boolean isYRelative() {
        return false;
    }

    @Override
    public boolean isZRelative() {
        return false;
    }

    @Override
    public String toString() {
        return "$" + name;
    }
}
