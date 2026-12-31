package com.example.coordinatevariables;

import com.mojang.brigadier.ImmutableStringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.network.chat.Component;

/**
 * Error types shared by command parsing, command execution, and lazy variable
 * lookup.
 */
public final class CoordinateVariableExceptions {
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(
            name -> Component.translatable("commands.coordinate_variables.error.unknown", "$" + name));
    private static final DynamicCommandExceptionType INVALID_NAME = new DynamicCommandExceptionType(
            name -> Component.translatable("commands.coordinate_variables.error.invalid_name", name));
    private static final SimpleCommandExceptionType NON_FINITE_COORDINATE = new SimpleCommandExceptionType(
            Component.translatable("commands.coordinate_variables.error.non_finite"));

    private CoordinateVariableExceptions() {
    }

    public static CommandSyntaxException unknown(String name) {
        return UNKNOWN.create(name);
    }

    public static CommandSyntaxException invalidName(String name) {
        return INVALID_NAME.create(name == null || name.isEmpty() ? "<empty>" : name);
    }

    public static CommandSyntaxException invalidNameWithContext(ImmutableStringReader reader, String name) {
        return INVALID_NAME.createWithContext(reader, name == null || name.isEmpty() ? "<empty>" : name);
    }

    public static CommandSyntaxException nonFiniteCoordinate() {
        return NON_FINITE_COORDINATE.create();
    }

    /**
     * {@code Coordinates#getPosition} cannot declare a checked exception, but
     * callers further up the command execution chain already handle
     * {@link CommandSyntaxException}. Throw it without wrapping it so the player
     * still receives the normal, translated command error.
     */
    public static void throwUnchecked(Throwable throwable) {
        CoordinateVariableExceptions.<RuntimeException>throwUnchecked0(throwable);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void throwUnchecked0(Throwable throwable) throws T {
        throw (T) throwable;
    }
}
