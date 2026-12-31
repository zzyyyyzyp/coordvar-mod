package com.example.coordinatevariables.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.lang.reflect.Method;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;

/**
 * Minecraft 26.4 replaced Brigadier's plain string argument in the command tree
 * with a serializable {@code net.minecraft.commands.arguments.StringArgument}.
 * Older 26.x releases do not have that class, so select the implementation at
 * runtime. This keeps the mod usable on 26.1-26.3 without hard references to
 * classes introduced in 26.4.
 */
final class CommandArgumentCompat {
    private static final Method WORD_METHOD;
    private static final Method GET_STRING_METHOD;
    private static final Method VEC3_METHOD;

    static {
        Method word = null;
        Method getString = null;
        try {
            Class<?> nativeStringArgument = Class.forName("net.minecraft.commands.arguments.StringArgument");
            word = nativeStringArgument.getMethod("word");
            getString = nativeStringArgument.getMethod("getString", CommandContext.class, String.class);
        } catch (ClassNotFoundException ignored) {
            // Minecraft 26.1-26.3 use Brigadier's StringArgumentType directly.
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
        WORD_METHOD = word;
        GET_STRING_METHOD = getString;
        try {
            VEC3_METHOD = Vec3Argument.class.getMethod("vec3");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private CommandArgumentCompat() {
    }

    @SuppressWarnings("unchecked")
    static ArgumentType<String> word() {
        if (WORD_METHOD == null) {
            return StringArgumentType.word();
        }
        try {
            return (ArgumentType<String>) WORD_METHOD.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create the coordinate variable name argument", e);
        }
    }

    static String getString(CommandContext<?> context, String name) {
        if (GET_STRING_METHOD == null) {
            return StringArgumentType.getString(context, name);
        }
        try {
            return (String) GET_STRING_METHOD.invoke(null, context, name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not read the coordinate variable name argument", e);
        }
    }

    /**
     * {@code Vec3Argument.vec3()} changed its declared return type in 26.4
     * (from Vec3Argument to ArgumentType), which changes the JVM descriptor.
     * Looking it up reflectively avoids a NoSuchMethodError on 26.1-26.3.
     */
    @SuppressWarnings("unchecked")
    static ArgumentType<Coordinates> position() {
        try {
            return (ArgumentType<Coordinates>) VEC3_METHOD.invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not create the coordinate argument", e);
        }
    }
}
