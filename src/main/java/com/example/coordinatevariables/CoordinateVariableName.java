package com.example.coordinatevariables;

import java.util.regex.Pattern;

/**
 * Rules for coordinate variable names. They are deliberately ASCII-only so a
 * variable can be entered without quoting in Minecraft commands.
 */
public final class CoordinateVariableName {
    public static final int MAX_LENGTH = 64;
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]*");

    private CoordinateVariableName() {
    }

    public static boolean isValid(String name) {
        return name != null
                && !name.isEmpty()
                && name.length() <= MAX_LENGTH
                && VALID_NAME.matcher(name).matches();
    }

    /**
     * A bare variable name must begin with a letter or underscore; otherwise it
     * could be confused with a number (for example {@code 123}). Such names are
     * still usable with the explicit {@code $123} form.
     */
    public static boolean canStartBare(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || c == '_';
    }

    public static boolean isPart(char c) {
        return (c >= 'A' && c <= 'Z')
                || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '_' || c == '.' || c == '-';
    }
}
