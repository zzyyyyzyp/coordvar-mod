package com.example.coordinatevariables;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.coordinates.Coordinates;

/**
 * Recognizes the two ways a variable can replace a coordinate argument:
 * {@code $name} and the bare {@code name} form.
 */
public final class CoordinateVariableParser {
    private CoordinateVariableParser() {
    }

    /**
     * Attempts to parse one variable reference at the reader's current cursor.
     * Returns {@code null} (restoring the original cursor) when the input does
     * not start a variable reference, so vanilla parsing can handle it.
     */
    public static Coordinates tryParse(StringReader reader) throws CommandSyntaxException {
        int start = reader.getCursor();
        reader.skipWhitespace();

        if (!reader.canRead()) {
            reader.setCursor(start);
            return null;
        }

        char first = reader.peek();
        if (first == '$') {
            reader.skip();
            int nameStart = reader.getCursor();
            while (reader.canRead() && reader.peek() != ' ') {
                reader.skip();
            }
            String name = reader.getString().substring(nameStart, reader.getCursor());
            if (!CoordinateVariableName.isValid(name)) {
                reader.setCursor(start);
                throw CoordinateVariableExceptions.invalidNameWithContext(reader, name);
            }
            return new VariableCoordinates(name);
        }

        if (!CoordinateVariableName.canStartBare(first)) {
            reader.setCursor(start);
            return null;
        }

        int nameStart = reader.getCursor();
        while (reader.canRead() && CoordinateVariableName.isPart(reader.peek())) {
            reader.skip();
        }
        int nameEnd = reader.getCursor();

        // Do not steal inputs such as "home!". Let vanilla report those errors.
        if (reader.canRead() && reader.peek() != ' ') {
            reader.setCursor(start);
            return null;
        }

        String name = reader.getString().substring(nameStart, nameEnd);
        if (!CoordinateVariableName.isValid(name)) {
            reader.setCursor(start);
            return null;
        }
        return new VariableCoordinates(name);
    }
}
