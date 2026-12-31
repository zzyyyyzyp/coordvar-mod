package com.example.coordinatevariables;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Per-server-save coordinate variable storage.
 *
 * <p>The file lives at {@code <world>/coordinate_variables.json}. Every mutation
 * is persisted immediately through a temporary file and an atomic rename (with
 * a non-atomic fallback for file systems that do not support it). If an update
 * cannot be written, the in-memory map is left unchanged.</p>
 */
public final class CoordinateVariableStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(CoordinateVariables.MOD_ID);
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
    private static final Map<MinecraftServer, CoordinateVariableStore> STORES = new WeakHashMap<>();

    private final Path file;
    private final TreeMap<String, CoordinateValue> variables = new TreeMap<>();
    private boolean loaded;

    public CoordinateVariableStore(Path file) {
        this.file = file;
    }

    /**
     * Returns the store for the save that belongs to {@code server}. A weak map
     * avoids keeping stopped integrated servers alive while each new server
     * instance gets a fresh view loaded from disk.
     */
    public static CoordinateVariableStore get(MinecraftServer server) {
        synchronized (STORES) {
            return STORES.computeIfAbsent(server, s ->
                    new CoordinateVariableStore(s.getWorldPath(LevelResource.ROOT).resolve(CoordinateVariables.DATA_FILE_NAME)));
        }
    }

    public Path file() {
        return file;
    }

    public synchronized CoordinateValue get(String name) {
        ensureLoaded();
        return variables.get(name);
    }

    /**
     * @return an alphabetically sorted immutable snapshot of all names
     */
    public synchronized List<String> names() {
        ensureLoaded();
        return List.copyOf(variables.keySet());
    }

    public synchronized Map<String, CoordinateValue> snapshot() {
        ensureLoaded();
        return Collections.unmodifiableMap(new TreeMap<>(variables));
    }

    /**
     * Creates or updates a variable.
     *
     * @return {@code true} if a new variable was created, {@code false} if an
     *         existing variable was updated
     */
    public synchronized boolean put(String name, double x, double y, double z) {
        requireValidName(name);
        ensureLoaded();

        CoordinateValue value = new CoordinateValue(x, y, z);
        TreeMap<String, CoordinateValue> updated = new TreeMap<>(variables);
        boolean created = updated.put(name, value) == null;
        persist(updated);
        replaceContents(updated);
        return created;
    }

    /**
     * Deletes a variable.
     *
     * @return the removed value, or {@code null} if no such variable existed
     */
    public synchronized CoordinateValue remove(String name) {
        requireValidName(name);
        ensureLoaded();

        TreeMap<String, CoordinateValue> updated = new TreeMap<>(variables);
        CoordinateValue removed = updated.remove(name);
        if (removed == null) {
            return null;
        }
        persist(updated);
        replaceContents(updated);
        return removed;
    }

    private void replaceContents(TreeMap<String, CoordinateValue> updated) {
        variables.clear();
        variables.putAll(updated);
    }

    private static void requireValidName(String name) {
        if (!CoordinateVariableName.isValid(name)) {
            throw new IllegalArgumentException("Invalid coordinate variable name: " + name);
        }
    }

    private void ensureLoaded() {
        if (loaded) {
            return;
        }

        try {
            if (!Files.exists(file)) {
                loaded = true;
                return;
            }

            String json = Files.readString(file, StandardCharsets.UTF_8);
            TreeMap<String, CoordinateValue> parsed;
            try {
                parsed = parseJson(json);
            } catch (JsonParseException | IllegalArgumentException e) {
                Path backup = backupCorruptFile();
                LOGGER.error("Invalid coordinate variable data in {}; the file was moved to {} and an empty store was loaded",
                        file, backup, e);
                variables.clear();
                loaded = true;
                return;
            }

            replaceContents(parsed);
            loaded = true;
        } catch (IOException e) {
            throw new StorageException("Could not read " + file, e);
        }
    }

    private Path backupCorruptFile() throws IOException {
        Path backup = file.resolveSibling(file.getFileName() + ".corrupt-" + System.currentTimeMillis());
        Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
        return backup;
    }

    private static TreeMap<String, CoordinateValue> parseJson(String json) {
        JsonElement rootElement = JsonParser.parseString(json);
        if (!rootElement.isJsonObject()) {
            throw new IllegalArgumentException("The root of the data file must be a JSON object");
        }
        JsonObject root = rootElement.getAsJsonObject();

        if (!root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.getAsJsonPrimitive("version").isNumber()
                || root.get("version").getAsInt() != CoordinateVariables.DATA_VERSION) {
            throw new IllegalArgumentException("Unsupported or missing coordinate variable data version");
        }
        if (!root.has("variables") || !root.get("variables").isJsonObject()) {
            throw new IllegalArgumentException("Missing 'variables' object");
        }

        TreeMap<String, CoordinateValue> parsed = new TreeMap<>();
        for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("variables").entrySet()) {
            String name = entry.getKey();
            if (!CoordinateVariableName.isValid(name)) {
                throw new IllegalArgumentException("Invalid variable name: " + name);
            }
            if (!entry.getValue().isJsonObject()) {
                throw new IllegalArgumentException("The value of '" + name + "' must be an object");
            }
            JsonObject coordinate = entry.getValue().getAsJsonObject();
            parsed.put(name, new CoordinateValue(
                    requiredFiniteNumber(coordinate, "x", name),
                    requiredFiniteNumber(coordinate, "y", name),
                    requiredFiniteNumber(coordinate, "z", name)));
        }
        return parsed;
    }

    private static double requiredFiniteNumber(JsonObject coordinate, String key, String name) {
        JsonElement element = coordinate.get(key);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("The variable '" + name + "' needs a numeric '" + key + "' field");
        }
        double value = element.getAsDouble();
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("The variable '" + name + "' has a non-finite '" + key + "' field");
        }
        return value;
    }

    private void persist(Map<String, CoordinateValue> snapshot) {
        JsonObject variablesObject = new JsonObject();
        for (Map.Entry<String, CoordinateValue> entry : snapshot.entrySet()) {
            JsonObject coordinate = new JsonObject();
            coordinate.addProperty("x", entry.getValue().x());
            coordinate.addProperty("y", entry.getValue().y());
            coordinate.addProperty("z", entry.getValue().z());
            variablesObject.add(entry.getKey(), coordinate);
        }

        JsonObject root = new JsonObject();
        root.addProperty("version", CoordinateVariables.DATA_VERSION);
        root.add("variables", variablesObject);

        Path parent = file.getParent();
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(temporary, GSON.toJson(root) + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException cleanupFailure) {
                e.addSuppressed(cleanupFailure);
            }
            throw new StorageException("Could not write " + file, e);
        }
    }

    /**
     * Thrown when the JSON file cannot be read or written. Command handlers turn
     * this into a normal command failure instead of crashing the server.
     */
    public static final class StorageException extends RuntimeException {
        public StorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
